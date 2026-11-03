# P4-02 · 核验数据访问层、Service 与接口（Phase B）

你是本项目的 Coding Agent。本单是 P4 的**第二段**：Phase A（`engine/ruletree` 引擎本体 + 18 条单测）已验收通过，现在把引擎接到数据库上，产出四个消费者接口。

**契约仍以 `docs/task/P4-01-verify-engine-agent-prompt.md` §4 为准**，本单只补 P4-01 没写透的落地细节、以及 A 段留下的三处待修项。两份文档冲突时，以本单为准（本单更新）。

本单不做前端、不做联调（那是 C / D 段）。

---

## 零、开工前状态（已由人类改完，不要重复改）

A 段验收时发现 P3 遗留一个字段名 bug，人类已修复并验证，**你不要再动这两处**：

| 位置 | 改动 | 验证结果 |
|---|---|---|
| `frontend/src/api/types.ts`、`frontend/src/views/admin/RuleEditView.vue` | `clauseCode` → `exclusionCode`，`clauseText` → `exclusionLabel`（14 处） | `vue-tsc --build` 通过 |
| `engine/ruletree/ExclusionDef.java` + `RuleTreeEngine` 4 处引用 | 同上改名，全项目统一一套词汇 | `mvn -Dtest=RuleTreeEngineTest test` 18/18 通过 |

原 bug 的后果记在这里，**它是 B 段联调前必须先排除的隐患**：前端发 `clauseCode`、后端 `RuleExclusionSaveDTO` 认 `exclusionCode`，Jackson 忽略未知字段 → `exclusionCode` 为 null → `@NotBlank` 失败 → **管理端保存任何带排除条件的规则都会返回 400**。所以数据库里 `warranty_rule_exclusion` 现在大概是空的。

B 段开工第一个动作（不写代码，只验证）：**去管理端编辑一条测试规则，加一条排除条件（如 `LIQUID_DAMAGE` / 液体侵入），保存并重新打开确认能回显**。存不进去就停下来汇报，不要继续往下写——排除条件为空的话，第 2 级和第 5 级在联调里根本触发不到。

---

## 一、范围

### 做

- `handler/JsonbMapTypeHandler`、`handler/JsonbObjectTypeHandler`
- `entity/WarrantyVerifyRecord` + `mapper/WarrantyVerifyRecordMapper`
- 规则快照装配（DB → `RuleSnapshot`），含子表批量查询与内存分组
- `RuleTreeEngine` 增加 public `resolveRule(...)`，供「事实确认单题目」复用；`evaluate` 改为调用它
- `service/VerifyService` + `impl/VerifyServiceImpl`，四个方法
- `controller/VerifyController`，四个接口
- 对应 `dto` / `vo`
- A 段遗留的三处证据包修正（见 §三）

### 不做（越界即返工）

- 前端任何改动（C 段）
- 联调、跑集成测试（D 段，且需人类通知）
- `engine/redline`、经济性红线、`next_action.redline`
- `/api/v1/official-channels/lookup`、消费者端官方渠道页
- 记录的分页导出、统计、批量删除
- 修改 `RULES.md`、`AGENTS.md`、`init.sql`；任何 DDL
- 改动 P1 / P2 / P3 的既有接口与表结构
- 新增依赖

---

## 二、数据访问

### 2.1 三个 jsonb 列与 TypeHandler

`warranty_verify_record` 有三列 jsonb，**列 CHECK 都要求 `jsonb_typeof = 'object'`**，空值必须兜底成 `{}`：

| 列 | Java 类型 | TypeHandler | 说明 |
|---|---|---|---|
| `fact_answers` | `Map<String, String>` | `JsonbMapTypeHandler` | 值为 `"TRUE"` / `"FALSE"` / `"UNKNOWN"` |
| `evidence_package` | `Map<String, Object>` | `JsonbObjectTypeHandler` | 含嵌套 `List<Map<String,Object>>` |
| `next_action` | `Map<String, Object>` | `JsonbObjectTypeHandler` | 结构见 §4.4 |

