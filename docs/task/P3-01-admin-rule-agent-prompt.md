# P3-01 · 管理员规则库与官方渠道后台 前后端开发 Prompt

你是本项目的 Coding Agent。本轮任务：**把「保修规则库」和「官方售后渠道」做成管理员可维护的后台**——版本化规则的草稿 / 发布 / 撤回 / 新增版本生命周期，部件月数与排除条件的捆绑维护，官方渠道与保外价目 CRUD，以及对应的管理端界面。

本单只做 P3。**六级核验引擎、经济性红线、核验记录、消费者端「官方渠道」展示页都不在本轮**，不要提前写。

---

## 一、开工前必须读完

按顺序：

1. `backend/RULES.md` —— 硬约束，冲突时以它为准；重点 §3.3（类型与命名 / 乐观锁）、§3.4（无外键完整性表）、§3.5（删除策略）、§5.5（发布前置校验）、§5.8（政策数据真实性）、§6（安全）
2. `backend/AGENTS.md` —— 目录、命名、禁止事项；重点 §3（`controller/admin/` 子包）、§6（接口草案）、§9 禁止事项
3. `backend/sql/init.sql` 中 `warranty_rule`、`warranty_rule_component`、`warranty_rule_exclusion`、`brand_service_channel`、`brand_service_price` 五段（含列 COMMENT 与全部 CHECK）
4. 本文件

然后核对现状，**不要凭本单猜代码**：

- 后端：`common/BaseResponse`、`common/ErrorCode`、`common/UserContext`、`exception/ThrowUtils`、`exception/BusinessException`、`config/MybatisPlusConfig`（MetaObjectHandler）、`interceptor/AuthInterceptor`（`ADMIN_PATH_PREFIX` 与角色校验已经就位，**不要改它**）、`entity/ConsumerAsset`（实体注解写法参考）、`config/AppJwtProperties`（`@ConfigurationProperties` 写法参考）、`service/impl/ConsumerAssetServiceImpl`（事务与归属校验写法参考）、`vo/PageVO`
- 前端：`src/api/request.ts`、`src/api/types.ts`、`src/router/index.ts`、`src/stores/user.ts`、`src/styles/tokens.css`、`src/styles/app.css`、`src/components/AppLayout.vue`、`src/views/asset/AssetListView.vue`（列表页与统计卡写法参考）

**第一轮只出计划，不写代码。** 用不超过 15 行回答：改哪些文件、分几步、每步怎么验、预判哪里会卡。等确认后再动手。

---

## 二、范围

### 做

- `warranty_rule` 的版本化增删改查：草稿编辑、发布、撤回、由旧版派生新版本、草稿物理删除
- `warranty_rule_component`（部件保修月数）与 `warranty_rule_exclusion`（免责排除条件）作为规则的一部分**整体提交**，只在草稿态可改
- 发布前置校验三项（RULES §5.5），不通过给具体原因
- `row_version` 乐观锁：并发编辑同一草稿必须被拦住，前端给「已被他人修改，请刷新」
- `brand_service_channel` 与 `brand_service_price` 的 CRUD（价目随渠道整体提交，删渠道先删价目）
- 前端管理端：应用外壳支持管理员入口、规则列表、规则编辑器、渠道列表、渠道编辑器
- 前后端联调与验收记录

### 不做（越界即返工）

- `engine/ruletree`、`engine/redline`、`/api/v1/verify/**`、`warranty_verify_record` 的任何读写
- 消费者端「查看官方渠道」页面与 `/api/v1/official-channels/lookup` 接口（P4 才接）
- 管理员账号的创建、管理、启停（`sys_user` 本轮只读不写；账号由人类手动插入）
- 规则文本导入 / 导出、富文本编辑器、政策原文抓取
- 批量操作、软删除、回收站、审计日志表
- 修改 `RULES.md`、`AGENTS.md`、`init.sql`，或执行任何 DDL
- 新增前后端依赖；改动认证模块的接口路径、返回结构、JWT / Redis / 拦截器逻辑
- 凭记忆编造任何品牌保修期、免责条款、官方热线或价目（RULES §5.8）

---

## 三、数据与校验（唯一事实来源是 init.sql，下面只做提醒）

### warranty_rule

