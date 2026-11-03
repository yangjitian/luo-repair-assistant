# T4-02 · 保修核验与核验记录（三页 + 七个组件）前端开发 Prompt

你是本项目的 Coding Agent。本轮任务：**把保修核验三步流程、核验记录列表、核验记录详情从旧 `verify.css` 体系迁到新设计系统**，并按 `DESIGN.md` §6.9 / §6.10 / §7.8 重写结论页。

本单是 T4-01 的下一张卡。T4 拆成两张：T4-01 已交付档案三页（`/assets`、`/assets/:id`、`/assets/:id/edit`），本单做核验三页（`/verify/:assetId?`、`/verify/records`、`/verify/records/:id`），管理端留给 T5。

依据：`DESIGN.md` §0 / §2.3 / §3.3 / §3.4 / §3.6 / §4.3 / §5.1 / §6.3 / §6.4 / §6.5 / §6.6 / §6.9 / §6.10 / §7.8 / §8 / §11 / §12。**与 `DESIGN.md` 冲突以它为准；与 `backend/RULES.md` 冲突以 `RULES.md` 为准。**

---

## 一、开工前必须读完

1. `DESIGN.md` §3.3（L1–L6 结论色）/ §3.4（生命周期、来源、红线）/ §3.6（阴影与卡片）/ §5.1（`AppIcon`，明确「现有 `⚠️` 全部移除」）/ §6.6（错误不得伪装成空态）/ §6.9（`WarrantyTimeline`）/ §6.10（`RepairDecisionPanel`）/ §7.8（核验页顺序）/ §11.2（验收不得点击「计算换新建议」）/ §12
2. 本单
3. 现状（三页 + 四组件，全部在旧体系上，业务逻辑大体可用但接口错误被吞）：
   - `src/views/verify/VerifyWorkflowView.vue`（543 行）、`VerifyRecordListView.vue`（245 行）、`VerifyRecordDetailView.vue`（169 行）
   - `src/components/VerifyResultCard.vue`（339 行）、`RedlinePanel.vue`（317 行）、`EvidencePanel.vue`（189 行）、`VerifyVerdictBadge.vue`（47 行）
   - `src/styles/verify.css`（987 行，全局引入，**只含 `verify-*` 与 `redline-*` 两组选择器**，本轮随组件一起删）
   - 可复用：`src/components/base/*`（`AppButton` / `AppField` / `AppInput` / `AppSelect` / `AppTextarea` / `AppBadge` / `AppIcon` / `AppSkeleton` / `AppState` / `AppPagination` / `AppToast`）
   - `src/composables/useToast.ts`：`show(message, tone)`；`success` 4 秒自动消失，`error` 常驻
   - `src/config/asset.ts`：已有 `COMPONENT_TYPE_LABELS` / `COMPONENT_TYPE_OPTIONS` / `SERVICE_STATUS_LABELS`，**本轮直接复用，不许另抄一份**
4. 后端真实契约（**不许改，也不许自己发明字段**）：
   - `GET /api/v1/verify/exclusions?assetId&faultComponent` → `ExclusionOptionVO[]`（`code` / `label` / `description` 恒 null）
   - `POST /api/v1/verify/evaluate` → `VerifyResultVO`；`faultComponentName` ≤64、`faultDesc` ≤2000、`reportDate` 必填；带 `servicePriceId` 时才会算红线，**每次调用都会新增一条核验记录**
   - `GET /api/v1/verify/records?assetId&page&size` → `PageVO<VerifyRecordVO>`，`size` 上限 50
   - `GET /api/v1/verify/records/{id}` → `VerifyRecordDetailVO`；记录不存在/不属于当前账号都返回业务码 **404**（`ApiError.code === 404`），**不许用 `message.includes('404')` 判断**
   - `GET /api/v1/official-channels/lookup?brandName&categoryCode&componentType?` → `{ channel, prices }`，`channel` 可为 `null`
   - `VerifyResultVO` **没有** `factAnswers`；`VerifyRecordDetailVO` 有；`evidencePackage.exclusions` 自带 `{code,label,answer,triggered}`，回执一律从这里取，不要另找标签
   - `GET /api/v1/assets` 的 `size` 上限也是 50

**第一轮只出计划，不写代码。** 不超过 15 行：改哪些文件、分几步、怎么验、预判哪里会卡。

---

## 二、旧实现的六处硬伤（V1–V6，重写时必须消失，验收逐条复现）

