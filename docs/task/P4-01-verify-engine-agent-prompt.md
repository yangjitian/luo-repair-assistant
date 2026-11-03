# P4-01 · 保修六级核验引擎 + 核验接口 + 历史记录 前后端开发 Prompt

你是本项目的 Coding Agent。本轮任务：**实现 `engine/ruletree` 确定性判定引擎，接通核验接口，并把每次核验结果沉淀为可回溯的历史记录**——消费者选定故障部件、回答事实确认单、提交申报日，系统给出六级结论、证据包与下一步引导，并把记录写进 `warranty_verify_record`（只增不改）。

本单只做 P4。**经济性红线（`engine/redline`）、维修方案比选、商家报价都不在本轮**，不要提前写。

前置：P1 认证、P2 商品档案、P3 规则库与官方渠道均已验收通过。

---

## 一、开工前必须读完

按顺序：

1. `backend/RULES.md` —— 硬约束，冲突时以它为准。**本轮的核心全在 §5**：§5.1 起算日、§5.2 到期日、§5.3 在保口径、§5.4 六级顺序、§5.5 规则选取与期限来源、§5.7 引擎纯净；再读 §3.4（完整性）、§3.5（删除策略）、§8（测试清单）
2. `backend/AGENTS.md` —— 目录、命名、禁止事项；重点 §3（`engine/` 纯算法层）、§5（核心流程 1–5）、§6（接口草案）
3. `backend/sql/init.sql` 中 `warranty_verify_record` 一段（**逐条读完全部 CHECK**）以及 `warranty_rule` / `warranty_rule_component` / `warranty_rule_exclusion` / `asset_component` / `asset_extended_warranty`
4. 本文件

然后核对现状，**不要凭本单猜代码**：

- 后端：`entity/WarrantyRule`（`@TableName(autoResultMap = true)` + `JsonbListTypeHandler`）、`entity/ConsumerAsset`（`@TableLogic`）、`enums/ComponentType`、`enums/StartDateSource`、`service/impl/AdminWarrantyRuleServiceImpl`（规则的发布语义与字段含义）、`service/impl/ConsumerAssetServiceImpl`（归属校验写法）、`common/ErrorCode`（其中 `VERDICT_*` 相关码若已存在直接复用）、`exception/ThrowUtils`、`config/MybatisPlusConfig`
- 前端：`src/api/request.ts`（注意 `ApiError` 会抛 404，页面要能区分「不存在」与「网络错误」）、`src/components/AppLayout.vue`（侧栏 P4 占位项的 `disabled` 与 `app-nav-tag` 写法）、`src/views/asset/AssetDetailView.vue`、`src/components/WarrantyDrawer.vue`（抽屉组件的 props / emit 约定）、`src/styles/app.css`、`src/styles/tokens.css`

**第一轮只出计划，不写代码。** 用不超过 15 行回答：改哪些文件、分几步、每步怎么验、引擎的输入输出 record 长什么样、预判哪里会卡。等确认后再动手。

---

## 二、范围

### 做

- `engine/ruletree`：纯函数判定引擎（规则选取、冲突消解、起算日、到期日、六级判定），零 Spring / 零 DB / 零 IO
- 规则选取：按品牌 + 品类 + 适用日挑版本，含型号 / 渠道过滤与权威等级冲突消解
- 期限来源五级优先（用户到期日 → 用户月数 → 部件行 → `WHOLE` 行 → 第 1 级）
- 核验接口：`POST /api/v1/verify/evaluate`、`GET /api/v1/verify/records`、`GET /api/v1/verify/records/{id}`（详情本单顺带做，记录页要用）
- 事实确认单：由规则里的 `warranty_rule_exclusion` **动态生成**的题目列表（单独一个接口，见 §4.2）
- 落库 `warranty_verify_record`，证据包与下一步引导一并写入
- 历史记录页与详情页（消费者端）
- 引擎单元测试（RULES §8 硬性要求）+ 联调记录

### 不做（越界即返工）

- `engine/redline`、经济性红线阈值、`next_action.redline` 的任何计算（`next_action` 本轮只写 `{"type":"OFFICIAL_LINK"}`
- `/api/v1/official-channels/lookup` 与消费者端「官方渠道」页面
- 维修方案比选、商家与报价、TOPSIS
- 核验记录的修改与删除（表本身只增不改）
- 记录导出、图表统计、批量核验
- 修改 `RULES.md`、`AGENTS.md`、`init.sql`，或执行任何 DDL
- 新增前后端依赖（引擎里也不许加）
- 改动 P1 / P2 / P3 的既有接口契约、认证链路、规则发布语义

---

## 三、引擎设计（本单最重要的部分）