| 字段 | 类型 | 规则 |
|---|---|---|
| `rule_code` | String | 必填，≤32，**大写字母 + 数字 + 下划线**，如 `APPLE_PHONE_STD`；同编码多行 = 不同版本；**新建后不可改** |
| `version_no` | Integer | 必填，≥1；同 `rule_code` 内唯一且递增；**由系统分配，不接受前端传入** |
| `brand_name` | String | 必填，≤64 |
| `category_code` | String | 必填，≤32；**不加枚举校验**，前端给常用下拉 + 允许自由填 |
| `applicable_models` | List\<String\> | 必填（可为空数组）；空数组 = 该品类全部型号；元素去首尾空格、去空串、去重，单个 ≤128，总数 ≤200 |
| `applicable_channels` | List\<String\> | 必填（可为空数组）；空数组 = 不限渠道；取值须在 `PurchaseChannel` 枚举内（`OFFICIAL` / `AUTH_STORE` / `THIRD_PARTY` / `OVERSEAS` / `SECOND_HAND`） |
| `authority_level` | Integer | 必填，1–4；`1` 法规 / `2` 品牌官方 / `3` 渠道承诺 / `4` 其他 |
| `effective_start_date` | LocalDate | 必填 |
| `effective_end_date` | LocalDate | 可空 = 长期有效；非空时 `>= effective_start_date` |
| `start_date_priority` | List\<String\> | 必填；元素取自 `INVOICE` / `RECEIVE` / `PURCHASE`；**非空、无重复**；默认 `["INVOICE","RECEIVE","PURCHASE"]` |
| `fulfillment_mode` | String | 可空；`REPLACE` / `REPAIR` / `ONSITE` |
| `source_url` | String | 可空（草稿可空）；≤512；**发布时必填**；必须是 `http://` 或 `https://` 开头 |
| `policy_snapshot_text` | String | 可空；≤20000 |
| `is_published` / `published_at` / `row_version` | — | **只由服务端改写**，请求体里出现一律忽略 |

`is_published` 与 `published_at` 的关系（务必理解，别写反）：

- 草稿：`is_published = false` 且 `published_at IS NULL`
- 已发布：`is_published = true` 且 `published_at` 非空
- **撤回后**：`is_published = false` 且 **`published_at` 保留原值** —— 所以「有没有发布过」看 `published_at IS NULL`，「当前是否生效」看 `is_published`，两者不能混用

### warranty_rule_component

- 与规则**一起提交、一起替换**（草稿态全量覆盖：先删该 `rule_id` 下全部行，再插入）
- `component_type` 必须来自 `ComponentType` 枚举（`WHOLE` / `MAINBOARD` / `PANEL` / `BATTERY` / `ADAPTER` / `CHARGING_CASE` / `EARBUD_UNIT`），同一规则内不得重复
- `warranty_months` 必填，0–600；`0` 表示该部件不在本规则保障范围内
- 前端必须能直观看出「没写 WHOLE 行」和「WHOLE 行写 0」的区别，并给出提示

### warranty_rule_exclusion

- 同样随规则整体提交、草稿态全量覆盖
- `exclusion_code` 必填，≤32，**大写字母 + 数字 + 下划线**，同一规则内唯一
- `exclusion_label` 必填，≤128
- **`exclusion_code` 是事实确认单的键**：P4 的事实确认单只能提交这里定义过的编码（RULES §5.5「只有定义过的编码才参与排除判断」）。编辑器里要明确提示这一点，常用编码给建议列表（`LIQUID_DAMAGE` 液体侵入 / `IMPACT_DAMAGE` 外力碰撞 / `UNAUTHORIZED_REPAIR` 非授权拆修），**但只作为输入建议，不限制自由填**

### brand_service_channel

- `brand_name` 必填 ≤64；`category_code` 必填 ≤32；`(brand_name, category_code)` 全局唯一
- `official_hotline` ≤32；`warranty_query_url` / `service_map_url` / `online_repair_url` ≤512 且为 http(s)；`mail_repair_guide` 纯文本；`remark` ≤255

### brand_service_price

- 与渠道**一起提交、一起替换**：改渠道时在同一事务内先删该 `channel_id` 全部价目再插入
- `service_item_name` 必填 ≤64，同一渠道内唯一
- `component_type` 可空（空 = 不限部件），非空时必须在 `ComponentType` 枚举内
- `reference_price` 必填，`BigDecimal`，**≥0，最多两位小数**；禁止 `double`/`float`
- `price_note` ≤255

---

## 四、接口契约