| # | 位置 | 问题 | 改法 |
|---|---|---|---|
| V1 | `VerifyResultCard.fetchChannel`（第 47–63 行）、`RedlinePanel.loadLookup`（第 264–281 行） | `catch {}` 把查询失败置成 `channel: null`，页面随后显示「暂无该品牌品类的官方渠道信息」——**把「查询失败」伪装成「没有数据」**，`DESIGN.md` §6.6 明文禁止 | 渠道与价目各自拆 `loading / error / empty / ready` 四态；失败显示 `查询失败，可重试` + 重试按钮；只有**请求成功且确实为 null** 才写「还没有登记官方渠道」 |
| V2 | `VerifyResultCard.vue` 第 279 行 `v-if="level !== 4"` | 第 4 级（已过保）**恰好隐藏了官方渠道**，而这正是最需要保外维修渠道与价目的场景 | 官方渠道块**任何等级都渲染**；只有红线块按 `level === 4 \|\| redline` 出现 |
| V3 | `VerifyWorkflowView.vue` 第 371–385 行 | 故障部件是 `<div @click>`，无 radio 语义、键盘不可用，直接违反 `DESIGN.md` §7.8「使用真正的 radio 语义，支持方向键与键盘选择，不用可点击 `div`」 | `<fieldset>` + `<legend>` + 真 `<input type="radio">`，方向键可切换；选项内不显示 `WHOLE` 这类枚举值 |
| V4 | `VerifyResultCard.vue` 第 229 行 `⚠️`、第 268 行裸 `<svg>`；`VerifyRecordDetailView.vue` 第 155 行 | emoji 当图标（§5.1「现有 `⚠️` 全部移除」）；裸 `<svg>` 违反「图标一律 `AppIcon`」；记录详情把 `TRUE` 标红、`FALSE` 标绿——**把「是/否」当好坏**，还占用 `--feedback-danger/success` | emoji → `AppIcon name="alert"`；裸 `<svg>` → `AppIcon`；事实答案一律中性文字 + 原始值小字，**不上色** |
| V5 | `VerifyWorkflowView.vue` 第 76–92 行 | 带 `:assetId` 进入时**不加载档案列表**；若该档案是 `SOLD`/`SCRAPPED`，不前进到步骤 2，于是步骤 1 渲染出「您名下暂无消费品档案」——数据明明存在却说没有 | 带 id 进入且被阻断时：步骤 1 顶部显示该档案 + 阻断原因，下方正常加载可选列表；**不许出现空库文案** |
| V6 | 三页 + 三组件共 5 份枚举映射、界面直出 `PHONE` / `NORMAL` / `WHOLE` / `TRUE` | 违反「状态、渠道、部件类型一律用中文标签」；`COMPONENT_NAME_MAP` 在三个文件里各写一遍（其中 `PANEL` 一处叫「屏幕总成」一处叫「屏幕面板」，与 `config/asset.ts` 不一致） | 统一到 `src/config/verify.ts` + `config/asset.ts`，**全项目只允许一份部件中文名**；界面不出现枚举值（证据包原始 JSON 除外） |

做完先跑一次构建，把 V1–V6 逐条写进汇报，再开始 §三。

---

## 三、范围

### 做

| # | 文件 | 动作 |
|---|---|---|
| 1 | `src/config/verify.ts` | 新建：结论文案与色调、故障部件选项（label 从 `config/asset.ts` 引）、事实答案中文、起算日来源中文、期限来源中文 |
| 2 | `src/components/verify/VerifyStepper.vue` | 新建：三步步骤条（可读、可返回、不只靠颜色） |
| 3 | `src/components/verify/AssetOptionList.vue` | 新建：步骤 1 的档案单选列表（真 radio，售出/报废不可选并说明） |
| 4 | `src/components/verify/FactChecklist.vue` | 新建：事实确认单（`fieldset` 分组，每题三选一，默认 UNKNOWN 显式选中） |
| 5 | `src/components/verify/WarrantyTimeline.vue` | 新建：`DESIGN.md` §6.9 的保修时间组件 |
| 6 | `src/components/verify/VerifyResultPanel.vue` | 新建：结论主体（徽标 → 结论 → 日期 → 来源 → 回执 → 渠道/红线 → 证据包） |
| 7 | `src/components/verify/RepairDecisionPanel.vue` | 新建：`DESIGN.md` §6.10 的官方渠道块 + 红线计算块（替代 `RedlinePanel.vue`） |
| 8 | `src/components/verify/EvidencePanel.vue` | 新建：证据包（原生 `details`，二级折叠放原始 JSON） |
| 9 | `src/views/verify/VerifyWorkflowView.vue` | 重写模板与样式，三步状态机与接口调用保留 |
| 10 | `src/views/verify/VerifyRecordListView.vue` | 重写模板与样式；改用 `AppPagination`、`AppState`、筛选 chip |
| 11 | `src/views/verify/VerifyRecordDetailView.vue` | 重写模板与样式；只读快照 + `ApiError.code === 404` 判定 |
| 12 | 删除 | `src/components/VerifyResultCard.vue`、`RedlinePanel.vue`、`EvidencePanel.vue`、`VerifyVerdictBadge.vue`（徽标改 `AppBadge kind="verdict"`） |
| 13 | `src/styles/verify.css` + `src/main.ts` | 删除该文件与 `import './styles/verify.css'`（删除前必须证明 §五 第 6 条 grep 为 0） |

### 不做（越界即返工）

- 不改 `/assets/**`、`/admin/**`、Landing、登录、注册、`AppLayout`、`NotFoundView`
- 不改 `src/api/**`、`src/stores/**`、`src/router/index.ts`（三条核验路由已存在，不需要动）
- 不改 `tokens.css`；**不新增任何设计令牌**
- 不删 `styles/app.css`、`styles/admin.css`（管理端还在用，T6 统一清）
- 不删 `components/ComponentDrawer.vue`、`components/WarrantyDrawer.vue`（T4-01 之后已无引用，属死代码，**列入 T6 清单，本条不动**）
- 不新增依赖、图片、Web Font、图标（本轮 `icons.ts` **必须零改动**；缺图标就在汇报里提，不许静默新增）
- 不改后端、不执行 DDL/DML、不新增接口