### 3.1 纯净性硬约束（RULES §5.7）

- `engine` 包**不得** import 任何 `org.springframework.*`、`com.baomidou.*`、`java.io`、`java.net`、以及 Hutool 的 `HttpUtil` / `FileUtil` / `ThreadUtil`
- **禁止调用 `LocalDate.now()`**。申报日 `reportDate` 必须由调用方（service）作为入参传进来
- 输入输出全部是不可变 `record`，字段用 `List` / `Map` 时在构造处用 `List.copyOf` / `Map.copyOf` 包一层
- **同输入必得同输出**：引擎内不许有随机、时钟、数据库、缓存、静态可变状态
- 包内只允许 `java.time`、`java.util`、`java.math`、以及 Hutool 的纯内存工具（`StrUtil` / `CollUtil` / `ObjectUtil`）

### 3.2 输入

```java
public record RuleTreeInput(
        String brandName,            // 档案品牌
        String categoryCode,         // 档案品类
        String modelExact,           // 档案型号，可空
        String purchaseChannel,      // 档案购买渠道（PurchaseChannel 名），可空
        LocalDate purchaseDate,      // 可空
        LocalDate receiveDate,       // 可空
        LocalDate invoiceDate,       // 可空
        ComponentType faultComponent,
        LocalDate reportDate,        // 必填，由调用方传入
        Map<String, FactAnswer> factAnswers,          // 键 = exclusion_code
        List<ComponentOverride> componentOverrides,   // 档案里的部件覆盖意图
        List<RuleSnapshot> candidateRules,            // service 查出的候选已发布规则
        boolean hasExtendedWarranty                   // 仅用于决定 next_action 里要不要带延保提示
) {}

public enum FactAnswer { TRUE, FALSE, UNKNOWN }

public record ComponentOverride(ComponentType componentType, Integer warrantyMonths, LocalDate customExpiryDate) {}

public record RuleSnapshot(
        Long ruleId, String ruleCode, Integer versionNo,
        List<String> applicableModels, List<String> applicableChannels,
        int authorityLevel,
        LocalDate effectiveStartDate, LocalDate effectiveEndDate,
        List<StartDateSource> startDatePriority,
        List<ComponentMonths> componentMonths,     // 部件月数表
        List<ExclusionDef> exclusions,             // 本规则定义的排除条件
        String sourceUrl, String fulfillmentMode
) {}
```

`RuleSnapshot` 只带引擎要用的字段，**不要把 Entity 传进引擎**。JSONB → `List<String>` 的转换已在 P3 的 `JsonbListTypeHandler` 完成，service 组装时直接读实体。

### 3.3 输出

```java
public record RuleTreeResult(
        int verdictLevel,             // 1..6
        VerdictStatus verdictStatus,  // 与 level 的对应关系见 §3.4 表格
        Long matchedRuleId,           // 未命中为 null
        String ruleCode, Integer ruleVersionNo,
        LocalDate calcStartDate,      // 算不出为 null
        LocalDate calcExpDate,        // 算不出为 null
        Integer appliedWarrantyMonths,
        WarrantySource warrantySource,   // RULE / USER / null
        Map<String, Object> evidencePackage,   // 证据包，见 §3.6
        NextAction nextAction
) {}

public enum VerdictStatus { PRELIM_ELIGIBLE, PRELIM_INELIGIBLE, INSUFFICIENT_INFO, MANUAL_VERIFY }
public enum WarrantySource { RULE, USER }
public record NextAction(String type) {}   // 本轮固定 "OFFICIAL_LINK"
```

`evidencePackage` 是 `Map<String, Object>`——**只有引擎产出的这份是 case class 的简化版，不是让你手拼 JSON 字符串**。落库时由 service 用 Jackson 序列化成 `jsonb`。

### 3.4 六级判定（RULES §5.4，顺序即编号，禁止调整）

| 级 | 条件 | verdict_status |
|---|---|---|
| 1 | 未检索到适用规则**或**该规则既无部件行也无 `WHOLE` 行 | `MANUAL_VERIFY` |
| 2 | 任一**本规则定义过的**排除条件为 `TRUE` | `PRELIM_INELIGIBLE` |
| 3 | 起算日缺失（按 `startDatePriority` 取第一个非空值，全空） | `INSUFFICIENT_INFO` |
| 4 | `reportDate.isAfter(expDate)`，**或**该部件生效月数为 0 | `PRELIM_INELIGIBLE` |
| 5 | 存在 `UNKNOWN` 的排除条件，**或**同级规则冲突无法消解 | `MANUAL_VERIFY` |
| 6 | 以上均未命中 | `PRELIM_ELIGIBLE` |

三处极易写错，务必对着 RULES 再核一遍：

