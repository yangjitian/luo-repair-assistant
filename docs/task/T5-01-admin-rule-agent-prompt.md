# T5-01 · 管理端规则库（列表 + 编辑）前端开发 Prompt

你是本项目的 Coding Agent。本轮任务：**把保修规则列表与规则编辑页从旧 `admin.css` 体系迁到新设计系统**，并按 `DESIGN.md` §7.9 重做筛选、状态呈现、操作与发布校验区。

本单是 T4-02 的下一张卡。T5 拆两张：本单做**规则库两页**（`/admin/rules`、`/admin/rules/new`、`/admin/rules/:id`），渠道两页留给 T5-02。

依据：`DESIGN.md` §0 / §2.3 / §3.3 / §3.4 / §3.6 / §4.3 / §5.1 / §6.1 / §6.2 / §6.4 / §6.5 / §6.7 / §6.8 / §7.9 / §8 / §11 / §12。**与 `DESIGN.md` 冲突以它为准；与 `backend/RULES.md` 冲突以 `RULES.md` 为准。**

---

## 一、开工前必须读完

1. `DESIGN.md` §6.4（操作列最多两个主操作）/ §6.7（禁用 `confirm()`）/ §6.8（Dialog 要写明对象与后果）/ §7.9（管理端）/ §11.2 / §12
2. 本单
3. 现状（两页都在旧体系上，业务逻辑大体可用）：
   - `src/views/admin/RuleListView.vue`（433 行）、`RuleEditView.vue`（1036 行）
   - `src/styles/admin.css`（945 行，全局引入，**本轮不删**，渠道两页还在用）
   - `src/components/AppNotice.vue`（全局样式 + 裸 `<svg>`，只被两个编辑页引用，**本轮停用**，T6 随 `app.css` 一起删）
   - 可复用：`components/base/*`（`AppButton` / `AppField` / `AppInput` / `AppSelect` / `AppTextarea` / `AppBadge` / `AppIcon` / `AppSkeleton` / `AppState` / `AppPagination` / `AppDialog` / `AppToast`）、`composables/useToast.ts`
   - `src/config/category.ts`（8 品类中文）、`src/config/asset.ts`（`PURCHASE_CHANNEL_LABELS`、`COMPONENT_TYPE_LABELS`）
   - `src/api/admin.ts`（**不许改**）、`src/api/types.ts`（**不许改**）
4. 后端真实约束（前端校验必须与之一致，不许自己发明）：
   - `ruleCode`：`^[A-Z][A-Z0-9_]{1,31}$`，创建后**不可修改**（编辑态只读）
   - `brandName` ≤64；`categoryCode` ≤32；`authorityLevel` 1–4；`effectiveStartDate` 必填；`effectiveEndDate` 可为空（长期有效）
   - `policySnapshot` ≤20000；`sourceUrl` 前端按 ≤512 限制
   - 部件月数 `0–600`（**不是**档案部件的 0–120）：留空 = 该规则不配置此部件，填 `0` = 明确不保
   - 排除编码 `^[A-Z0-9_]{1,32}$`，同一规则内不得重复；`exclusionLabel` ≤128
   - 发布三项校验（`AdminWarrantyRuleServiceImpl.executePublishChecks`）：① `sourceUrl` 非空且以 `http://` / `https://` 开头；② 同 `ruleCode` 上一版本必须已收口（`effectiveEndDate` 非空）且本版起始日严格晚于上一版；③ 同品牌 + 品类 + 权威等级的其他**已发布**规则生效区间不得重叠
   - 删除接口只允许删「未发布的纯草稿」；已发布/已撤回版本只能派生新版本

**第一轮只出计划，不写代码。** 不超过 15 行：改哪些文件、分几步、怎么验、预判哪里会卡。

---

## 二、旧实现的七处硬伤（V1–V7，重写时必须消失）