---

## 四、共用规则（先定死）

- 页面一律 `<AppLayout>` 包裹；`AppLayout` 已给 `--content-max` 与 32px 内边距，页面**不要再套限宽容器**，也不许出现 `style="max-width: 900px"` 这类旧写法
- 页头：`h1` `--text-h1` + 副标题 `--text-ui --ink-3`，右侧主操作；页头与内容间距 24px
- 表格（记录列表、回执明细）：行高 **56px**、表头 **44px**、表头 `--text-caption --ink-3`、行间 `1px solid var(--line)`、单元格左右内边距 12px、数字加 `.tnum`、**无斑马纹、无卡片包裹、无圆角**
- 徽标一律 `AppBadge`：结论 `kind="verdict" :tone="'l'+level"`（tone 小写，`l1`…`l6`）；生命周期 `kind="status"`；来源 `kind="source"`（`rule` / `user`）
- **三套语义色不得互借**：结论只用 `--verdict-*`，日期状态只用 `--status-*`，来源只用 `--source-*`；表单错误与 toast 只用 `--feedback-*`；红线只用 `--redline-*`
- 枚举一律走中文标签；空值：表格内 `—`，摘要区整行不渲染
- 显示型内容优先「标题 + 数据行」，**结论页不做成 6 张等宽卡片**
- 颜色只用令牌；尺寸（56 / 44 / 480 / 12px 内边距）可写裸数值
- 禁止内联 `style="..."`；**唯一例外**：红线对比条的动态宽度与阈值位置用 `:style` 绑定 CSS 变量（见 §10.4）

---

## 五、步骤 1 · 选择档案

### 5.1 页头

- `h1`：`保修核验`
- 副标题：`选择物品、确认故障与事实，按适用规则版本给出结论。`
- 右侧不放按钮（此步没有可做的操作）

### 5.2 步骤条（`VerifyStepper`）

- 三步固定文案：`选择档案` / `故障与事实确认` / `结论`，序号 `01` / `02` / `03`
- `<ol>` 语义；当前步 `aria-current="step"`，已完成步可点击返回，未到达步 `disabled`
- 不只靠颜色：当前步加 600 字重 + 2px 下边线；已完成步图标位换 `AppIcon name="check"`
- `< 640px` 收成一行：`第 2 步 / 共 3 步 · 故障与事实确认`，三个按钮堆叠改为横向滚动容器外的单行文本（不许出现横向滚动）

### 5.3 选档案（`AssetOptionList`）

- 进入方式两种：
  - 无 `assetId`：`pageAssets({ keyword, page, size: 20 })`，可搜索 + 分页
  - 带 `assetId`：`getAssetDetail(id)`；可核验则**直接进步骤 2**；不可核验则停在步骤 1，顶部显示该档案 + 阻断原因
- 搜索：`AppInput`（`search` 图标，占位 `搜索品牌、系列或型号`），回车或失焦即查，每次查询把页码重置为 1
- 每行（真 `<input type="radio">`，视觉隐藏但可聚焦，行内 `label` 包住整行）：
  - 第一行：`品牌 + 型号`（型号空则只显示品牌），右侧状态徽标（中性底，`FAULTY` 加 600 字重）
  - 第二行：`品类中文名 · 关键日期 · N 个部件`；关键日期按 `purchaseDate → receiveDate → invoiceDate` 取第一个非空，全空写 `未填`
- **不可核验**：`serviceStatus` 为 `SOLD` / `SCRAPPED` → 该行 `disabled`，行尾写 `已转手，不能核验` / `已报废，不能核验`
- 行间 1px `--line`，不套卡片、不加阴影；`< 640px` 两行折行
- 分页：`AppPagination :page :page-size="20" :total`，`total <= 20` 不渲染

### 5.4 四种状态

| 状态 | 呈现 |
|---|---|
| 加载 | `AppSkeleton variant="row" :count="5"`，容器 `aria-busy="true"` |
| 出错 | `AppState variant="error"`，标题 `档案加载失败`，描述给后端 message 或 `请稍后重试`，`#action` 放 `重新加载` |
| 空库 | `AppState variant="empty"`，标题 `还没有物品档案`，描述 `先登记一件物品，核验才有日期和部件可用`，`#action` 放 `添加物品` → `/assets/new` |
| 搜索无结果 | `AppState variant="empty"`，标题 `没有匹配的物品`，描述 `换个关键字，或清空搜索`，`#action` 放 `清空搜索` |

### 5.5 底部

- 右侧主按钮 `下一步`；未选中或选中项不可核验时 `disabled`
- 点击后：加载事实确认单 → 切到步骤 2 → 焦点移到步骤 2 的 `h2`（`tabindex="-1"`）

---

## 六、步骤 2 · 故障与事实确认

### 6.1 只读摘要条