统一前缀 `/api/v1`，响应体沿用 `BaseResponse<T>`。全部在 `/api/v1/admin/**` 下，**必须走现有 `AuthInterceptor` 的角色校验（`/api/v1/admin` 前缀自动要求 ADMIN），不要自己再造一套权限判断**。越权由拦截器返回 403 `NO_PERMISSION`，业务代码里不用重复判角色。

### 4.1 规则

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/v1/admin/rules` | 分页列表（默认按 `brand_name`, `category_code`, `rule_code`, `version_no` 排序） |
| GET | `/api/v1/admin/rules/{id}` | 详情（含部件月数与排除条件） |
| POST | `/api/v1/admin/rules` | 新建草稿（含子表） |
| PUT | `/api/v1/admin/rules/{id}` | 编辑草稿（含子表全量覆盖） |
| POST | `/api/v1/admin/rules/{id}/publish` | 发布 |
| POST | `/api/v1/admin/rules/{id}/withdraw` | 撤回发布 |
| POST | `/api/v1/admin/rules/{id}/new-version` | 基于该版本派生新草稿 |
| DELETE | `/api/v1/admin/rules/{id}` | 物理删除草稿 |

列表参数：`page`（默认 1）、`size`（默认 10，1–50）、`keyword`（匹配 `rule_code` / `brand_name`）、`categoryCode`、`authorityLevel`、`ruleCode`（精确，用于看某编码的版本历史）、`published`（`true` / `false`，空 = 不限）。

列表行出参 `AdminRuleVO`（**列表不带子表**）：

```json
{
  "id": 1, "ruleCode": "IT_PHONE_STD", "versionNo": 1,
  "brandName": "测试品牌", "categoryCode": "PHONE",
  "authorityLevel": 2, "effectiveStartDate": "2025-01-01", "effectiveEndDate": null,
  "fulfillmentMode": "REPAIR", "sourceUrl": "https://example.com/policy",
  "isPublished": true, "publishedAt": "2026-10-29 10:00:00",
  "legacy": false, "rowVersion": 3
}
```

- `legacy`：该行**已被同一 `ruleCode` 的更高版本收口过**（即存在同编码、`effective_end_date` 非空的「后继版本」）时为 `true`，列表给「已被 v{n} 取代」的标记。判不出来就明确写「未实现」并在汇报里单列，**不要臆造一个字段含义**

详情出参 `AdminRuleDetailVO` = 列表行 + 两个子列表：

```json
{
  "...": "同上",
  "applicableModels": ["14 Pro"],
  "applicableChannels": ["OFFICIAL"],
  "startDatePriority": ["INVOICE", "RECEIVE", "PURCHASE"],
  "policySnapshotText": "……",
  "components": [{ "componentType": "WHOLE", "warrantyMonths": 12 }],
  "exclusions": [{ "exclusionCode": "LIQUID_DAMAGE", "exclusionLabel": "液体侵入" }]
}
```

写请求体 `AdminRuleSaveRequest`：

```json
{
  "ruleCode": "IT_PHONE_STD",
  "brandName": "测试品牌",
  "categoryCode": "PHONE",
  "applicableModels": [],
  "applicableChannels": [],
  "authorityLevel": 2,
  "effectiveStartDate": "2025-01-01",
  "effectiveEndDate": null,
  "startDatePriority": ["INVOICE", "RECEIVE", "PURCHASE"],
  "fulfillmentMode": "REPAIR",
  "sourceUrl": null,
  "policySnapshotText": null,
  "components": [{ "componentType": "WHOLE", "warrantyMonths": 12 }],
  "exclusions": [],
  "rowVersion": 0
}
```

- `version_no` **不在写请求里**：新建时服务端取该 `rule_code` 已有最大值 +1；派生新版本时由服务端另行赋值
- `rowVersion`：编辑与发布 / 撤回 / 派生 / 删除**都必须传**，用于乐观锁；新建忽略

`new-version` 请求体只需 `{"rowVersion": 0}`（针对源版本）。返回新草稿的 `id`。

### 4.2 发布 / 撤回 / 派生 / 删除的语义（逐条实现，不许合并简化）

**发布 `POST /{id}/publish`** —— 同一事务内按顺序做：

1. 读规则，不存在 → 404 `WARRANTY_RULE_NOT_FOUND`；`is_published = true` → 400「该版本已发布」
2. 校验 `rowVersion` 命中，否则 409 `RULE_VERSION_CONFLICT`
3. **发布三项校验**（RULES §5.5），任一不过给带具体原因的业务异常：
   - `source_url` 非空且为 http(s) 地址（缺失时文案要指向「政策来源链接」，别只说「参数错误」）
   - 同 `rule_code`：**必须存在上一版本**，且上一版本 `effective_end_date` 非空（已收口），并且本版 `effective_start_date` 严格晚于上一版 `effective_start_date`。若是该编码的**首个版本**，本条不适用，直接通过
   - 同 `brand_name + category_code + authority_level` 的**其它已发布**规则（排除自身），生效区间不得重叠：`[start, end]` 两两比较，`end` 为空视为无穷远。给出冲突的 `rule_code#version_no` 与区间