- **第 2 级必须先于第 3、4 级**：用户勾了进水，即使发票丢了也直接判不符合，不能落到第 3 级「信息不足」
- **第 5 级的 UNKNOWN 判定只在走到第 5 级时才看**：既然先经过了第 2 级，说明没有任何 `TRUE`；此时只要有 `UNKNOWN` 就是第 5 级。`factAnswers` 里**没出现的键**（用户没答）不等于 `UNKNOWN` 吗？——**按 `UNKNOWN` 处理**，因为「未回答」和「不确定」在判定上没有区别；但**规则未定义的键一律忽略**（RULES §5.5）
- **部件月数为 0 直接第 4 级**，不要进 `plusMonths` 推算——否则申报日恰好等于起算日会算出「在保 0 天」而被判成第 6 级

### 3.5 规则选取与期限推导

**候选（service 侧查询，引擎侧再过滤一遍）**

- `is_published = true`
- `brand_name` 与档案匹配（**品牌归一化**：去首尾空格、去除内部空格、`toLowerCase`，两侧都归一后再比。P3 存的是原始值，靠这里兜底）
- `category_code` 精确匹配
- 适用日落在 `[effective_start_date, effective_end_date]`，`end` 为空表示长期有效
- **适用日口径**：固定取 `purchase_date`，缺失依次取 `receive_date`、`invoice_date`（RULES §5.5）。**它和 §5.1 的起算日优先级是两套东西，不许共用一套优先级**——政策版本回答「购买时点属于哪一版」，起算日回答「从哪天开始算保修」
- `applicable_models` 空数组 = 不限；非空时必须包含档案 `modelExact`（归一化后比较）；档案 `modelExact` 为空 → **不参与型号过滤**，不因此判掉规则
- `applicable_channels` 空数组 = 不限；非空时必须包含档案 `purchaseChannel`；档案 `purchaseChannel` 为空 → **不参与渠道过滤**（RULES §5.5 明确要求）
- 冲突消解：`authority_level` 数值小者优先；**同级仍有多条 → 第 5 级**（`MANUAL_VERIFY`），证据包里列出冲突的 `ruleCode#versionNo` 与区间

**起算日（RULES §5.1）**：按命中规则的 `start_date_priority` 顺序取值，`INVOICE→invoiceDate`、`RECEIVE→receiveDate`、`PURCHASE→purchaseDate`，取第一个非空。

**期限（RULES §5.5，优先级从高到低，取第一个命中）**

1. 档案该部件 `customExpiryDate` 非空 → 直接作为到期日，`warrantySource = USER`，`appliedWarrantyMonths = null`
2. 档案该部件 `warrantyMonths` 非空 → `startDate.plusMonths(n)`，`warrantySource = USER`，`appliedWarrantyMonths = n`
3. 规则里该故障部件的 `warranty_months` 行 → 同上，`warrantySource = RULE`
4. 无部件行则回退规则的 `WHOLE` 行
5. 部件行与 `WHOLE` 行都没有 → 第 1 级

**到期日（RULES §5.2）**：一律 `startDate.plusMonths(months)`。**禁止 `天数 ÷ 30`、`月数 × 30`**。`customExpiryDate` 分支不调用 `plusMonths`。

**在保口径（RULES §5.3）**：`!reportDate.isAfter(expDate)` 为在保，**到期当天仍算在保**。

**延保（RULES §5.5）**：`asset_extended_warranty` **不参与六级结论**，不修改 `calcExpDate`。引擎只用 `hasExtendedWarranty` 决定 `next_action` 要不要带一条延保提示（`evidencePackage` 里也放一份）。

### 3.6 证据包结构（落 `evidence_package` jsonb）

```jsonc
{
  "ruleSelection": {
    "applicableDate": "2025-03-01",        // 适用日及其来源 purchase/receive/invoice
    "applicableDateSource": "PURCHASE",
    "candidateCount": 2,
    "conflict": null,                       // 同级冲突时给 [{ruleCode, versionNo, start, end}]
    "hit": { "ruleCode": "IT_PHONE_STD", "versionNo": 1, "authorityLevel": 2,
             "effectiveStartDate": "2025-01-01", "effectiveEndDate": null,
             "sourceUrl": "https://example.com/policy" }
  },
  "startDate": { "value": "2025-03-01", "source": "INVOICE" },
  "warranty": {
    "source": "RULE",                       // RULE / USER
    "componentType": "PANEL",
    "months": 12,                           // 用户指定到期日时为 null
    "expiryDate": "2026-03-01",
    "fallbackToWhole": false                // 是否回退到 WHOLE 行
  },
  "exclusions": [
    { "code": "LIQUID_DAMAGE", "label": "液体侵入", "answer": "FALSE", "triggered": false },
    { "code": "IMPACT_DAMAGE", "label": "外力碰撞", "answer": "UNKNOWN", "triggered": false }
  ],
  "excludedCodes": ["LIQUID_DAMAGE"],
  "extendedWarranty": { "present": true, "count": 1 }
}
```