| # | 位置 | 问题 | 改法 |
|---|---|---|---|
| V1 | `RuleListView.vue` 第 299 / 311 / 333–334 行 | 列表取了三组**后端根本没有的字段**：`authorityLevelDesc`、`componentCount`、`exclusionCount`（后端 `vo/AdminRuleVO.java` 只有 15 个字段，无这三项，也无 `supersededByVersion`）。运行时「权威等级」列空白，「N 项部件 / N 条免责」渲染成 `undefined` | 权威等级用本地映射 `AUTHORITY_LEVELS`；**删掉「部件/排除条数」列**（没有数据支撑，不许为此新增接口）；`supersededByVersion` 不再展示 |
| V2 | `RuleListView.vue` 116 / 130 / 144 / 158 行；`RuleEditView.vue` 440 行 | 5 处原生 `confirm()`，`DESIGN.md` §6.7「不使用 alert()、confirm()」明确禁止，且文案没有「对象 + 后果」结构 | 全部改 `AppDialog`：可见标题、写明规则编码与后果、危险动作 `variant="danger"`、取消不请求 |
| V3 | `RuleListView.vue` 操作列 | 一行堆了 5 个按钮（查看/编辑/发布/撤回/派生/删除），违反 §6.4「操作列最多直接展示两个主操作，其余进入详情页」 | 列表只留两个：草稿 `编辑` + `发布`；已发布 `查看` + `撤回`；已撤回 `查看` + `派生新版本`。删除草稿与派生新版本在编辑页对应区块内完成 |
| V4 | `RuleListView.vue` 405–431 行 | 自绘「上一页 / 下一页」+ 文本页码，`pageSize` 10 | `AppPagination`，`pageSize = 20`，`total <= 20` 不渲染 |
| V5 | `RuleEditView.vue` 733 / 971 行 | 发布三项校验只在两个分区的说明文字里各提一句（一处说区间，一处说链接），没有清单；§7.9 要求「发布前清晰展示三项校验要求」 | 新增固定「发布校验」区块，三条逐项列出，第 1 条本地实时判定，第 2/3 条标注「发布时由服务端校验」 |
| V6 | 两页共 37 处内联 `style="..."`、9 处裸 `<svg>`；`AppNotice.vue` 自带全局样式与裸 `<svg>` | 违反「禁止内联样式」「图标一律 `AppIcon`」；`admin.css` 一套按钮/表格/徽标/输入框与消费者端两套视觉 | 全部换 `App*` 组件与令牌；成功提示改 `useToast().success()`，服务端错误改页面内 `role="alert"` 汇总条；**不再 import `AppNotice`** |
| V7 | `RuleEditView.vue` 450–464 行 | 服务端报错后按 `err.message.includes('区间')` / `('来源')` 猜该滚到哪个分区——文案一改就失效，且会把「与已发布规则重叠」误滚到「部件保修」 | 不再猜分区：错误统一 `role="alert"` 汇总条 + 聚焦；字段级问题由前端校验直接定位到字段 |

做完先跑一次构建，把 V1–V7 逐条写进汇报，再开始 §三。

---

## 三、范围

### 做

| # | 文件 | 动作 |
|---|---|---|
| 1 | `src/config/rule.ts` | 新建：权威等级（1–4 标签 + 一句说明）、规则状态标签、履约方式标签、发布校验三条文案、编码正则、月数范围 |
| 2 | `src/components/admin/RuleStatusBadge.vue` | 新建：`草稿 / 已发布 / 已撤回` 三态中性徽标（仅靠文字与圆点区分，不借结论色/生命周期色） |
| 3 | `src/components/admin/PublishChecklist.vue` | 新建：发布三项校验清单（入参 `sourceUrl`，第 1 项实时判定，2/3 项标注服务端校验） |
| 4 | `src/views/admin/RuleListView.vue` | 重写模板与样式；筛选、三态、分页、行操作按 §五 |
| 5 | `src/views/admin/RuleEditView.vue` | 重写模板与样式；五个固定分区 + 发布校验区块 + 危险区，逻辑与校验保留 |

### 不做（越界即返工）

- 不改 `/admin/channels` 两页（T5-02）、`/assets/**`、`/verify/**`、Landing、Auth、`AppLayout`、`NotFoundView`
- 不改 `src/api/**`（含 `types.ts`）、`src/stores/**`、`src/router/index.ts`
- 不改 `tokens.css`；**不新增设计令牌**
- 不删、不改 `styles/admin.css`（渠道页还在用）与 `styles/app.css`
- 不删 `components/AppNotice.vue`（停用即可，T6 统一清）
- 不新增依赖、图片、Web Font、图标（`icons.ts` **零改动**）
- 不改后端、不执行 DDL/DML、不新增接口
- 不做批量发布、导入导出、规则对比、审批流

---

## 四、共用规则（先定死）