4. 置 `is_published = true`、`published_at = 当前时刻`（`LocalDateTime.now()`，只有发布这一刻写、之后永不改写）

**撤回 `POST /{id}/withdraw`**：只把 `is_published` 置 `false`，**`published_at` 保留**；已撤回的再撤回 → 400。

**派生新版本 `POST /{id}/new-version`**（这是"改政策"的唯一入口）：

1. 源版本必须已发布（`published_at` 非空）且 `is_published = true`，否则 400「只有已发布的版本才能派生新版本」
2. **先收口源版本**：若源版本 `effective_end_date` 为空，置为**本版 `effective_start_date` 减 1 天**；若已非空则保持不动
3. 复制主表全部业务字段 + 两张子表，`version_no = 源版本 + 1`，`is_published = false`，`published_at = NULL`，`row_version = 0`
4. 新草稿的 `source_url` 等字段沿用源版本，由管理员在编辑器里改
5. 同一事务内完成 2 与 3；返回新 `id`

**删除 `DELETE /{id}`**：仅 `published_at IS NULL` 的草稿可删（`published_at` 非空的判 400，**不是**看 `is_published`）。同一事务内先删两张子表再删主表。

### 4.3 官方渠道

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/v1/admin/official-channels` | 分页列表（含价目条数） |
| GET | `/api/v1/admin/official-channels/{id}` | 详情（含价目全量） |
| POST | `/api/v1/admin/official-channels` | 新建（含价目） |
| PUT | `/api/v1/admin/official-channels/{id}` | 编辑（价目全量替换） |
| DELETE | `/api/v1/admin/official-channels/{id}` | 物理删除（同事务先删价目） |

列表参数：`page`、`size`、`keyword`（匹配 `brand_name`）、`categoryCode`。

出参 `AdminChannelVO` / `AdminChannelDetailVO`：

```json
{
  "id": 1, "brandName": "测试品牌", "categoryCode": "PHONE",
  "officialHotline": "0000-00000000", "warrantyQueryUrl": null,
  "serviceMapUrl": null, "onlineRepairUrl": null,
  "mailRepairGuide": null, "remark": null, "priceCount": 2,
  "prices": [
    { "serviceItemName": "更换屏幕总成", "componentType": "PANEL",
      "referencePrice": 599.00, "priceNote": "含工时费" }
  ]
}
```

- 价目对象**不带 `id`**：整表替换语义，前端也不需要回传主键
- 新建 / 编辑时 `(brand_name, category_code)` 撞唯一约束 → 400，文案「该品牌 + 品类已存在渠道记录」，不要把数据库约束异常抛给前端

### 4.4 错误码

加到 `common/ErrorCode`，集中管理，不要散落魔法数字：

| 枚举名 | code | 文案 |
|---|---|---|
| `WARRANTY_RULE_NOT_FOUND` | 404 | 已存在，复用 |
| `ADMIN_RULE_VERSION_CONFLICT`（或同义命名，新增） | 409 | 该规则已被他人修改，请刷新后重试 |
| `ADMIN_RULE_ALREADY_PUBLISHED`（新增） | 400 | 该版本已发布，如需修改政策请派生新版本 |
| `ADMIN_RULE_ALREADY_WITHDRAWN`（新增） | 400 | 该版本未处于发布状态 |
| `ADMIN_RULE_NOT_DRAFT`（新增） | 400 | 只有草稿可以修改或删除 |
| `ADMIN_RULE_PUBLISH_INVALID`（新增） | 400 | 发布校验未通过（具体原因用 `BusinessException` 的第二参数覆盖） |
| `ADMIN_CHANNEL_DUPLICATE`（新增） | 400 | 该品牌 + 品类已存在渠道记录 |

**统一响应体是否支持 409**：先看 `GlobalExceptionHandler` 现有实现。如果它只按 `ErrorCode.code` 映射 HTTP 状态，直接在枚举里写 409 即可；如果它固定返回 200 + 业务码，就沿用现有约定（`code` 写 409，HTTP 仍是 200），**在汇报里说明你选了哪种、为什么**，不要为此改动全局异常处理的行为。

---

## 五、后端实现要求

- 包结构：`controller/admin/`（`AdminWarrantyRuleController`、`AdminOfficialChannelController`）、`service` + `service/impl`、`mapper`、`entity`、`dto`、`vo`、`enums`
- Entity：`@TableName`、`@TableId(type = IdType.AUTO)`；`WarrantyRule.rowVersion` 加 `@Version`，并**确认 `MybatisPlusConfig` 里已注册 `OptimisticLockerInnerInterceptor`**，没有就补上（这是配置类，不是第三方依赖）；`is_published` / `published_at` / `row_version` 照实映射，`MetaObjectHandler` 负责 `created_at` / `updated_at`
- **JSONB 映射**：`applicable_models` / `applicable_channels` / `start_date_priority` 三个 `jsonb` 列，映射为 `List<String>`。禁用 `JSONUtil`（RULES §4），用 Jackson 3。落地方式二选一，选完在汇报里说明理由：
  - (a) 实体字段声明为 `String`，在 Service 层用 Jackson 显式序列化 / 反序列化（`select` 后转 VO、`insert` 前转字符串）
  - (b) 自定义 `TypeHandler`（继承 `BaseTypeHandler<List<String>>`，内部用注入的 Jackson `ObjectMapper`），实体字段直接是 `List<String>`
  无论哪种，**禁止用字符串手拼 JSON**（RULES §3.3）。写入前必须保证入库值 `jsonb_typeof = 'array'`
- 校验分两层：DTO 上加 `jakarta.validation` 注解做格式校验；跨字段规则（日期先后、`startDatePriority` 去重、子表内部唯一、发布三项）在 Service 里做，抛 `BusinessException(ErrorCode.xxx, "可直接展示的中文原因")`
- 事务：写操作全部 `@Transactional(rollbackFor = Exception.class)`；**发布、派生、删除草稿、替换子表、删除渠道**都必须在同一事务内把父子表一起改完（RULES §3.4）
- 乐观锁：更新时用带 `rowVersion` 的 `updateById`，**影响行数为 0 就按冲突处理**（抛上面的 409 码），不要静默成功
- 列表必须分页且禁止 `SELECT *`；子表按 `rule_id` / `channel_id` 一次查出再在内存分组，**不要在循环里查库**（N+1）
- Entity 不得直接返回；一律转 VO
- `enums` 新增取值必须与 SQL CHECK 逐字一致：`AuthorityLevel`（1–4，带中文描述）、`FulfillmentMode`（`REPLACE` / `REPAIR` / `ONSITE`）、`StartDateSource`（`INVOICE` / `RECEIVE` / `PURCHASE`）。`PurchaseChannel`、`ComponentType` 已存在，直接复用
- **`authority_level` 按 RULES §3.3 用 `SMALLINT`，不做成字符串枚举**；但对外给中文描述（法规 / 品牌官方 / 渠道承诺 / 其他）
- 日志：发布、撤回、派生、删除要打 `info` 日志，包含 `ruleCode#versionNo` 与操作人 `userId`；**禁止打印完整规则正文**
- **不写 `sys_user`**：本轮没有任何创建管理员的入口。本地自测时由人类手动插入 ADMIN 行，你在汇报里给出对应 SQL（只写在汇报里，不写进任何文件）