- 字段名用 camelCase，就按上面这份来，别自己发明
- `answer` 必须是用户实际提交的值（`TRUE`/`FALSE`/`UNKNOWN`），**未答的记为 `UNKNOWN`**
- `excludedCodes` 是用户提交键里**规则未定义**的那些，供排查「用户为什么会问这个」用

### 3.7 让引擎可测（关键）

引擎必须是**纯函数**，所以单元测试直接 `new RuleTreeEngine().evaluate(input)`，不需要 Spring、不需要 Mock、不连库。RULES §8 列的 11 条边界用例全部在这一层覆盖（见 §8），这是本单唯一"必须全绿才能继续"的硬门槛。

---

## 四、接口契约

统一前缀 `/api/v1`，响应体沿用 `BaseResponse<T>`。全部要求登录；`user_id` **只从 `UserContext.require()` 取**。

### 4.1 `POST /api/v1/verify/evaluate` —— 执行核验

请求体：

```json
{
  "assetId": 12,
  "faultComponent": "PANEL",
  "faultComponentName": "屏幕总成",
  "faultDesc": "右侧屏幕出现竖向色带",
  "reportDate": "2026-10-29",
  "factAnswers": { "LIQUID_DAMAGE": "FALSE", "IMPACT_DAMAGE": "UNKNOWN" }
}
```

| 字段 | 校验 |
|---|---|
| `assetId` | 必填 |
| `faultComponent` | 必填，必须在 `ComponentType` 枚举内 |
| `faultComponentName` | 选填，≤64 |
| `faultDesc` | 选填，≤2000 |
| `reportDate` | 必填，`LocalDate`；**不得晚于今天**（`LocalDate.now()` 在 service 里调，不在引擎里）；不得早于 1900-01-01 |
| `factAnswers` | 必填可空 map；键命中 `^[A-Z0-9_]{1,32}$`；值只能是 `TRUE` / `FALSE` / `UNKNOWN` |

响应：`BaseResponse<VerifyResultVO>`，`VerifyResultVO` = `recordId` + 引擎结果的全部字段 + 快照。**不要直接把 `RuleTreeResult` 当 VO 返回**——要转一层，把 `engine` 的 record 与 Web 层解耦。

```json
{
  "recordId": 88,
  "verdictLevel": 4,
  "verdictStatus": "PRELIM_INELIGIBLE",
  "ruleCode": "IT_PHONE_STD", "ruleVersionNo": 1,
  "matchedRuleId": 3,
  "calcStartDate": "2025-03-01", "calcExpDate": "2026-03-01",
  "appliedWarrantyMonths": 12, "warrantySource": "RULE",
  "reportDate": "2026-10-29",
  "assetBrandSnapshot": "测试品牌", "assetModelSnapshot": "IT-14 Pro",
  "evidencePackage": { "...": "见 §3.6" },
  "nextAction": { "type": "OFFICIAL_LINK" },
  "createdAt": "2026-10-29 23:10:00"
}
```

写库时按 `warranty_verify_record` 的全部列填：

| 列 | 取值 |
|---|---|
| `asset_id` / `user_id` | 校验归属后写入 |
| `asset_brand_snapshot` / `asset_model_snapshot` | **必填快照**，取档案当前值；档案为空也照写 null |
| `fault_component` / `fault_component_name` / `fault_desc` | 请求值 |
| `report_date` | 请求值 |
| `fact_answers` | **用户原始提交的 map**（不是引擎补过 `UNKNOWN` 的版本），Jackson 序列化 |
| `matched_rule_id` / `rule_code` / `rule_version_no` | 引擎结果，未命中为 null |
| `calc_start_date` / `calc_exp_date` | 引擎结果，算不出为 null |
| `applied_warranty_months` | 引擎结果；注意 CHECK：`warranty_source = 'USER'` 且用户指定的是**到期日**时它必须为 `NULL`，指定的是**月数**时它在 1–600 |
| `warranty_source` | `RULE` / `USER` / null |
| `verdict_level` / `verdict_status` | **必须满足 `ck_verify_record_level_status` 的 6 组配对**，构造时集中在一处映射，别散落写 |
| `evidence_package` | §3.6 结构 |
| `next_action` | `{"type":"OFFICIAL_LINK"}`；`hasExtendedWarranty` 时追加 `extendedWarranty` 提示 |