实现要求：

- 都继承 `BaseTypeHandler`，内部用 Jackson 3 的 `ObjectMapper`（**禁止 `JSONUtil`**，RULES §4），写库 `ps.setObject(i, json, Types.OTHER)`，参考已有的 `handler/JsonbListTypeHandler`
- `JsonbObjectTypeHandler` 用 `TypeReference<Map<String, Object>>`；反序列化出来的嵌套结构是 `LinkedHashMap` / `ArrayList`，再序列化回去没问题，不需要额外处理
- 实体上必须 `@TableName(value = "warranty_verify_record", autoResultMap = true)`。**`autoResultMap` 漏了就只在写时生效、读回来是 null**，这是 P3 `WarrantyRule` 已经踩过的点
- **不要**把 `evidence_package` 定义成 `String` 再在 service 里手动序列化——那会和 `fact_answers` 形成两套做法

### 2.2 实体

字段照 `init.sql` 一一对应，**全部用 `String` 承接枚举列**（`fault_component`、`warranty_source`、`verdict_status`），枚举转换放在 service，理由：

- 与 P2 的 `ConsumerAsset` 保持一致（`serviceStatus` / `purchaseChannel` 都是 String）
- `VerdictStatus` / `WarrantySource` 在 `engine` 包里，让实体依赖引擎枚举会把方向搞反

**这张表没有 `is_deleted`，不要加 `@TableLogic`。** 也不要加 `@Version`——记录只增不改，没有更新路径。

### 2.3 候选规则装配

写成 `service/impl/RuleCandidateLoader`（`@Component`）或 service 内的私有方法，**但只能有一份**。

查询策略：

1. 主表：`is_published = true` + `category_code = ?`。**不要在 SQL 里做品牌归一化**——`brand_name` 存的是原始值，归一化规则（去空格 + `toLowerCase`）在引擎的 `normalize()` 里，放 SQL 会变成两套规则，早晚不一致。MVP 数据量下按品类全拉、再交给引擎过滤品牌/型号/渠道/区间，是正确的取舍，汇报里说明这一点
2. 子表：用 `rule_id IN (...)` 一次查出 `warranty_rule_component` 与 `warranty_rule_exclusion`，`Collectors.groupingBy(WarrantyRuleComponent::getRuleId)` 内存分组。**禁止在循环里逐条查库**
3. 候选为空时直接返回空列表，不要发带空 `IN` 的 SQL

装配时的枚举转换：

- `startDatePriority` 是 `List<String>`（jsonb），转 `List<StartDateSource>` 用 `StartDateSource.valueOf()`。**转换失败不要静默跳过**：这说明库里存了 CHECK 之外的值，属于数据事故，抛 `SYSTEM_ERROR`，日志带上 `ruleId` 与非法值
- `componentType` 同理转 `ComponentType`

---

## 三、A 段的三处待修（在 B 段顺手做完）

这三处不影响 18 条单测通过，但会影响证据包的可信度，答辩演示时会被看到。

### 3.1 规则选取要能被复用 —— 这是本单最重要的一处重构

「事实确认单题目」接口（§5.2）需要知道"当前会命中哪条规则"，而规则选取逻辑现在藏在 `RuleTreeEngine` 的私有方法里。**不许在 service 里复制一份 `filterCandidates`**，那会变成两份口径，将来只改一处就会让题目和结论对不上。

改法：

```java
// RuleTreeEngine 新增 public 方法，evaluate 内部也调它
public RuleResolution resolveRule(RuleTreeInput input) { ... }

public record RuleResolution(
        RuleSnapshot matchedRule,               // 冲突或无候选时为 null
        List<Map<String, Object>> conflicts,    // 同级冲突明细
        LocalDate applicableDate,
        String applicableDateSource,
        int prefilteredCount,                   // 传入候选数
        int matchedCount                        // 过滤后候选数
) {}
```