---

## 六、前端设计规范

### 6.1 外壳与权限（改 `AppLayout.vue`，不要重写）

- 现有 `AppLayout` 的侧栏是写死的消费者导航。改造原则：**导航按 `userStore.user?.role` 分支渲染**
  - `CONSUMER`：维持现状（`设备档案` + 两个「P4开放」占位）
  - `ADMIN`：显示 `规则库`（`/admin/rules`）与 `官方渠道`（`/admin/channels`）两组入口；`设备档案` 是否保留由你决定，决定后在汇报里说明
- 侧栏底部角色文案：ADMIN 显示「管理员」，不要沿用「消费者用户」
- 品牌徽标上的阶段标记从 `P2` 改为 `P3`
- 路由新增：`/admin/rules`、`/admin/rules/new`、`/admin/rules/:id`、`/admin/channels`、`/admin/channels/new`、`/admin/channels/:id`，全部 `requiresAuth: true` 并新增 `meta.requiresAdmin: true`
- 路由守卫：`requiresAdmin` 且 `userStore.user.role !== 'ADMIN'` → 重定向 `/assets` 并给一次提示。**这只是体验兜底，真正的权限在后端拦截器**；别把判断写死在前端
- 进入 admin 页面时若 `userStore.user` 还没拉取，先 `fetchMe()` 再判断，避免刷新后被误踢