前置校验（逐项，顺序固定）：

1. 档案存在、归属当前用户、`is_deleted = 0` → 否则 404 `ASSET_NOT_FOUND`
2. 档案 `service_status` 不得为 `SOLD` / `SCRAPPED` → 否则 400 `ASSET_STATUS_INVALID`
3. `reportDate` 不晚于今天 → 否则 400
4. 查候选规则 → 组装 `RuleTreeInput` → 调引擎 → 写记录。**整个过程在一个 `@Transactional` 里**，记录写失败不能留下半条

`fact_answers` 用 `jsonb`：沿用 P3 的做法写一个 `JsonbMapTypeHandler`（`BaseTypeHandler<Map<String,String>>`，Jackson 3，空值兜底 `"{}"`），**不要手拼 JSON 字符串**，也**不要用 `JSONUtil`**。

### 4.2 `GET /api/v1/verify/exclusions?assetId=&faultComponent=` —— 事实确认单题目

前端要"按规则动态出题"，而规则是在提交时才匹配的。所以需要一个只读接口，用**同一套规则选取逻辑**（**复用引擎或抽一个共用方法，不许复制粘贴两份匹配代码**）算出当前会命中的规则，返回它的排除条件。

```json
[
  { "code": "LIQUID_DAMAGE", "label": "液体侵入", "description": null }
]
```

- 归属校验同上（404 而非 403）
- 没有适用规则 → 返回 `[]`（前端照常允许提交，结果会是第 1 级，这是正常业务结果）
- 返回项**只来自 `warranty_rule_exclusion`**，编码与 label 原样透出
- **本接口不写任何数据**

### 4.3 `GET /api/v1/verify/records` —— 记录列表

参数：`assetId`（可选）、`page`（默认 1）、`size`（默认 10，1–50）。

- **必须带 `user_id` 条件**（RULES §3.4）；`assetId` 给了也要先校验档案归属，否则 404
- 排序：`created_at DESC, id DESC`（同一秒内两条也要稳定）
- 出参 `PageVO<VerifyRecordVO>`；列表项**不带 `evidencePackage`**（太重），只带：`id` / `assetId` / 品牌型号快照 / 故障部件与名称 / 申报日 / 结论 / 级别 / `ruleCode#versionNo` / `calcStartDate` / `calcExpDate` / `createdAt`
- **不得依赖 `@TableLogic` 的默认过滤**：档案已逻辑删除时，历史记录仍必须能查出来（RULES §3.4 末段）。列表展示品牌/型号时**读记录里的快照列**，不要 join `consumer_asset`

### 4.4 `GET /api/v1/verify/records/{id}` —— 记录详情

- 归属不是本人 → **404 `VERIFY_SNAPSHOT_NOT_FOUND`**，不用 403
- 返回列表项全部字段 + `evidencePackage` + `nextAction` + `factAnswers`

### 4.5 错误码

复用已有的 `ASSET_NOT_FOUND`、`ASSET_STATUS_INVALID`、`VERIFY_SNAPSHOT_NOT_FOUND`。需要新增时集中加到 `ErrorCode`，**不要散落魔法数字**。若需要「申报日不合法」这类场景化文案，用 `new BusinessException(ErrorCode.PARAMETER_INVALID, "可直接展示的中文原因")`，不必为每句话加一个枚举。

---

## 五、后端实现要求

- 包结构：`engine/ruletree/`（引擎本体、输入输出 record、枚举）、`service` + `service/impl`、`controller`、`mapper`、`entity`、`dto`、`vo`、`handler`
- 引擎类命名建议 `RuleTreeEngine`，**无状态**，可以是 `static` 方法集合或普通类；**不加 `@Service`**（加了就容易被注入 Db、时钟），service 直接 `new` 或者做成一个无依赖的 bean 都行，但**不得注入任何 Spring 基础设施**
- 引擎里所有判定分支必须**有对应单元测试**，不允许写"理论上会走到"的分支
- 日期一律 `java.time`（`LocalDate.plusMonths` / `isAfter` / `isBefore`）；**禁用** `DateUtil.offsetMonth` 这类基于 `Date` 的方法（RULES §4）
- service 侧只做：查数据 → 归一化 → 调引擎 → 落库 → 转 VO。**判定逻辑一行都不许写进 service**
- 禁止 `SELECT *`；列表必须分页；子表按 `rule_id IN (...)` 一次查出再内存分组，不要 N+1
- Entity 不返回前端
- 日志：每次核验打 `info`，含 `recordId`、`assetId`、`verdictLevel`、`ruleCode#versionNo`；**不要打印 `faultDesc` 全文与完整证据包**

---

## 六、前端设计规范

