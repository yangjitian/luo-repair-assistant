# P2-01 · 商品档案（前台）前后端开发 Prompt

你是本项目的 Coding Agent。本轮任务：**把「商品档案」做成消费者可用的完整模块**——后端 CRUD + 归属控制，前端工作台列表 / 详情 / 新建编辑 / 部件 / 延保，并完成联调记录。

本单只做 P2。**保修规则、核验引擎、经济性红线、管理端都不在本轮**，不要提前写。

---

## 一、开工前必须读完

按顺序：

1. `backend/RULES.md` —— 硬约束，冲突时以它为准
2. `backend/AGENTS.md` —— 目录、命名、禁止事项
3. `backend/sql/init.sql` 中 `consumer_asset`、`asset_component`、`asset_extended_warranty` 三段（含列 COMMENT 与 CHECK）
4. 本文件

然后核对现状，**不要凭本单猜代码**：

- 后端：`common/BaseResponse`、`common/ErrorCode`、`common/UserContext`、`exception/ThrowUtils`、`config/MybatisPlusConfig`、`interceptor/AuthInterceptor`、`entity/SysUser`、`controller/AuthController`、`service/impl/AuthServiceImpl`
- 前端：`src/api/request.ts`、`src/api/types.ts`、`src/router/index.ts`、`src/styles/tokens.css`、`src/components/AuthLayout.vue`、`src/views/HomeView.vue`

**第一轮只出计划，不写代码。** 用不超过 15 行回答：改哪些文件、分几步、每步怎么验、预判哪里会卡。等确认后再动手。

---

## 二、范围

### 做

- `consumer_asset` 的增删改查、分页、筛选、统计
- `asset_component` 的增删改查
- `asset_extended_warranty` 的增删改查
- 所有接口的登录校验与「仅本人数据」归属校验
- 前端应用外壳、档案列表、档案详情、新建 / 编辑表单、部件与延保维护
- 前后端联调与验收记录

### 不做（越界即返工）

- 六级核验、起算日 / 到期日计算、在保判断、剩余天数
- 保修规则库、管理员后台、官方渠道 / 价目
- 经济性红线
- OCR、图片上传、序列号明文、加密存储
- 批量删除、回收站 / 恢复、导出
- 修改 `init.sql` 或执行任何 DDL
- 新增前端 UI 库 / 图标库 / 外部字体，新增后端依赖
- 改动认证模块的接口路径、返回结构、JWT / Redis / 拦截器逻辑

---

## 三、数据与校验（唯一事实来源是 init.sql，下面只做提醒）

### consumer_asset

| 字段 | 类型 | 规则 |
|---|---|---|
| `category_code` | String | 必填，≤32；**不加枚举 CHECK**，前端给常用品类下拉，允许自由填 |
| `brand_name` | String | 必填，≤64 |
| `series_name` | String | 选填，≤64 |
| `model_exact` | String | 选填，≤128 |
| `serial_no_mask` | String | 选填，≤32；**只收掩码**，前端提示「如 3872\*\*\*\*91」 |
| `purchase_channel` | enum | `OFFICIAL` / `AUTH_STORE` / `THIRD_PARTY` / `OVERSEAS` / `SECOND_HAND`，可空 |
| `purchase_date` / `receive_date` / `invoice_date` | LocalDate | **三者至少填一个**；`receive_date >= purchase_date` |
| `paid_amount` / `current_ref_price` | BigDecimal | 可空，≥0，两位小数 |
| `service_status` | enum | `NORMAL` / `FAULTY` / `INQUIRING` / `SOLD` / `SCRAPPED`，默认 `NORMAL` |
| `remark` | String | 选填 |
| `is_deleted` | — | 由 `@TableLogic` 维护，业务代码不赋值 |

### asset_component

- `component_type`：`WHOLE` / `MAINBOARD` / `PANEL` / `BATTERY` / `ADAPTER` / `CHARGING_CASE` / `EARBUD_UNIT`，必填
- `component_name`：必填，≤64
- `spec_note`：选填，≤128
- `warranty_months` 与 `custom_expiry_date` **互斥**；月数范围 1–600；两者都空表示按规则默认值
- 同一商品下 `(component_type, component_name)` 唯一，重复要给友好提示而不是把约束异常抛给前端

### asset_extended_warranty

- `provider` 必填 ≤64；`policy_no` ≤64；`start_date` / `end_date` 可空且 `end_date >= start_date`；`amount` ≥0；`remark` ≤255
- 只作证据展示，**不参与核验，不影响任何到期日**

---

## 四、接口契约

统一前缀 `/api/v1`，响应体沿用 `BaseResponse<T>`。除认证白名单外，所有接口都需登录。