### 6.2 规则列表页 `/admin/rules`

自上而下：

1. 标题「保修规则库」+ 副标题「版本化维护，已发布版本不可原地修改」+ 右侧主按钮「新建规则」
2. 工具条：关键词（规则编码 / 品牌）、品类筛选、权威等级筛选、状态筛选（全部 / 仅草稿 / 仅已发布）
3. 表格（`<table>`，不是卡片网格——这里要横向对比多列）：
   `规则编码#版本` · 品牌 / 品类 · 权威等级（中文 + 数值徽标） · 生效区间 · 状态 · 部件 / 排除条数 · 更新时间 · 操作
   - 状态胶囊三态：`草稿`（灰） / `已发布`（绿，用 `--success`） / `已撤回`（琥珀，用 `--accent`）。**「已撤回」= `publishedAt` 非空且 `isPublished = false`**，别和草稿混为一谈
   - 已被后续版本收口的行，在版本号后加「已被 v{n} 取代」的弱化标记
4. 行操作：`编辑`（仅草稿）/ `查看`（已发布过）/ `发布` / `撤回` / `派生新版本` / `删除`（仅草稿）。不适用的操作**置灰而不是隐藏**，`title` 写明原因（如「已发布版本不可编辑」）
5. 分页器
6. 空态：「还没有规则」+ 新建入口；筛选无结果：「换个条件试试」

### 6.3 规则编辑器 `/admin/rules/new` · `/admin/rules/:id`

单页长表单，**滚动分区**，分组：

- `01 识别与归属`：规则编码（新建可填、编辑只读）、品牌、品类、权威等级、履约方式
- `02 适用范围`：适用型号（可增删的标签输入，空 = 全部型号）、适用渠道（多选 `PurchaseChannel`，空 = 不限）
- `03 生效区间与起算`：生效起始日、失效日（可空，勾选「长期有效」后禁用）、起算日优先级（**可上下调序的三个勾选项，至少选一个**）
- `04 部件保修月数`：七种 `ComponentType` 各一行，`月数` 数字输入（0–600），未填的行视为「不配置」并在提交时剔除；`0` 要额外提示「0 表示本规则不保障该部件」
- `05 免责排除条件`：可增删行，`编码` + `展示文案`；编码旁给常用建议（三个 `.chip`）；区内提示「这里的编码就是核验时事实确认单的键，改了等于换了判定口径」
- `06 政策来源`：来源链接、政策原文快照（多行文本，等宽字体，可折叠）
- 顶部操作条：`返回` · `保存草稿` · `发布`（草稿态才显示）· 状态胶囊与 `rowVersion`

**已发布过的规则进编辑器一律只读**：所有输入 `disabled`，顶部提示条「已发布版本不可修改，请点「派生新版本」后再编辑」，只保留「派生新版本」和「返回」。

校验与提示：

- 失焦校验单字段，提交全量校验，不通过不发请求
- 规则编码：`^[A-Z][A-Z0-9_]{1,31}$`，文案「编码需为大写字母开头的大写字母或数字或下划线，最长 32 位」
- `startDatePriority` 为空 →「至少选择一个起算日优先级」
- 部件类型重复 / 排除编码重复 → 行内红字，指向重复的那一行
- 发布失败：把后端返回的 `message` 原样显示在顶部提示条，**并把焦点滚到对应分区**（来源链接缺失 → 滚到 06；区间冲突 → 滚到 03 并高亮冲突信息）
- `rowVersion` 冲突（409 或对应业务码）：弹确认框「该规则已被他人修改」，提供「刷新」按钮重新拉取详情，**不要自动覆盖**

### 6.4 官方渠道页面 `/admin/channels` · `/admin/channels/:id`