- 一行：`品牌 型号` + 状态徽标 + 右端 `更换` 文字按钮（回步骤 1）
- 背景 `--surface-subtle`、1px `--line`、无圆角卡片感（用 `--radius-sm` 即可）

### 6.2 表单字段

| 字段 | 控件 | 约束 |
|---|---|---|
| 故障部件 | `fieldset` + `legend 故障部件` + 7 个 radio 卡片 | 必选，默认 `WHOLE`；`< 640px` 单列 |
| 故障名称 | `AppInput` maxlength 64 | 选填，占位 `例如：屏幕右侧出现竖向色带` |
| 申报日 | 原生 `date` | 必填，默认今天，`max` 为今天；清空或晚于今天时报 `申报日不能晚于今天` |
| 故障描述 | `AppTextarea` rows 4 maxlength 2000 | 选填 |

- 7 个部件选项文案（名称取 `COMPONENT_TYPE_LABELS`，说明写死）：
  整机 `整机层面的综合故障` / 主板 `主板与核心电路` / 屏幕面板 `显示与触控模组` / 电池 `内置电池与电芯` / 电源适配器 `原配充电头` / 充电盒 `无线耳机充电盒` / 耳机单元 `左耳或右耳`
- 部件卡片：上方名称、下方说明 `--text-caption --ink-3`；选中态用 `--brand` 1px 描边 + `--brand-ring` 外扩，**不填深色底**；`:focus-visible` 沿用 `base.css`
- 桌面 4 列（`repeat(auto-fill, minmax(200px, 1fr))`），768 三列，640 以下单列

### 6.3 事实确认单（`FactChecklist`）

- 分组标题 `事实确认单` + 右侧 `共 N 题`；标题下一句固定说明：`默认为「不确定」；不确定会进入人工核实（L5）。`
- 每题：`<fieldset>` + `<legend>` 题面 + 题码（`--font-mono --text-caption --ink-4`）
- 三个选项：`是` / `否` / `不确定`，中文为主，右侧用 `--text-caption --ink-4` 标注原始值 `TRUE` / `FALSE` / `UNKNOWN`（便于与证据包对照）
- **默认选中 `UNKNOWN`**，且必须可见（不许隐藏「不确定」、不许留空）
- 切换故障部件时重新拉题：保留已有答案，新题填 `UNKNOWN`
- 加载：`AppSkeleton :count="3"`，容器 `aria-busy="true"`
- 出错：`AppState variant="error"`，标题 `确认单加载失败`，描述给后端 message，`#action` 放 `重新获取`；**提交按钮同时禁用**
- 空题：`当前品牌与品类没有已发布的免责条件，可直接提交。若没有适用规则，结论会是「需人工核实」。`（中性块，不上色）

### 6.4 提交

- 主按钮 `提交核验`；提交中 `核验中…` + `disabled`
- 校验失败：字段下方 `AppField :error`，焦点移到该字段
- 服务端错误：表单顶部 `role="alert"` 汇总条（`--feedback-danger-bg` / `--feedback-danger`）显示后端 message 原文，`tabindex="-1"` 并聚焦
- 成功：切步骤 3，`window.scrollTo({ top: 0 })`，焦点移到结论标题
- 次按钮 `返回上一步`（`variant="secondary"`）

---

## 七、步骤 3 · 结论

顺序按 `DESIGN.md` §7.8 固定，不得调换：

**等级徽标与结论 → 日期结构 → 来源 → 排除项回执 → 官方渠道 → 红线 → 证据包**

- 区块标题 `h2 核验结论`，`tabindex="-1"`
- 结论头：`AppBadge kind="verdict"`（`L4 · 初步不符合`）+ 一句解释（见 §10.3 文案表）+ 右侧规则标识 `{{ ruleCode }} # v{{ ruleVersionNo }}`（`--font-mono --text-sm --ink-3`，无规则时整块不渲染）
- 后端 `nextAction.hint` 非空时，紧接结论头下方一行 `--text-ui --ink-2`
- 底部动作区（页脚，右对齐）：
  - `查看该物品的核验记录`（`variant="secondary"` → `/verify/records?assetId=:id`）
  - `再次核验`（`variant="primary"`），右侧常驻说明 `会新增一条核验记录`
  - 点击 `再次核验`：清空故障名称/描述、申报日回今天、答案回 UNKNOWN、故障部件回 `WHOLE`，**保留当前物品**，回到步骤 2 并重新拉题
- 结论页**不显示** `recordId`

---

## 八、核验记录列表 `/verify/records`

### 8.1 页头

- `h1`：`核验记录`
- 副标题：`每次核验都会留档，结论按当时的规则版本计算，只增不改。`
- 主按钮：`发起核验` → `/verify`

### 8.2 筛选

- `物品` 下拉（`AppSelect`）：`全部物品` + `pageAssets({ size: 50 })` 的前 50 条（`品牌 型号`）
- `assetId` 查询参数：进入即选中；若该档案不在前 50 条内，用 `getAssetDetail` 补一个选项，**不许因此显示成「全部物品」**
- 变更即查、页码回 1、并 `router.replace` 同步 `?assetId=`（刷新后筛选仍在；无筛选时移除该参数）
- 有筛选时下拉下方一行：`已筛选：` + 条件 chip（`品牌 型号`）+ `清空`
- 不在工具条里另写「共 N 条」——`AppPagination` 已经显示 `共 X 条 · 第 Y / Z 页`