- 页面一律 `<AppLayout>` 包裹；内容区由 `AppLayout` 给 `--content-max` 与 32px 内边距，页面**不要再套限宽容器**
- 页头：`h1` `--text-h1`（字重 600，与 T4-01 一致，不许 700）+ 副标题 `--text-ui --ink-3`，右侧主操作；页头与内容间距 24px
- 表格：行高 **56px**、表头 **44px**、表头 `--text-caption --ink-3`、行间 `1px solid var(--line)`、单元格左右内边距 12px、数字/日期 `.tnum`、**无斑马纹、无卡片包裹、无圆角**
- 状态徽标：`草稿 / 已发布 / 已撤回` 一律中性（`--surface-subtle` 底 + `--ink-2` 字），**禁止**用 `--verdict-*`、`--status-*`、`--feedback-*`
- 表单：`AppField` + `AppInput/AppSelect/AppTextarea`，错误走 `AppField :error`，错误文案与字段 `aria-describedby` 关联
- 按钮：`AppButton`；危险动作 `variant="danger"`；表格内 `size="sm"`
- 图标一律 `AppIcon`；禁止 emoji、禁止裸 `<svg>`、禁止静态 `style="..."`
- 移动端（< 960px）：宽表格**横向滚动**并保留首列识别信息（§4.3），不折成卡片、不隐藏字段
- 枚举一律中文：`PHONE` → 智能手机、`REPAIR` → 免费维修、`2` → 品牌官方政策

---

## 五、规则列表 `/admin/rules`

### 5.1 页头

- `h1`：`保修规则`
- 副标题：`按品牌与品类维护版本化条款，发布后只能派生新版本。`
- 主按钮：`新建规则` → `/admin/rules/new`（带 `plus` 图标）

### 5.2 筛选

- 关键字（`search` 图标，占位 `搜索规则编码或品牌`）、品类（9 项）、权威等级（5 项：全部 + 4 级）、状态（4 项：全部 / 草稿 / 已发布 / 已撤回）
- 回车或失焦即查；下拉变更即查；页码回 1
- 有条件时工具条下方一行：`已筛选：` + 条件 chip + `清空`；无条件整行不渲染
- 工具条不写「共 N 条」——分页组件已经显示

### 5.3 表格

列顺序固定（删掉 V1 的伪字段列）：

| 列 | 内容 |
|---|---|
| 规则 | `ruleCode`（`--font-mono`）+ `# v{versionNo}` 小字；同一 `ruleCode` 多版本时按版本号降序 |
| 品牌 / 品类 | 第一行品牌，第二行品类中文名，`--text-sm --ink-3` |
| 权威等级 | `1 国家法定三包` 这类「序号 + 名称」，不显示裸数字 |
| 生效区间 | `2024-01-01 ~ 2026-12-31`；结束为空显示 `长期有效`；`.tnum` |
| 状态 | `RuleStatusBadge`：`草稿` / `已发布` / `已撤回` |
| 更新时间 | `updatedAt` 原样输出（不再二次格式化），`--text-sm --ink-3 .tnum` |
| 操作 | 见下 |

行操作（最多两个）：

| 状态 | 主操作 | 次操作 |
|---|---|---|
| 草稿（未发布、无 `publishedAt`） | `编辑` → `/admin/rules/:id` | `发布`（`AppDialog` 确认） |
| 已发布（`isPublished`） | `查看` → `/admin/rules/:id`（只读） | `撤回`（`AppDialog` 确认） |
| 已撤回（`publishedAt` 非空且 `isPublished` 为 false） | `查看` | `派生新版本` → 新草稿详情页 |

- 行本身不可点，只保留操作列的两个入口
- `< 960px` 表格横向滚动，首列 `规则` 保持可见（`position: sticky; left: 0` + 白底）

### 5.4 四种状态

| 状态 | 呈现 |
|---|---|
| 加载 | `AppSkeleton variant="row" :count="6"`，容器 `aria-busy="true"` |
| 出错 | `AppState variant="error"`，标题 `规则列表加载失败`，描述给后端 message 或 `请稍后重试`，`#action` 放 `重新加载` |
| 空库 | `AppState variant="empty"`，标题 `还没有保修规则`，描述 `先建一条草稿，补齐部件与来源链接后再发布`，`#action` 放 `新建第一条规则` |
| 筛选无结果 | `AppState variant="empty"`，标题 `没有符合条件的规则`，描述 `换个关键字，或清空筛选条件`，`#action` 放 `清空筛选` |