- 列表：表格（品牌 · 品类 · 官方热线 · 已收录价目数 · 更新时间 · 操作），工具条同上（关键词 / 品类）
- 编辑器：`01 渠道信息`（品牌、品类、热线、三个入口链接、寄修说明、备注）+ `02 保外价目`（可增删行：维修项名称、对应部件类型「不限」/枚举、参考价、价格口径说明）
- 价目区提示「价格是经济性红线的唯一数据来源，请以官方公示为准；本轮不参与计算，P5 才用」
- 保存语义说明放在页脚小字：「保存会整体替换该渠道下的价目」

### 6.5 样式与可访问性

- 只允许用 `tokens.css` 的变量取色；新样式写 `src/styles/admin.css`，类名统一 `admin-` 前缀；能复用的 `app-` 类直接复用
- 不引 UI 库、图标库；图标内联 SVG，1.5px 线宽
- 表格在 `<900px` 允许横向滚动，但**外层容器不能撑破页面**（`overflow-x: auto` 加在表格容器上，不是 `body`）
- 每个输入有 `<label for>`；错误态 `aria-invalid` + `aria-describedby`；只读态用 `readonly` / `disabled` 且视觉可辨
- 按钮 / 链接键盘可达，`:focus-visible` 用 `--accent` 2px 外环
- 375 / 768 / 1024 / 1440 四宽度无页面级横向滚动、无重叠

---

## 七、执行顺序（每段结束停下汇报）

| 阶段 | 内容 | 出口条件 |
|---|---|---|
| A | 后端：枚举、实体、JSONB 映射、乐观锁拦截器、规则全生命周期、渠道与价目、错误码 | `mvn clean verify` 全绿 |
| B | 前端：路由与守卫、侧栏分支、规则列表 / 编辑器、渠道列表 / 编辑器、样式 | `npm run build` 通过（含 `vue-tsc`） |
| C | 前后端联调 | 下面 20 条用例全部记录 |

不要跨阶段并行；一次只改一类文件，改完立刻构建。

**关于测试**：A 段要能证明「发布三项校验」和「乐观锁」真的生效。单元测试不连外部服务（RULES §8），可以直接 `new` Service 实现类 + Mockito mock Mapper（参考现有 `ConsumerAssetServiceTest` 的组织方式）。如果现有测试基类不适合，**不要把集成测试塞进默认构建**——集成测试按 RULES §8 打 `integration` 标签、默认不跑，交付时明确写「已写但未运行」。

---

## 八、联调用例（逐条记录，交付时填表）

前置：人类已手动在 `sys_user` 插入一个 `role = ADMIN` 的账号（密码由你按 `BCryptPasswordEncoder` 生成后请人类写入，**不要把明文密码写进任何提交文件**）。

| # | 场景 | 预期 |
|---|---|---|
| 1 | CONSUMER 访问 `GET /api/v1/admin/rules` | 403 `NO_PERMISSION` |
| 2 | 未登录访问任意 `/api/v1/admin/**` | 401 |
| 3 | ADMIN 新建草稿（含 1 个部件月数、1 个排除条件） | 200，返回 id，`isPublished=false`、`publishedAt=null`、`versionNo=1` |
| 4 | 同 `rule_code` 再新建一条草稿 | `versionNo=2`，**两条草稿并存**（RULES D6：允许多版草稿） |
| 5 | 草稿缺 `source_url` 时发布 | 400，文案指向「政策来源链接」 |
| 6 | 补上 `source_url` 后发布 v1 | 200，`isPublished=true`、`publishedAt` 有值 |
| 7 | 对已发布的 v1 调用 `PUT`（改生效日） | 400「已发布版本不可修改…」，DB 中该行业务字段未变 |
| 8 | 对已发布的 v1 直接发布 | 400「该版本已发布」 |
| 9 | 发布 v2 草稿（v1 尚未收口） | 400，提示上一版区间未收口 |
| 10 | 对 v1 派生新版本 | 200；v1 的 `effectiveEndDate` 变为「v2 起始日 − 1 天」；新草稿 `versionNo=2`、`publishedAt=null` |
| 11 | 编辑派生出的草稿并发布 | 200，v2 已发布；v1 仍 `isPublished=true` 且区间已收口 |
| 12 | 构造同品牌 + 品类 + 权威等级、区间重叠的另一条已发布规则 | 400，文案里包含冲突的 `ruleCode#versionNo` 与区间 |
| 13 | 把重叠规则的 `authorityLevel` 改成 3 后再发布 | 200（不同权威等级不算重叠） |
| 14 | 撤回 v2 | 200；`isPublished=false` 但 `publishedAt` **仍有值**；列表状态显示「已撤回」 |
| 15 | 删除已发布过的 v1 | 400；删除从未发布过的草稿 | 200，子表一并消失 |
| 16 | 两人（两个浏览器标签）同时打开同一草稿，先后保存 | 后保存者收到冲突码，提示「已被他人修改」，DB 里是第一次保存的内容 |
| 17 | 编辑草稿的子表（增删部件 / 排除条件）后保存 | 子表被完整替换，无残留旧行 |
| 18 | 新建渠道 + 2 条价目；再编辑为 1 条价目 | 首次 `priceCount=2`，编辑后为 1，DB 中旧价目行已删除 |
| 19 | 新建与已有记录同 `(品牌, 品类)` 的渠道 | 400「该品牌 + 品类已存在渠道记录」 |
| 20 | 删除渠道 | 200；该 `channel_id` 下价目行全部消失 |