### 4.1 档案

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/v1/assets` | 分页列表 |
| GET | `/api/v1/assets/stats` | 当前用户各服务状态计数 |
| POST | `/api/v1/assets` | 新建 |
| GET | `/api/v1/assets/{id}` | 详情 |
| PUT | `/api/v1/assets/{id}` | 编辑（整单覆盖可编辑字段） |
| DELETE | `/api/v1/assets/{id}` | 逻辑删除 |

列表参数：`page`（默认 1，≥1）、`size`（默认 10，1–50）、`keyword`（可选，匹配品牌 / 系列 / 型号）、`categoryCode`（可选）、`serviceStatus`（可选）。

分页出参新增 `PageVO<T>`：

```json
{ "records": [], "total": 0, "page": 1, "size": 10 }
```

统计出参：

```json
{ "total": 0, "normal": 0, "faulty": 0, "inquiring": 0, "sold": 0, "scrapped": 0 }
```

### 4.2 部件

| 方法 | 路径 |
|---|---|
| GET | `/api/v1/assets/{assetId}/components` |
| POST | `/api/v1/assets/{assetId}/components` |
| PUT | `/api/v1/assets/{assetId}/components/{componentId}` |
| DELETE | `/api/v1/assets/{assetId}/components/{componentId}` |

### 4.3 延保

| 方法 | 路径 |
|---|---|
| GET | `/api/v1/assets/{assetId}/extended-warranties` |
| POST | `/api/v1/assets/{assetId}/extended-warranties` |
| PUT | `/api/v1/assets/{assetId}/extended-warranties/{warrantyId}` |
| DELETE | `/api/v1/assets/{assetId}/extended-warranties/{warrantyId}` |

### 4.4 归属与错误

- `user_id` **只从 `UserContext.require()` 取**，请求体里的 `userId` 一律忽略
- 访问他人档案、或档案已逻辑删除：**统一返回 404 `ASSET_NOT_FOUND`**，不要用 403（避免暴露「存在但不属于你」）
- 子资源同理：`COMPONENT_NOT_FOUND` / `EXTENDED_WARRANTY_NOT_FOUND`
- 校验失败走 `ErrorCode.PARAMETER_ERROR`，文案要能直接给用户看

---

## 五、后端实现要求

- 包结构：`entity` / `dto` / `vo` / `mapper` / `service` + `service/impl` / `controller`
- 实体用 `@TableName`、`@TableId(type = IdType.AUTO)`；`consumer_asset.is_deleted` 加 `@TableLogic`
- 日期 `LocalDate`、金额 `BigDecimal`；禁用 `Date` / `double`
- `created_at` / `updated_at` 交给现有 `MetaObjectHandler`，不要手写
- 列表必须分页且禁止 `SELECT *`；所有查询带 `user_id` 条件
- 写操作在 `@Transactional` 内先校验归属与状态：子表写入前必须确认档案存在、属于当前用户、`is_deleted = 0`
- 删除档案只置逻辑删除位，**不动子表与核验记录**
- Entity 不得直接返回；一律转 VO
- 新增枚举放 `enums`，取值与 SQL CHECK 逐字一致
- 需要新增错误码时集中加到 `ErrorCode`，不要散落魔法数字

---

## 六、前端设计规范

### 6.1 整体结构

替换现有占位首页，新增应用外壳 `AppLayout.vue`：

- 左侧 196px 深墨侧栏（`--aside`）：品牌行、`设备档案`（当前项，选中态 `--brand` 底）、`保修核验` / `核验记录`（置灰、不可点、标注「后续开放」）、底部账号与退出
- 右侧暖纸主区（`--paper`），内容最大宽 1180px
- `<900px` 侧栏收成 72px 顶部条，仅保留品牌与当前页名
- 路由：`/` 重定向 `/assets`；`/assets` 列表；`/assets/new` 新建；`/assets/:id` 详情；`/assets/:id/edit` 编辑；沿用现有 `requiresAuth` 守卫

### 6.2 列表页

自上而下：

1. 标题「设备档案」+ 副标题 + 右侧主按钮「新建档案」
2. 四张统计卡：全部 / 正常 / 故障 / 询价中，数字用 `stats` 接口
3. 工具条：搜索框（品牌或型号）、品类筛选、服务状态筛选
4. 档案卡片网格（`minmax(280px, 1fr)`）：品牌 + 型号、品类、序列号掩码、服务状态胶囊、部件数
5. 分页器（上一页 / 页码 / 下一页），单页时不显示
6. 空态：没有档案时给「还没有商品档案」+ 新建入口；筛选无结果时给「换个条件试试」

**注意**：本阶段不显示「在保 / 过保 / 剩余天数」——那是 P4 的结论，P2 没有规则可依据，不许自己用日期硬算。

### 6.3 详情页

- 顶部：品牌 + 型号、档案编号、服务状态、右侧「编辑档案」
- 「购买信息」两列描述列表：渠道、购买 / 签收 / 开票日期、实付金额、新品参考价
- 「核心部件」：列表展示类型、名称、月数或指定到期日；右侧「+ 添加部件」；每行可编辑 / 删除
- 「延保记录」：提供方、单号、起止日期、金额；同样支持增删改
- 底部危险区：「删除档案」，二次确认文案要说清「删除后档案不再出现在列表中，历史核验记录仍会保留」
- 部件与延保新增 / 编辑用右侧抽屉或对话框，不要跳页

### 6.4 表单

新建 / 编辑共用一套表单组件，分组：

- `01 基本信息`：品类、品牌、系列、型号、序列号掩码、服务状态
- `02 购买信息`：购买渠道、购买日期、签收日期、开票日期
- `03 价格与备注`：实付金额、新品参考价、备注

校验时机与文案：

- 失焦校验单字段，提交全量校验，不通过不发请求
- 品牌必填「请输入品牌」
- 三个日期至少一个「购买 / 签收 / 开票日期至少填写一个」
- `receive_date < purchase_date` →「签收日期不能早于购买日期」
- 金额 < 0 →「金额不能为负数」
- 服务端错误原样显示在顶部提示条并聚焦

### 6.5 样式与可访问性

- 只允许用 `tokens.css` 的变量取色，新样式写 `src/styles/app.css`，类名统一 `app-` 前缀
- 不引 UI 库、图标库；图标内联 SVG，1.5px 线宽
- 每个输入有 `<label for>`；错误态 `aria-invalid` + `aria-describedby`
- 按钮 / 链接键盘可达，`:focus-visible` 用 `--accent` 2px 外环
- 375 / 768 / 1024 / 1440 四宽度无横向滚动、无重叠

---

## 七、执行顺序（每段结束停下汇报）

| 阶段 | 内容 | 出口条件 |
|---|---|---|
| A | 后端实体 / DTO / VO / Mapper / Service / Controller | `mvn clean verify` 全绿 |
| B | 前端外壳、路由、列表、详情、表单、样式 | `npm run build` 通过（含 `vue-tsc`） |
| C | 前后端联调 | 下面 15 条用例全部记录 |

不要跨阶段并行；一次只改一类文件，改完立刻构建。

---

## 八、联调用例（逐条记录，交付时填表）

| # | 场景 | 预期 |
|---|---|---|
| 1 | 新建档案，只填品类 + 品牌 + 购买日期 | 200，返回 id 与 `service_status=NORMAL` |
| 2 | 三个日期都不填 | 400，日期至少填一个 |
| 3 | 签收日期早于购买日期 | 400 |
| 4 | 实付金额为负 | 400 |
| 5 | 列表分页与关键词 / 品类 / 状态筛选 | 只返回本人数据，`total` 正确 |
| 6 | 查询档案详情 | 200，字段与录入一致 |
| 7 | 编辑档案（改型号与状态） | 200，`updated_at` 变化 |
| 8 | 用户 B 读取用户 A 的档案 | 404 `ASSET_NOT_FOUND` |
| 9 | 用户 B 修改 / 删除用户 A 的档案 | 404，且 A 的数据未变 |
| 10 | 逻辑删除档案 | 200；列表与详情都查不到；DB 中 `is_deleted=1` |
| 11 | 给档案添加部件 | 200，列表可见 |
| 12 | 同档案重复 `(类型, 名称)` 部件 | 400，友好提示 |
| 13 | 部件月数 0 / 601，或月数与指定到期日同时填 | 400 |
| 14 | 延保 `end_date < start_date` 或金额为负 | 400 |
| 15 | 档案删除后访问其部件 / 延保列表 | 404 |

---

## 九、验收标准

1. 15 条用例全部通过，记录表填满
2. 前端列表 / 详情 / 表单 / 部件 / 延保全流程可用，刷新后数据不丢
3. 所有查询与写入都受 `user_id` 约束，越权一律 404
4. 删除档案后子表保留、档案不可再访问
5. `mvn clean verify` 全绿
6. `npm run build` 通过（含 `vue-tsc`），`npm run lint` 无 error
7. 浏览器 Console 无报错
8. 四宽度截图齐全（375 / 768 / 1024 / 1440）

---

## 十、绝对禁止

- 改 `RULES.md`、`AGENTS.md`、`init.sql`
- 执行 DDL、清库、`TRUNCATE`、无 `WHERE` 的 DELETE、Redis `FLUSHALL` / `FLUSHDB` / `KEYS`
- 连接本项目以外的数据库或 Redis
- 在 controller 里写业务逻辑、把 Entity 直接返回前端
- 在 `engine` 包没建立前提前造核验逻辑
- 引入任何新依赖（前后端都不行）
- 把「跑不起来」说成「跑通了」；未验证的项必须在汇报里单列

---

## 十一、交付汇报格式

1. 改动文件清单（新增 / 修改 / 删除），标注属于 A / B / C 哪段
2. `mvn clean verify` 与 `npm run build` 的实际输出摘要
3. 15 条用例记录表（实际结果 + 通过与否 + 备注）
4. 四张截图
5. 与本单的偏差及原因
6. 遗留问题与未验证项

本轮结束后不要自行开始 P3，等确认。