### 8.3 表格

列顺序固定：

| 列 | 内容 |
|---|---|
| 结论 | `AppBadge kind="verdict"`，`L{n} · 文案` |
| 物品 | `assetBrandSnapshot` + `assetModelSnapshot`，都空写 `—`（快照为空时不回查档案） |
| 故障部件 | 中文部件名 + 小字 `faultComponentName`（无则不渲染） |
| 申报日 | `reportDate`，`.tnum` |
| 保修到期日 | `calcExpDate`，空写 `—`，`.tnum` |
| 核验时间 | `createdAt` 原样输出（后端字符串，不再格式化），`--text-sm --ink-3 .tnum` |
| 操作 | `查看` 链接（`RouterLink` 到 `/verify/records/:id`） |

- 行本身不可点击：整页只保留这一个跳转，避免表格里出现两套焦点
- `< 960px` 折成两行块：第一行 结论徽标 + 物品；第二行 `故障部件 · 申报日 · 到期日`；块间 1px 分隔，不套卡片
- 分页：`pageSize = 20`，`AppPagination`，`total <= 20` 不渲染

### 8.4 四种状态

| 状态 | 呈现 |
|---|---|
| 加载 | `AppSkeleton variant="row" :count="6"`，容器 `aria-busy="true"` |
| 出错 | `AppState variant="error"`，标题 `核验记录加载失败`，描述给后端 message 或 `请稍后重试`，`#action` 放 `重新加载` |
| 空库 | `AppState variant="empty"`，标题 `还没有核验记录`，描述 `核验结果会留档在这里，结论按当时的规则计算`，`#action` 放 `发起第一次核验` → `/verify` |
| 筛选无结果 | `AppState variant="empty"`，标题 `该物品还没有核验记录`，描述 `换一件物品，或查看全部记录`，`#action` 放 `查看全部记录` |

---

## 九、核验记录详情 `/verify/records/:id`

### 9.1 页头

- 返回链接 `← 返回核验记录`（`AppButton variant="link" to="/verify/records"`）
- `h1`：`核验记录 #{{ id }}`；右侧 `留档于 {{ createdAt }}`（`--text-sm --ink-3 .tnum`）

### 9.2 主体

1. `VerifyResultPanel :read-only="true"`（不传计算上下文，**不请求渠道接口**）
2. 区块 `h2 申报信息`：
   - `<dl>` 行：物品（`品牌 型号` 快照）/ 故障部件（中文名 + 名称）/ 申报日
   - 故障描述：有值时 `--surface-subtle` 块、`white-space: pre-wrap`；无值整块不渲染
3. 区块 `h2 事实确认原始答案`：原生 `<details>`，summary `展开原始作答（{{ n }} 项）`，默认收起；每行 `code`（`--font-mono`）+ `是/否/不确定` + `(原始值)` 小字，**不上色**；`n === 0` 时整块不渲染
4. 页脚动作：`对该物品重新核验`（`variant="secondary"` → `/verify/:assetId`）

### 9.3 三态

| 状态 | 呈现 |
|---|---|
| 加载 | `AppSkeleton variant="block" :count="3"` |
| 不存在 / 无权 | `AppState variant="empty"`，标题 `该核验记录不存在或无权查看`，描述 `记录可能已被删除，或属于其他账号`，`#action` 放 `返回核验记录`。判定用 `err instanceof ApiError && err.code === 404` |
| 其他错误 | `AppState variant="error"`，标题 `记录加载失败`，描述给后端 message，`#action` 放 `重新加载` |

---

## 十、组件契约

### 10.1 `config/verify.ts`

必须导出，全部带类型，页面与组件**只从这里取**：

```ts
VERDICT_TEXT: Record<VerdictLevel, string>        // 1..6 → 需人工核实 / 初步不符合 / 信息不足 / 初步不符合 / 需人工核实 / 初步符合
VERDICT_TONE: Record<VerdictLevel, string>        // 'l1' … 'l6'
FAULT_COMPONENT_OPTIONS: Array<{ value: ComponentType; label: string; desc: string }>  // label 引 COMPONENT_TYPE_LABELS
FACT_ANSWER_LABELS: Record<FactAnswer, string>    // TRUE 是 / FALSE 否 / UNKNOWN 不确定
START_DATE_SOURCE_LABELS                          // INVOICE 开票日 / RECEIVE 签收日 / PURCHASE 购买日
WARRANTY_SOURCE_LABELS                            // RULE 规则默认 / USER 用户手填
```

- `records` 页与详情页的部件中文名一律用 `COMPONENT_TYPE_LABELS[code] ?? code`，**不许再写 `COMPONENT_NAME_MAP`**
- 日期差一律用 UTC 计算：`Date.parse(`${d}T00:00:00Z`)`，除 `86400000` 取整；不引日期库，不用本地时区 `new Date(d)`

### 10.2 `WarrantyTimeline`