### 6.1 侧栏与路由

- `AppLayout.vue` 里两个 `disabled` 的 P4 占位项（`保修核验` / `核验记录`）改为真实入口，`P4开放` 标签去掉
- `保修核验` 指向 `/verify`（需要先选档案）—— 建议做成 `/verify/:assetId?`，不带 `assetId` 时给档案选择器；从档案详情页的「发起核验」按钮进入时直接带 `assetId`
- 路由新增：`/verify/:assetId?`、`/verify/records`、`/verify/records/:id`，全部 `requiresAuth: true`
- 品牌徽标阶段标记改 `P4`
- **管理员不要看到这两个入口**（管理员侧栏维持 P3 状态）

### 6.2 核验页 `/verify/:assetId`

三步式单页（不是三个路由），顶部固定步骤条：

1. `01 选择档案`：已带 `assetId` 时显示只读卡片（品牌 + 型号 + 品类 + 服务状态）；否则给档案下拉（复用 P2 的列表接口，`size=50` 即可）。档案 `SOLD` / `SCRAPPED` 时禁用「下一步」并说明原因
2. `02 故障与事实确认`：
   - 故障部件（`ComponentType` 单选，七项）+ 故障名称（选填）+ 故障描述（选填多行）
   - 申报日，默认今天，**最大值为今天**
   - 进到这一步时调 `/verify/exclusions` 拉题；**按题渲染三元单选**：`是` / `否` / `不确定`，默认「不确定」。每个题给出对应的 `code` 小字（等宽），方便对照规则库
   - 没有题目时给提示：「当前品牌与品类暂无已发布的排除条件，可直接提交；若最终没有适用规则，结论会是「需人工核实」」
   - 起算日预览**不做**（那是结论的一部分，提前显示等于泄漏中间态）
3. `03 结论`：见 6.3

### 6.3 结论展示（本页最需要设计的地方）

结论卡按级别给不同语义色，**不要只用一个「红/绿」**：

| 级别 | 结论 | 语义 |
|---|---|---|
| 1 | 需人工核实（未找到适用规则） | 中性灰 `--ink-3` |
| 2 | 初步不符合（命中免责条款） | `--danger` |
| 3 | 信息不足（缺起算日） | `--accent` 琥珀 |
| 4 | 初步不符合（已过保 / 该部件不在保障范围） | `--danger` |
| 5 | 需人工核实（存在不确定项或规则冲突） | `--accent` 琥珀 |
| 6 | 初步符合（在保） | `--success` |

结论卡内容：

- 大号结论文案 + 级别编号 `L2` + `ruleCode#versionNo`
- 三格关键日期：起算日（附来源：开票日 / 签收日 / 购买日）、到期日、申报日
- 期限来源标注：`规则默认` 或 `用户手填`；回退到 `WHOLE` 时额外提示「按整机期限判定」
- 事实确认单回执：每条排除条件一行，`已触发 / 未触发 / 不确定` 三态徽标
- 底部动作：`查看证据包`（展开折叠区，直接渲染 `evidencePackage` 的可读摘要，不是原始 JSON 代码块——但**要提供「查看原始 JSON」折叠项**方便答辩演示）、`查看历史记录`、`再次核验`

**不要**在本轮写「建议换新 / 建议维修」——那是 P5 经济性红线，没有价格就不许给建议。

### 6.4 记录页 `/verify/records`

- 列表：结论徽标 + 级别 · 品牌型号快照 · 故障部件 · 申报日 · 规则版本 · 创建时间；支持按档案筛选
- 点击进详情 `/verify/records/:id`
- 档案已被删除的记录**照常显示**（读快照），不要因为 404 显示空白
- 空态：「还没有核验记录」

### 6.5 记录详情 `/verify/records/:id`

与 6.3 的结论卡同一套组件（抽成 `VerifyResultCard.vue`，两处复用），额外显示：故障描述、档案快照、完整事实确认单、证据包、`nextAction`。

### 6.6 样式与可访问性

- 只允许用 `tokens.css` 的变量取色；新样式写 `src/styles/verify.css`，类名统一 `verify-` 前缀
- 三态单选必须是真正的 `radio`（`fieldset` + `legend`），不要用一组 `div` 冒充；键盘能用方向键切换
- 结论卡不用颜色作为唯一信息载体：同时给文案与级别编号（色盲可读）
- 抽屉 / 折叠区键盘可达，`:focus-visible` 用 `--accent` 2px 外环
- 375 / 768 / 1024 / 1440 四宽度无页面级横向滚动、无重叠

---

## 七、执行顺序（每段结束停下汇报）