补一条前端专项（不占用例号但必须做）：ADMIN 登录后侧栏出现 `规则库` / `官方渠道`，CONSUMER 登录后看不到；直接手输 `/admin/rules` 用 CONSUMER 身份访问，被重定向到 `/assets` 且后端返回 403。

---

## 九、验收标准

1. 20 条用例全部通过，记录表填满
2. 「已发布规则不可原地改，只能新增版本」在**接口、前端、数据库三层**都能观察到（AGENTS §7 的 P3 验收项）
3. 发布三项校验各自至少有一个失败用例，文案能直接给用户看
4. 乐观锁冲突能被拦住且有友好提示，不静默覆盖
5. 前端规则库 / 渠道全流程可用，刷新后数据不丢；已发布规则进编辑器确实只读
6. 所有 `/api/v1/admin/**` 接口都经 `AuthInterceptor` 鉴权，代码里没有第二套权限判断
7. `mvn clean verify` 全绿
8. `npm run build` 通过（含 `vue-tsc`），`npm run lint` 无 error
9. 浏览器 Console 无报错（含 CONSUMER 被重定向的那条路径）
10. 四宽度截图齐全（375 / 768 / 1024 / 1440），含规则列表、规则编辑器、渠道编辑器

---

## 十、绝对禁止

- 改 `RULES.md`、`AGENTS.md`、`init.sql`
- 执行 DDL、清库、`TRUNCATE`、无 `WHERE` 的 DELETE；Redis `FLUSHALL` / `FLUSHDB` / `KEYS`
- 连接本项目以外的数据库或 Redis；未经通知连本项目云库跑集成测试
- 给 `warranty_rule` 加物理删除已发布行的"后门"，或以 `is_published = false` 作为「可删」判断（必须看 `published_at IS NULL`）
- 撤回时清空 `published_at`
- 用 `version_no` 当乐观锁、或用 `row_version` 当业务版本号（RULES §3.3 明确禁止混用）
- 在 controller 里写业务逻辑、把 Entity 直接返回前端
- 在 `engine` 包没建立前提前造核验逻辑；写任何 `/api/v1/verify/**`
- 凭记忆编造品牌保修期、免责条款、官方热线、价目——**测试数据一律用「测试品牌 / IT_ 前缀」这类明显虚构的值**
- 把管理员明文密码写进任何提交文件、日志或汇报正文
- 引入任何新依赖（前后端都不行）
- 把「跑不起来」说成「跑通了」；未验证的项必须在汇报里单列

---

## 十一、交付汇报格式

1. 改动文件清单（新增 / 修改 / 删除），标注属于 A / B / C 哪段
2. JSONB 映射方案选了 (a) 还是 (b)，理由；409 的 HTTP 状态选法，理由
3. `mvn clean verify` 与 `npm run build` 的实际输出摘要
4. 20 条用例记录表（实际结果 + 通过与否 + 备注）
5. 管理员自测账号的插入方式（SQL 与 BCrypt 口令哈希生成方式，**不含明文口令**）
6. 四张截图
7. 与本单的偏差及原因
8. 遗留问题与未验证项（集成测试是否已写但未运行，必须明说）

本轮结束后不要自行开始 P4，等确认。