- props：`startDate: string | null`、`startSource: string | null`、`expiryDate: string | null`、`reportDate: string`
- 结构：`<dl>` 四行（`dt` 标签 / `dd` 值），行间 1px `--line`
  - `保修起算日`：值 + `（开票日）` 这类来源小字；空写 `—`
  - `保修到期日`：空写 `—`
  - `故障申报日`：`reportDate`
  - `剩余时间`：`剩 128 天` / `超期 43 天` / `无法计算`，`.tnum`
- 生命周期徽标（`AppBadge kind="status"`，文案固定 `保修中` / `30 天内到期` / `已过期` / `日期不足`），天数写徽标右侧，**不写进徽标文案**
  - `expiryDate` 为空 → `unknown`
  - `reportDate > expiryDate` → `expired`
  - 差值 `0–30` 天 → `expiring`；`> 30` 天 → `active`
- `< 640px` 纵向排列，值右对齐

### 10.3 `VerifyResultPanel`

- props：`result: VerifyResultVO | VerifyRecordDetailVO`、`assetId?`、`categoryCode?`、`faultComponent?`、`faultComponentName?`、`faultDesc?`、`reportDate?`、`answers?: Record<string, FactAnswer>`、`readOnly?: boolean`
- emits：`evaluated(VerifyResultVO)`
- 内部区块顺序固定：结论头 → `WarrantyTimeline` → 来源行 → 回执 → 冲突说明 → `RepairDecisionPanel` → `EvidencePanel`
- 结论解释文案（固定，不写别的）：

| 等级 | 解释 |
|---|---|
| L1 | `没有检索到适用的保修规则，建议联系品牌官方客服确认。` |
| L2 | `命中了规则的免责条件，免费保修可能不适用。` |
| L3 | `缺少保修起算日，无法推算到期日。` |
| L4 · 月数为 0 | `该部件不在本规则的保障范围内。` |
| L4 · 已过期 | `已过保，超期 {n} 天。` |
| L4 · 其他 | `已过保或不在规则保障范围内。` |
| L5 | `存在未确认的免责条件或规则冲突，需要人工核实。` |
| L6 · 整机回退 | `该部件在保修期内，可申请免费保修；该部件未单独设定保修期，按整机期限判定。` |
| L6 | `该部件在保修期内，可申请免费保修。` |

- 来源行（`<dl>`）：`期限来源`（`AppBadge kind="source"`）、`保障月数`（`0 个月（不予保障）` / `N 个月`，空则不渲染）、`核验部件`（中文名）
- 回执：表格或 `<dl>` 均可，列 `条件` / `回答` / `结果`；结果文案 `已触发免责` / `不确定` / `未触发`；**触发项只加粗到 `--ink-1` 600，不铺红底**（结论色只给徽标，避免同屏两处红）
- 冲突说明：`--surface-subtle` 块 + `AppIcon name="alert"` + 一行 `存在同级规则重叠，无法自动判定。`，逐条列出 `ruleCode # v{versionNo}（start ~ end || 长期有效）`；无冲突不渲染

### 10.4 `RepairDecisionPanel`

- props：`level: VerdictLevel`、`brandName`、`categoryCode`、`componentType`、`assetId`、`reportDate`、`faultComponentName?`、`faultDesc?`、`answers?`、`redline?: RedlineVO | null`、`readOnly?: boolean`
- emits：`evaluated(VerifyResultVO)`
- **两块独立，各自四态，不许互相顶替**：

**块 1 官方售后渠道**（任何等级都渲染；`readOnly` 时整块不渲染）

- `lookupOfficialChannel(brandName, categoryCode, componentType)` 一次请求，`channel` 与 `prices` 分块判定
- 加载：`AppSkeleton :count="2"`
- 失败：`查询失败，可重试` + `重新查询` 按钮（`variant="secondary" size="sm"`）
- 成功但 `channel === null`：`该品牌与品类还没有登记官方渠道。`
- 有值：热线（`tel:` 链接，`.tnum`）、`保修查询` / `服务网点` / `在线报修`（`AppIcon name="external"`，`target="_blank"` + `rel="noopener noreferrer"`）、寄修指引（原生 `<details>`，summary `寄修指引`）
- 空字段不渲染（不写「暂无电话」）

**块 2 维修还是换新**（仅 `level === 4 || redline` 出现）

- 标题 `维修还是换新`，右侧一句 `按官方保外参考价与新品参考价对比`
- 价目加载失败：`价目查询失败，可重试` + `重新查询`
- 价目为空：`该品牌与品类还没有登记保外参考价目。`
- 有价目且非只读：`AppSelect`（选项 `服务项名 · ¥1,299.00`）+ 主按钮 `计算换新建议`（未选或计算中禁用）+ **按钮右侧常驻** `该操作会新增一条核验记录`
- 计算失败：`--feedback-danger` 文字 + 后端 message，保留已选价目
- 结果区（`redline` 有值即渲染，只读模式也渲染）：
  - 三行数据：`维修价` / `新品参考价`（无则 `—`）/ `维修价 ÷ 新品参考价`（`76.6%`，无则 `—`）
  - 算式一行：`¥2,298.00 ÷ ¥3,000.00 = 76.6%`；缺新品价时只显示 `维修 ¥729.00`，不编算
  - 对比条：`--redline-track` 轨道 + `--redline-fill` 填充 + `--redline-threshold` 虚线阈值 + `--redline-over-zone` 超阈值区；阈值位置与填充宽度用 `:style` 绑 CSS 变量（`--bar: 76.6%` / `--threshold: 65%`），**唯一允许的动态内联样式**；`evaluated === false` 或 `ratio === null` 时不画条
  - 结论三句固定文案：`在阈值以内，可优先维修` / `超过阈值，建议考虑换新` / `缺少新品参考价，无法判断`；**不得用红绿表示值不值**