- **请求失败不得落到空态**（`DESIGN.md` §6.6）

### 5.5 分页

`AppPagination :page :page-size="20" :total` + `@update:page`；`total <= 20` 不渲染。

---

## 六、规则编辑页 `/admin/rules/new`、`/admin/rules/:id`

### 6.1 页头

- 新建：`h1` `新建规则`；编辑：`h1` `编辑规则`；只读：`h1` `规则详情`
- 标题右侧 `RuleStatusBadge`
- 副标题：`ruleCode # v{versionNo} · {品牌} {品类}`（新建时写 `填写规则标识与适用范围，保存为草稿`）
- 右侧动作：草稿态 `保存草稿`（`variant="secondary"`）+ `发布规则`（`variant="primary"`）；只读态隐藏保存/发布，显示 `派生新版本`

### 6.2 五个固定分区（顺序不变）

| 分区 | 字段 |
|---|---|
| 01 规则标识 | `规则编码`（编辑/只读时禁用，help `大写字母开头，可含数字与下划线，最长 32 位`）、`品牌`（必填 ≤64）、`品类`（必选 8 项）、`权威等级`（必选 4 项，选项带说明）、`履约方式`（3 项） |
| 02 适用范围 | `适用型号`（逗号或回车分隔的标签输入，产出 `string[]`，空数组=不限）、`适用渠道`（5 个多选，空=不限）、`生效起始日`（必填）、`生效结束日`（空=长期有效，用 `长期有效` 开关表达）、`起算日优先级`（购买日/签收日/开票日 三选排序，至少一项） |
| 03 部件保修 | 7 个部件类型各一行：`月数`（0–600 整数，留空=不配置，0=不保），行内显示中文部件名，不显示枚举值 |
| 04 排除条件 | 动态行：`编码`（`^[A-Z0-9_]{1,32}$`）+ `文案`（≤128）+ 删除；`添加排除条件`；空态 `没有排除条件，核验时不会触发免责判断` |
| 05 政策依据 | `政策来源链接`（≤512，help `发布必填，需以 http:// 或 https:// 开头`）、`政策原文快照`（`AppTextarea` rows 8，≤20000，`--font-mono`） |

- 分区标题 `h2` `--text-title` + 一句目的说明 `--text-sm --ink-3`，标题下 1px `--line`
- 桌面双列（`1fr 1fr`，间距 24px）只放短字段；长文本整行；< 960px 单列

### 6.3 发布校验区块（新增，位于分区之后、危险区之前）

标题 `发布校验` + 一句 `发布时会执行以下三项检查，任一项不通过则无法发布。`

`PublishChecklist` 三行（`AppIcon check/close` + 文案 + 状态）：

1. `政策来源链接已填写，且以 http:// 或 https:// 开头` —— **本地实时判定**：满足显示 `通过`，不满足显示 `未通过`（`--ink-3`，不铺红底）
2. `同一规则编码的上一版本已收口，本版起始日晚于上一版` —— 右侧标注 `发布时由服务端校验`
3. `同品牌、同品类、同权威等级的其他已发布规则，生效区间不重叠` —— 右侧标注 `发布时由服务端校验`

- 三项都是**中性呈现**：通过用 `--ink-1` + `check` 图标，未通过/待校验用 `--ink-3`；不许用 `--feedback-danger` 或结论色
- 发布失败时，后端 message 原样显示在页面顶部 `role="alert"` 汇总条，不猜分区、不自动滚到某个字段

### 6.4 危险区（仅草稿态）

- 标题 `删除草稿`，说明 `删除后规则、部件与排除条件一并移除，不可恢复。`
- `AppButton variant="danger"` + `AppDialog`（标题 `确认删除该规则草稿？`，描述同上，按钮 `删除草稿`）
- 成功 → `router.replace('/admin/rules')` + `toast.success('草稿已删除')`

### 6.5 只读态

- 已发布 / 已撤回版本：所有字段 `disabled`，不显示保存/发布/删除
- 顶部一句说明：`已发布版本不可修改，需要调整请派生新版本。`（中性块，不用警告色）
- 分区 06 位置提供 `派生新版本`（`AppDialog` 确认：`将基于 v{n} 派生新版本草稿，上一版本生效区间会自动收口。`）
- 派生成功 → 跳到新草稿的 `/admin/rules/:newId` + `toast.success('已派生新版本草稿')`