- `evaluate` 顶部改为 `RuleResolution r = resolveRule(input)`，冲突分支与详情分支都用它的结果，**不要重复算两遍**
- 返回 record 放 `engine/ruletree` 下；它不含任何 Spring / DB 类型，不破坏 §5.7 纯净性
- `resolveRule` 对 `input` 仍要 `requireNonNull`

### 3.2 证据包的 `candidateCount` 现在是有歧义的

`buildEvidence` 里写的是 `input.candidateRules().size()`，即 **service 预过滤后的条数**，不是匹配后的条数。结果会出现"候选 3 条、实际命中 1 条"这种读不懂的证据。

改为：

```jsonc
"ruleSelection": {
  "prefilteredCount": 3,   // service 按「已发布 + 品类」查出来的
  "candidateCount": 1,     // 引擎再按品牌/型号/渠道/区间过滤后，真正参与消解的
  ...
}
```

保留 `candidateCount` 这个名字但把语义纠正为"匹配后条数"，前端还没做，不会破坏契约。

### 3.3 冲突证据里的 `excludedCodes` 是错的

`buildConflictEvidence` 现在把用户提交的全部键都当成"规则未定义的键"写进 `excludedCodes`。冲突时根本不知道该用哪套口径，这些键很可能是某条冲突规则定义过的，写进去是误导。

改为 `List.of()`。冲突该看的是 `ruleSelection.conflict`，不是这个字段。

### 3.4（可选，不计入验收）`NextAction` 的 hint 文案重复了 7 次

七个 return 里各写了一遍同一句延保提示。抽成私有方法 `private NextAction buildNextAction(RuleTreeInput input)` 再调用。功能不变，纯粹为了以后改文案只改一处。**改完必须重跑 18 条单测。**

---

## 四、Service 落地要点

接口 `VerifyService`，四个方法；实现类 `VerifyServiceImpl`，`@Transactional(rollbackFor = Exception.class)` 加在写操作上。

### 4.1 `evaluate` 的执行顺序（固定，不要调换）

1. `ConsumerAsset asset = consumerAssetService.requireOwnedAsset(assetId, userId)` —— 复用 P2 的方法（它已覆盖"不存在 / 非本人 / 逻辑删除"三种情况，统一 404 `ASSET_NOT_FOUND`）
2. 服务状态检查：`SOLD` / `SCRAPPED` → 400 `ASSET_STATUS_INVALID`
3. `reportDate` 晚于 `LocalDate.now()` → 400。**`LocalDate.now()` 只能在 service 里调**，引擎里出现就是违规
4. `factAnswers` 逐项校验：键 `^[A-Z0-9_]{1,32}$`，值只能是 `TRUE` / `FALSE` / `UNKNOWN`。不合法抛 `PARAMETER_INVALID` 并指出是哪个键
5. 装配候选规则 → 组装 `RuleTreeInput`
6. `ruleTreeEngine.evaluate(input)`
7. 写入前置断言（§4.3）→ 落库 → 转 `VerifyResultVO`

**`evaluate` 必须每次都新增一条记录**，不要做"相同参数返回旧记录"的幂等优化——记录是历史，不是缓存。

### 4.2 `factAnswers` 的两种形态，不要混

| 用途 | 形态 |
|---|---|
| 传给引擎 | `Map<String, FactAnswer>`（枚举） |
| 存进 `fact_answers` 列 | **用户原始提交的** `Map<String, String>` |
| 返回给前端 | `Map<String, String>` |

存原始值，不是引擎补过 `UNKNOWN` 的版本。理由：记录要能回答"用户当时到底答了什么"，补全后的 map 无法区分"答了不确定"和"没答"。

### 4.3 写入前置断言（在 `insert` 之前做，不要等数据库报错）