| 阶段 | 内容 | 出口条件 |
|---|---|---|
| A | 引擎本体 + 输入输出 record + **RULES §8 的 11 条单元测试** | `mvn clean verify` 全绿；11 条用例逐条列名 |
| B | 数据访问、`JsonbMapTypeHandler`、三个 service 方法、四个 controller 接口 | `mvn clean verify` 全绿 |
| C | 前端核验页、结论卡、记录列表与详情、侧栏接线 | `npm run build` 通过（含 `vue-tsc`） |
| D | 前后端联调 | 下面 22 条用例全部记录 |

**A 段是本单的闸门**：11 条用例没全绿不许进 B 段。不要用"接口联调通过了"来代替单元测试——RULES §8 明确要求这些边界在引擎层覆盖。

---

## 八、引擎单元测试清单（RULES §8 硬性要求，逐条对应）

| # | 用例 | 期望 |
|---|---|---|
| 1 | 申报日 = 到期日当天 | 第 6 级，`PRELIM_ELIGIBLE` |
| 2 | 申报日 = 到期日 + 1 天 | 第 4 级，`PRELIM_INELIGIBLE` |
| 3 | 部件月数为 0 | 第 4 级，且 `calcExpDate` 不参与推算（该部件不在保障范围） |
| 4 | 整机过保、但故障部件（如 `BATTERY`）仍在保 | 第 6 级（按部件行判，不是按 `WHOLE`） |
| 5 | 进水 = TRUE，且无任何发票/签收/购买日期 | **第 2 级**（先于第 3 级），`PRELIM_INELIGIBLE` |
| 6 | 三个日期全空，且无排除条件触发 | 第 3 级，`INSUFFICIENT_INFO`，`calcStartDate` 为 null |
| 7 | 用户手填 `customExpiryDate` | `warrantySource = USER`，`appliedWarrantyMonths = null`，到期日 = 手填值 |
| 8 | 用户手填 `warrantyMonths` | `warrantySource = USER`，`appliedWarrantyMonths` = 手填值 |
| 9 | 存在 `UNKNOWN` 的排除条件，其余正常在保 | 第 5 级，`MANUAL_VERIFY` |
| 10 | 候选规则为空 | 第 1 级，`MANUAL_VERIFY`，`matchedRuleId` 为 null |
| 11 | 月末：起算日 `2024-01-31` 加 1 个月 | 到期日 = `2024-02-29`（闰年，`plusMonths` 语义） |

补充用例（不在 RULES §8 清单内，但本单要求，用于覆盖 §3.5 的匹配规则）：

| # | 用例 | 期望 |
|---|---|---|
| 12 | 档案 `purchaseChannel` 为空，规则 `applicable_channels = ["OFFICIAL"]` | 规则**不被判掉**，正常命中 |
| 13 | 档案 `modelExact` 为空，规则 `applicable_models = ["14 Pro"]` | 规则**不被判掉** |
| 14 | 同权威等级两条规则区间重叠 | 第 5 级，证据包 `ruleSelection.conflict` 非空 |
| 15 | 权威等级 1 与 2 同时命中 | 取 1 级规则，不判冲突 |
| 16 | 适用日：档案只有 `receiveDate` | `applicableDateSource = "RECEIVE"`，且**不影响**起算日优先级（起算日仍按 `startDatePriority` 走） |
| 17 | 规则既无部件行也无 `WHOLE` 行 | 第 1 级 |

**注意 #16**：这是最容易写错的一条。政策版本口径固定 `purchase → receive → invoice`，起算日口径按规则里的 `start_date_priority` 数组。两条链必须独立实现，不许复用同一个方法。

---

## 九、联调用例（逐条记录，交付时填表）

前置：库中已有 P3 录入的测试规则（`IT_` 前缀、`http(s)` 来源、已发布），以及一条 P2 的测试档案。