---

## 七、行为契约（不许改语义）

| 动作 | 行为 |
|---|---|
| 保存草稿 | 新建走 `createAdminRuleDraft`，编辑走 `updateAdminRuleDraft(id, payload)`，`rowVersion` 隐藏但原样提交；成功 → `router.replace('/admin/rules/:id')` + `toast.success('草稿已保存')` |
| 发布 | 先保存当前表单（新建或已改动），再 `publishAdminRule(id, rowVersion)`；成功 → `/admin/rules` + `toast.success('规则已发布')`；发布前必须走 `AppDialog` |
| 撤回 | `withdrawAdminRule(id, rowVersion)`；确认文案 `撤回后该版本不再参与核验，已产生的核验记录不受影响。`；成功刷新列表 + toast |
| 派生 | `deriveAdminRule(id, rowVersion)`；成功跳新草稿页 + toast |
| 删除草稿 | `deleteAdminRuleDraft(id)`；成功后回列表 + toast |
| 409 冲突 | 页面顶部固定提示 `内容已被其他管理员修改，请刷新后重试。` + `刷新` 按钮（重新拉详情并丢弃本地改动前，用 `AppDialog` 二次确认） |
| 前端校验 | `ruleCode` 正则；`brandName` 必填 ≤64；`effectiveStartDate` 必填；结束日不得早于起始日；部件月数为 0–600 整数；排除编码正则且不重复；`sourceUrl` ≤512。失败时字段下方报错 + 焦点移到第一个错误字段 |

---

## 八、文案与「去 AI 味」

- 沿用禁用词全表（`100+ 品牌`、`官方政策实时匹配`、`最优性价比`、`科学测算`、`智能匹配`、`一键解决`、`实时同步`、`全面保障`、`权威认证`、`赋能`、`一站式`、`打造`、`全方位`、`开启旅程`、`立即体验`、`智能管家`、`AI`、`到期提醒`），两页 grep 必须为 0
- 旧文案 `规则发布成功！已归档为生效版本。`、`RULES §5.5 发布校验区：…`、`这里的编码就是核验时事实确认单的键，改了等于换了判定口径` 一律改写：不写内部文档编号，不写感叹号，不用「等于换了判定口径」这种口语
- 状态、等级、履约方式、品类一律中文标签，不直接渲染枚举值
- 空值：表格内 `—`，摘要区整行不渲染

---

## 九、可访问性

- 每页一个 `<h1>`；分区标题 `h2`
- 筛选下拉必须有可见 `<label>`（可 `sr-only`），不许只有 placeholder
- 表格 `<th scope="col">`；操作按钮可辨识（`发布 规则编码#v2`，用 `aria-label` 补全）
- `AppDialog` 的焦点约束、Esc、焦点归还未交由页面自己实现
- 部件月数输入 `inputmode="numeric"`；错误用文字 + `aria-invalid`，不只靠颜色
- 骨架容器 `aria-busy="true"`

---

## 十、验收

### 10.1 构建与静态检查

0. 开工第一条命令：`src` 全量 SHA256 落 `docs/task/T5-01-baseline.sha256`；收工落 `T5-01-final.sha256`，逐条对应本单条目。**未列入清单的文件哈希必须完全一致**（格式沿用 `T4-02-final.sha256`：`<hash>  src/...`）
1. `npm run build`（含 `vue-tsc`）通过
2. `npm run lint` 通过
3. `confirm(` 与 `alert(` 在两页为 0
4. `class="admin-` 在两页为 0；`AppNotice` 引用为 0
5. 静态 `style="` 为 0；裸 `<svg` 为 0；`#[0-9a-fA-F]{3,8}` 与 `rgba?\(` 为 0
6. `console.` 为 0；`P4` 为 0
7. 两页出现 `AppPagination`；`pageSize` 为 20
8. 禁用词扫描为 0
9. `icons.ts`、`package.json`、`api/**`、`styles/admin.css` **哈希与基线一致**
10. 表格数值（56 / 44）与 T4-01、T4-02 截图口径一致

### 10.2 路由与交互（15 条）