- 只读模式：不发任何请求，只渲染 `redline` 结果；`redline` 为空则整块不渲染

### 10.5 `EvidencePanel`

- props：`evidence?: EvidencePackage | null`
- 原生 `<details>`，默认收起，summary `证据包` + 右侧 `展开`（`--text-sm --ink-3`）
- 五段，标题 `01 规则选取` / `02 起算日来源` / `03 期限测算` / `04 排除条件回执` / `05 延保快照`；每段 `<dl>` 行式，不套卡片
- 规则选取：政策适用日 + 来源、`初筛 N 条 / 匹配 M 条`、命中 `ruleCode # v{n}`（`--font-mono`）、权威等级、生效区间、`官网来源` 外链（有 `sourceUrl` 才渲染）
- 期限测算：来源、部件（中文）、月数、测算到期日；`fallbackToWhole` 为真时加一行 `按整机期限判定`
- 未定义编码：`excludedCodes` 非空时一行小字 `未在命中规则中定义、已忽略：WATER_DAMAGE, ...`
- 二级折叠：`<details>` summary `原始 JSON`，`<pre>` 用 `--font-mono --text-caption`、`max-height: 320px; overflow: auto`、`white-space: pre-wrap`

---

## 十一、文案与「去 AI 味」

- 沿用 T2/T3/T4-01 禁用词全表（`100+ 品牌`、`官方政策实时匹配`、`最优性价比`、`科学测算`、`智能匹配`、`一键解决`、`实时同步`、`全面保障`、`权威认证`、`赋能`、`一站式`、`打造`、`全方位`、`开启旅程`、`立即体验`、`智能管家`、`AI`、`到期提醒`），核验三页 + 七组件 grep 必须为 0
- 旧页面里的 `基于已发布的版本化官方规则与购买凭证，提供确定性的六级保修责任评估`、`正在执行确定性核验...`、`深度解析`、`智能诊断` 一律替换为具体动作描述
- 不写「官方合作」「代表官方结论」「法律依据」这类越界表述；结论始终是「初步符合 / 初步不符合 / 需人工核实 / 信息不足」
- 不编造成功率、节省金额、用户量
- 空值统一 `—`（详情、表格）或整块不渲染（摘要区）

---

## 十二、可访问性

- 每页一个 `<h1>`；核验页的步骤标题为 `h2`，焦点转移目标带 `tabindex="-1"`
- 步骤条 `<ol>` + `aria-current="step"`；不可达步骤 `disabled`
- 故障部件与事实确认单都用 `fieldset` / `legend` + 原生 radio；Tab 能进、方向键能切
- 通道：提交中按钮 `disabled` + `aria-busy`；错误汇总 `role="alert"`；成功 toast 用 `show(msg,'success')`
- 骨架容器 `aria-busy="true"`，`AppSkeleton` 自带隐藏文本「正在加载」
- 外链一律 `rel="noopener noreferrer"`；图标按钮必须有 `aria-label`
- 弹层（无）——本轮不新增 Dialog / Drawer，别为了「更顺手」加确认弹窗

---

## 十三、验收

### 13.1 构建与静态检查

0. 开工第一条命令：`src` 全量 SHA256 落 `docs/task/T4-02-baseline.sha256`；收工落 `T4-02-final.sha256`，逐条对应本单条目。**未列入清单的文件哈希必须完全一致**（格式沿用 `T4-final.sha256`：`<hash>  src/...`）
1. `npm run build`（含 `vue-tsc`）通过
2. `npm run lint` 通过
3. `class="app-` 在 `src/views/verify`、`src/components/verify` 为 0
4. 裸 `<svg` 为 0；`⚠️`/`⚠` 全仓为 0
5. `#[0-9a-fA-F]{3,8}` 与 `rgba?\(` 在核验三页 + 七组件为 0
6. `class="(verify|redline)-` 与 `\.(verify|redline)-` 在 `src/**/*.vue` 为 0（`var(--redline-*)` 令牌不算）——通过后才允许删 `styles/verify.css` 与 `main.ts` 的 import
7. `console.` 在核验三页 + 七组件为 0；`alert(` 全仓为 0；`P4` 全仓为 0
8. 禁用词扫描为 0
9. `package.json` 与 `icons.ts` **零改动**
10. 静态 `style="` 为 0（`:style` 仅红线两处 CSS 变量）

### 13.2 路由与交互（16 条）