`warranty_verify_record` 的 `ck_verify_record_warranty` 与 `ck_verify_record_level_status` 很严，构造错了会抛 SQL 异常、被全局处理器转成"系统繁忙"，排查成本很高。所以在 service 里先断言：

| 断言 | 违规时 |
|---|---|
| `verdictLevel` 与 `verdictStatus` 的配对符合 §5.4 六级表 | `SYSTEM_ERROR`，日志带 level/status |
| `warrantySource == null` → `appliedWarrantyMonths == null` | 同上 |
| `warrantySource == RULE` → `appliedWarrantyMonths != null` 且 0–600 | 同上 |
| `warrantySource == USER` → `appliedWarrantyMonths == null` 或 1–600 | 同上 |
| `calcExpDate != null && calcStartDate != null` → `calcExpDate >= calcStartDate` | 同上 |

这些断言是**引擎与数据库之间的最后一道闸**，不是重复校验用户输入。断言失败说明引擎产出有问题，属于程序缺陷，不该让用户看到"参数错误"。

### 4.4 `next_action` 的结构

```jsonc
// 无延保
{ "type": "OFFICIAL_LINK", "hint": null }

// 有延保时追加一条结构化信息
{ "type": "OFFICIAL_LINK", "hint": "该设备录有有效延保…",
  "extendedWarranty": { "present": true, "count": 1 } }
```

- `type` 本轮恒为 `"OFFICIAL_LINK"`
- `extendedWarranty` 由 **service** 追加（引擎只知道"有没有"，不知道"几条"，条数要 service 查）
- 对象形状保持可扩展：P5 会往这里塞 `redline`，**不要现在写死任何价格字段**

### 4.5 记录查询

- 列表**不带** `evidencePackage` / `nextAction` / `factAnswers`，只带 P4-01 §4.3 列的轻量字段
- 排序 `created_at DESC, id DESC`——同一秒里两条记录也要稳定
- **不要 join `consumer_asset`**，品牌型号读 `asset_brand_snapshot` / `asset_model_snapshot`（RULES §3.4 末段）
- 传了 `assetId` 就先校验归属，不是本人的一律 404
- 详情不是本人的 → 404 `VERIFY_SNAPSHOT_NOT_FOUND`

---

## 五、接口与 DTO/VO

路径、参数、返回结构全部按 P4-01 §4。落地签名：

### 5.1 `controller/VerifyController`（`@RequestMapping("/api/v1/verify")`）

| 方法 | 路径 | Service 调用 |
|---|---|---|
| POST | `/evaluate` | `evaluate(req, UserContext.require().userId())` |
| GET | `/exclusions` | `listExclusions(assetId, faultComponent, userId)` |
| GET | `/records` | `pageRecords(query, userId)` |
| GET | `/records/{id}` | `getRecord(id, userId)` |

controller 只做三件事：取 `userId`、调 service、包 `BaseResponse`。**不许出现任何判定逻辑**。

### 5.2 `GET /exclusions` 的实现（复用 §3.1 的 `resolveRule`）

1. 校验档案归属（404）
2. 装配候选规则，`reportDate` 传 `LocalDate.now()`（service 允许）
3. `resolveRule(input)`
4. 命中规则 → 返回该规则的 `exclusions` 转成 `ExclusionOptionVO(code, label)`
5. 无候选 / 同级冲突 → 返回 `[]`，并打 `info` 日志说明原因（冲突时把冲突明细也打出来）
6. **不写任何数据**

`faultComponent` 是必填参数：第 1 级判定依赖"该规则有没有这个部件行"，没有它就算不出会命中哪条规则。

### 5.3 DTO / VO 清单

`dto`：`VerifyEvaluateRequest`、`VerifyRecordQueryRequest`
`vo`：`VerifyResultVO`、`VerifyRecordVO`、`VerifyRecordDetailVO`、`ExclusionOptionVO`