| # | 操作 | 预期 |
|---|---|---|
| 1 | 未登录访问 `/admin/rules` | 跳 `/login?redirect=/admin/rules` |
| 2 | 消费者账号访问 `/admin/rules` | 回 `/assets`（现状保留） |
| 3 | 有数据进列表 | 先 6 行骨架，再出表格；「权威等级」列有中文名，不出现 `undefined` |
| 4 | 库里没有规则 | 空态「还没有保修规则」→ `新建第一条规则` 进 `/admin/rules/new` |
| 5 | 关键字/品类/等级/状态筛选 | 出现 `已筛选：` chip，页码回 1，`清空` 后复原 |
| 6 | 筛选无结果 | 空态「没有符合条件的规则」，与 4 的文案不同 |
| 7 | 断开后端 | `AppState` 错误 + `重新加载`，**不出现空态** |
| 8 | 草稿行操作 | 只有 `编辑`、`发布` 两个入口 |
| 9 | 已发布行操作 | 只有 `查看`、`撤回`；`查看` 进只读详情 |
| 10 | 点 `发布` | `AppDialog` 标题写明 `规则编码#v{n}`，取消不请求；确认后成功 toast + 回列表 |
| 11 | 只读详情 | 全字段禁用，顶部有「已发布版本不可修改」说明，`派生新版本` 可用 |
| 12 | 新建草稿保存 | 回详情页 + toast；刷新后数据仍在 |
| 13 | 部件月数填 601 | 阻止保存，字段下方报 `保修月数需在 0 至 600 之间`，焦点落到该字段 |
| 14 | 来源链接填 `ftp://x` | 发布校验第 1 项显示未通过；点发布后由服务端返回的 message 显示在顶部汇总条 |
| 15 | 模拟 409 | 顶部出现 `内容已被其他管理员修改，请刷新后重试。` + `刷新` |

### 10.3 视觉

1. 1440 / 1024 / 375：规则列表各 1 张（1024 与 375 用来证明横向滚动 + 首列粘住）
2. 1440 / 375：新建页、只读详情页各 1 张
3. 状态图：骨架、空库、筛选无结果、加载失败、发布确认弹窗、删除确认弹窗，各 1 张
4. 表格行高 56 / 表头 44，截图里能数出来
5. Console 无报错、无 Vue warning

### 10.4 交付附件

- V1–V7 与 §三 清单逐条说明
- 15 条交互用例结果表
- 截图路径清单
- 与 `DESIGN.md` 的偏差、遗留问题
- 无法截图时如实说明，**不得虚构路径或复用旧图**

---

## 十一、绝对禁止

- 改 `DESIGN.md` / `RULES.md` / `AGENTS.md` / 本单
- 改 `api/**`、`stores/**`、`router/index.ts`、`tokens.css`、`AppLayout.vue`、`/admin/channels`、`/assets/**`、`/verify/**`
- 删或改 `styles/admin.css`、`styles/app.css`；删 `AppNotice.vue`
- 新增依赖、图片、Web Font、图标；用 UI 库或图标库
- 用 `confirm()` / `alert()`；用阻断式成功弹窗
- 用结论色（`--verdict-*`）或生命周期色（`--status-*`）表达规则状态
- 为了「让列表更饱满」保留没有数据支撑的列，或为此新增接口/后端改动
- 把宽表格在移动端折成卡片、或用 `display:none` 隐藏业务字段
- 用 `err.message.includes(...)` 猜字段位置

---

## 十二、交付汇报格式

```
T5-01 交付

V1–V7：<逐条 完成/未完成 + 一句说明>
新增文件：<config/rule.ts + components/admin/* 清单>
停用：<AppNotice 是否已不再引用>

列表：<V1 伪字段 / 两个操作 / 四态 / 分页 四项自检>
编辑：<五个分区 / 发布校验三项 / 只读与派生 / 危险区 四项自检>
行为：<保存 / 发布 / 撤回 / 派生 / 删除 / 409 六项自检>

构建：npm run build <通过/失败>；npm run lint <通过/失败>
静态检查：<§10.1 第 3–10 条结果>
交互用例：<15 条结果表>
截图：<§10.3 全部路径>

与 DESIGN.md 的偏差：<逐条，没有写「无」>
遗留问题：<逐条>
```

汇报末尾附一句：本轮是否新增了任何依赖 / 图片 / 字体 / 图标。没有就写「均未新增」。