| # | 操作 | 预期 |
|---|---|---|
| 1 | 未登录访问 `/verify` | 跳 `/login?redirect=/verify` |
| 2 | 无任何档案 | 空态「还没有物品档案」→ `添加物品` 进 `/assets/new` |
| 3 | 选中一件档案点 `下一步` | 进步骤 2，焦点落在步骤 2 标题，事实题已加载 |
| 4 | 键盘操作故障部件 | Tab 进入组，方向键切换，选中项有可见焦点 |
| 5 | 查看事实确认单 | 每题默认选中「不确定」，且原始值 `UNKNOWN` 可见 |
| 6 | 选中 `SOLD` 档案 | 该行不可选，行尾写「已转手，不能核验」，`下一步` 禁用 |
| 7 | 提交核验 | 进步骤 3，滚动到顶部，焦点在「核验结论」 |
| 8 | 点 `再次核验` | 回步骤 2，物品不变，故障/描述/答案重置，说明文字在按钮旁 |
| 9 | 直接访问 `/verify/:id`（可核验） | 自动进步骤 2，摘要条显示该物品 |
| 10 | 直接访问 `/verify/:id`（`SCRAPPED`） | **停在步骤 1**，显示阻断原因 + 可选列表，**不出现空库文案** |
| 11 | 记录列表按物品筛选 | 出现 `已筛选：` chip，页码回 1，URL 带 `?assetId=` |
| 12 | 刷新带 `?assetId` 的记录页 | 筛选仍生效；不在前 50 条时下拉仍显示该物品 |
| 13 | 记录为空 / 筛选无结果 | 两种空态文案不同，动作为 `发起第一次核验` / `查看全部记录` |
| 14 | 访问 `/verify/records/999999` | 「该核验记录不存在或无权查看」，不是网络错误 |
| 15 | 打开含红线的记录详情 | 只读结果完整；**没有**渠道块、没有计算按钮；页面不发 `lookup` 请求 |
| 16 | 断开后端或让 `lookup` 失败 | 渠道块显示「查询失败，可重试」，**不得**出现「还没有登记官方渠道」 |

> §11.2 红线：验收与截图**一律不许点击 `计算换新建议`**。第 15 条的红线结果来自 P8 演示数据已存在的核验记录（`docs/demo-data/coverage-matrix.md` 的 TC-04/05/06）。

### 13.3 视觉

1. 1440 / 375：步骤 1、步骤 2、结论页各 1 张
2. 1024：步骤 2 一张（验证 4 列部件卡片不挤）
3. 1440 / 768 / 375：记录列表各 1 张
4. 1440 / 375：记录详情各 1 张（375 那张选含红线的记录）
5. 状态图：选档案空库、档案阻断（SOLD）、确认单加载失败、记录列表骨架、记录列表空态，各 1 张
6. 四处表格行高 56 / 表头 44 逐值一致，截图里能数出来
7. Console 无报错、无 Vue warning

### 13.4 交付附件

- V1–V6 与 §三 清单逐条说明
- 16 条交互用例结果表
- 截图路径清单
- 与 `DESIGN.md` 的偏差、遗留问题
- 无法截图时如实说明，**不得虚构路径或复用旧图**

---

## 十四、绝对禁止

- 改 `DESIGN.md` / `RULES.md` / `AGENTS.md` / 本单
- 改 `api/**`、`stores/**`、`router/index.ts`、`tokens.css`、`AppLayout.vue`、`/assets/**`、`/admin/**`
- 删 `styles/app.css`、`styles/admin.css`
- 删 `ComponentDrawer.vue` / `WarrantyDrawer.vue`（T6 处理）
- 新增依赖、图片、Web Font、图标；用 UI 库或图标库
- 用结论色表达日期状态、表单错误或事实答案；用红绿表示维修是否划算
- 用 emoji 当图标、用文案里的 `⚠` 代替 `AppIcon`
- 把「查询失败」写成「暂无 / 还没有登记」
- 把结论页做成等宽卡片网格；给表格包卡片或加阴影
- 用 `alert()` / `confirm()`；用阻断式成功弹窗
- 验收或截图时点击 `计算换新建议`（会写库）
- 为了让页面「更饱满」编造统计、概率、节省金额

---

## 十五、交付汇报格式

```
T4-02 交付

V1–V6：<逐条 完成/未完成 + 一句说明>
新增文件：<config/verify.ts + components/verify/* 清单>
删除文件：<4 个旧组件 + styles/verify.css + main.ts 的 import>
图标增补：<应为「无」>

步骤 1：<radio 语义 / 阻断处理 / 四种状态 三项自检>
步骤 2：<部件 radio / 默认 UNKNOWN / 加载与提交错误 三项自检>
结论页：<顺序 / 时间线 / 渠道与红线 / 证据包 四项自检>
记录列表：<表格数值 / 筛选与 URL / 四种状态 三项自检>
记录详情：<404 判定 / 只读不请求 / 原始作答不上色 三项自检>

构建：npm run build <通过/失败>；npm run lint <通过/失败>
静态检查：<§13.1 第 3–10 条结果>
交互用例：<16 条结果表>
截图：<§13.3 全部路径>

与 DESIGN.md 的偏差：<逐条，没有写「无」>
遗留问题：<逐条>
```

汇报末尾附一句：本轮是否新增了任何依赖 / 图片 / 字体 / 图标。没有就写「均未新增」。