`VerifyEvaluateRequest` 用 **String + `@Pattern` 承接 `faultComponent`**，自己写中文文案（如「故障部件取值不合法」），不要靠 Jackson 的枚举绑定报英文错。service 里 `ComponentType.valueOf()` 转换一次。

`VerifyResultVO` 与 `VerifyRecordDetailVO` 字段高度重合，可以让 Detail 复用 Result 的字段集合，但**必须是两个类型**——Result 是"刚算出来的"，Detail 是"从库里读的"，将来 Result 可能加未落库的临时字段。

### 5.4 错误码

优先复用已有的：`ASSET_NOT_FOUND`、`ASSET_STATUS_INVALID`、`VERIFY_SNAPSHOT_NOT_FOUND`、`PARAMETER_INVALID`、`SYSTEM_ERROR`。

确实需要新码时集中加到 `ErrorCode`。**不要**为"申报日在未来"这种单点场景加枚举——用 `new BusinessException(ErrorCode.PARAMETER_INVALID, "申报日不能晚于今天")`。

---

## 六、验收标准

1. `mvn -Dtest=RuleTreeEngineTest test` 仍 **18/18 通过**（§三 改了引擎，必须重跑）
2. `mvn clean verify` 全绿
3. 引擎纯净性 grep 仍为 0：

   ```bash
   grep -rn "org\.springframework\|com\.baomidou\|java\.io\|java\.net\|LocalDate\.now\|DateUtil\|@Service" \
     backend/src/main/java/com/yudi/backend/engine/
   ```

   新增的两个 TypeHandler 在 `handler` 包，不在 `engine` 包——**如果为了装配方便让引擎依赖了 handler，这条就会变红**
4. 四个接口在 Swagger（local profile）里可见、参数与 P4-01 §4 一致
5. `RuleCandidateLoader` 与 `listExclusions` 用的是**同一个** `resolveRule`，全项目搜 `filterCandidates` 只有一处定义
6. **不自称已联调**：B 段不连数据库跑业务用例，交付时明确写「接口未联调，D 段验证」

---

## 七、绝对禁止

- 改 `RULES.md`、`AGENTS.md`、`init.sql`；执行 DDL、清库、`TRUNCATE`、无 `WHERE` 的 DELETE
- 在 service / controller 里写任何六级判定逻辑，或调整 §5.4 顺序
- 复制一份规则选取代码给 `/exclusions` 用
- 给 `WarrantyVerifyRecord` 加 `@TableLogic` 或 `@Version`
- 把 `evidence_package` 存成字符串、或用 `JSONUtil` 序列化
- 在引擎包里调用 `LocalDate.now()`、访问 DB、import `handler` 包
- 用 `DateUtil` 做日期运算
- 让延保参与结论，或修改 `calc_exp_date`
- 未经人类通知连接云库、跑 `-Pintegration`
- 用 SQL 直接插测试规则或排除条件（走管理端 API 录入，这样顺带验证 §零 的 bug 修复）
- 把「编译通过」说成「功能跑通」；未验证的项必须在汇报里单列

---

## 八、交付汇报格式

1. 改动文件清单（新增 / 修改）
2. `RuleResolution` 的最终定义，以及 `evaluate` 复用它的方式（贴关键几行）
3. 两个 TypeHandler 的写入兜底逻辑（空值怎么处理）
4. 写入前置断言清单与触发时的处理方式
5. `mvn clean verify` 输出摘要 + `RuleTreeEngineTest` 的 18/18 复议结果
6. 引擎纯净性 grep 结果（原样贴）
7. 管理端保存排除条件的验证结果（§零 那个前置动作，成功 / 失败都要说）
8. §三 三处修正的落地情况
9. 与 P4-01 的偏差及原因
10. 遗留问题与未验证项（接口未联调必须明说）

本单结束后不要自行开始 C 段（前端），等确认。