| # | 场景 | 预期 |
|---|---|---|
| 1 | 未登录调 `POST /verify/evaluate` | 401 |
| 2 | 用户 B 对用户 A 的档案发起核验 | 404 `ASSET_NOT_FOUND` |
| 3 | 档案 `service_status = SOLD` 发起核验 | 400 `ASSET_STATUS_INVALID` |
| 4 | `reportDate` 为明天 | 400 |
| 5 | `faultComponent` 传 `SCREEN`（非法值） | 400 |
| 6 | `factAnswers` 值传 `"YES"` | 400 |
| 7 | 正常核验（在保、无排除项） | 200，`verdictLevel=6`；DB 新增一条记录 |
| 8 | 同一请求再提交一次 | 200，**新增第二条记录**（不复用旧记录，只增不改） |
| 9 | 核验后响应里的 `recordId` 与 DB 中 `warranty_verify_record.id` 对应 | 一致 |
| 10 | 断言 DB 中 `asset_brand_snapshot` / `asset_model_snapshot` 有值 | 与档案一致 |
| 11 | 断言 `verdict_level` 与 `verdict_status` 配对 | 满足 `ck_verify_record_level_status`（写错会被 DB 拒绝，这里要显式验证） |
| 12 | `GET /verify/exclusions?assetId=&faultComponent=` | 返回规则定义的排除条件；无规则时为 `[]` |
| 13 | `GET /verify/exclusions` 用他人 `assetId` | 404 |
| 14 | `GET /verify/records` | 只返回本人记录，`total` 正确 |
| 15 | `GET /verify/records?assetId=` 传他人档案 | 404 |
| 16 | 逻辑删除档案后查记录列表 | 记录**仍可见**，品牌型号从快照读出，不是空白 |
| 17 | 逻辑删除档案后再发起核验 | 404（已删商品不得发起新核验） |
| 18 | `GET /verify/records/{id}` 查他人记录 | 404 `VERIFY_SNAPSHOT_NOT_FOUND` |
| 19 | 记录详情返回的 `evidencePackage` 结构 | 符合 §3.6，`exclusions` 每条带 `answer` |
| 20 | 档案部件手填了 `customExpiryDate` 后核验 | `warrantySource=USER`、`appliedWarrantyMonths=null`、到期日 = 手填值 |
| 21 | 档案有延保记录时核验 | `nextAction` 带延保提示，**但 `verdictLevel` 不因延保改变** |
| 22 | 前端：从档案详情发起核验 → 三步走完 | 结论卡显示级别与三个日期，无「建议换新」字样 |

---

## 十、验收标准

1. RULES §8 的 11 条引擎用例 + 本单补充的 6 条（共 17 条）全部通过，逐条列名
2. 22 条联调用例全部通过，记录表填满
3. 引擎包内 `grep` 不到 `org.springframework`、`com.baomidou`、`java.io`、`java.net`、`LocalDate.now()`、`DateUtil`（交付时贴 `grep` 结果）
4. 六级顺序没有被打乱：第 2 级先于第 3、4 级有专门用例（#5）
5. `engine` 无状态：同一输入连调两次结果完全相同（可用一条单测断言 `equals`）
6. 历史记录只增不改；档案逻辑删除后记录仍可查（用例 #16 / #17）
7. 前端核验三步走通，结论卡六种级别都有对应样式（可用假数据或临时规则验，验完删掉）
8. `mvn clean verify` 全绿
9. `npm run build` 通过（含 `vue-tsc`），`npm run lint` 无 error
10. 浏览器 Console 无报错
11. 四宽度截图齐全（375 / 768 / 1024 / 1440），含核验三步与记录详情

---

## 十一、绝对禁止

- 改 `RULES.md`、`AGENTS.md`、`init.sql`；执行 DDL、清库、`TRUNCATE`、无 `WHERE` 的 DELETE
- 在 `engine` 包里使用 Spring Web、MyBatis、任何 IO、`LocalDate.now()`、`DateUtil`
- 把六级判定逻辑写进 service / controller / SQL
- 调整 §5.4 的六级顺序；把第 2 级挪到第 3、4 级之后
- 把「适用日口径」和「起算日优先级」合成一套（RULES §5.5 明令禁止）
- 用 `天数 ÷ 30` 或 `月数 × 30` 算到期日；用手写日期运算代替 `plusMonths`
- 让延保参与结论判定，或修改 `calc_exp_date`
- 修改 / 删除 `warranty_verify_record` 的已有行
- 依赖 `@TableLogic` 的默认过滤去查历史记录
- 写任何经济性红线 / 维修换新建议（P5 才做）
- 凭记忆编造品牌保修期或规则来「让用例跑通」——测试数据一律用 `IT_` / 测试品牌这类明显虚构的值
- 引入任何新依赖（前后端都不行）
- 把「跑不起来」说成「跑通了」；未验证的项必须在汇报里单列

---

## 十二、交付汇报格式

1. 改动文件清单（新增 / 修改 / 删除），标注属于 A / B / C / D 哪段
2. 引擎的输入输出 record 定义（贴代码）、引擎类是否加 `@Service` 及理由
3. 17 条引擎单元测试清单（用例名 + 通过与否 + 断言要点）
4. 引擎纯净性 `grep` 结果
5. `mvn clean verify` 与 `npm run build` 的实际输出摘要
6. 22 条联调用例记录表（实际结果 + 通过与否 + 备注）
7. 四张截图
8. 与本单的偏差及原因
9. 遗留问题与未验证项（集成测试是否已写但未运行，必须明说）

本轮结束后不要自行开始 P5，等确认。
