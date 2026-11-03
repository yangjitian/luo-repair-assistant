# T4-01 · 消费者档案（我的物品 / 详情 / 表单）前端开发 Prompt

你是本项目的 Coding Agent。本轮任务：**把消费者档案三页从旧 `app.css` 体系迁到新设计系统**，并按 `DESIGN.md` §7.5–7.7 重做列表、详情、表单。

本单是 T3 的下一张卡。T4 原计划一张覆盖六页，实测过大，本单只做**档案三页**（`/assets`、`/assets/:id`、`/assets/new`、`/assets/:id/edit`）；核验与记录留给 T4-02，管理端留给 T5。

依据：`DESIGN.md` §0 / §2 / §3 / §6.3 / §6.5 / §7.2 / §7.5 / §7.6 / §7.7 / §8 / §11 / §12。**与 `DESIGN.md` 冲突以它为准；与 `backend/RULES.md` 冲突以 `RULES.md` 为准。**

---

## 一、开工前必须读完

1. `DESIGN.md` §0 / §2 / §3（尤其 §3.3 结论色、§3.4 来源色、§3.6 阴影与卡片）/ §6.3 / §6.5 / §7.2 / §7.5 / §7.6 / §7.7 / §8 / §11 / §12
2. 本单
3. 现状（三个页面都在旧体系上，业务逻辑大体可用）：
   - `src/views/asset/AssetListView.vue`（342 行）、`AssetDetailView.vue`（499 行）、`AssetFormView.vue`（442 行）
   - `src/styles/app.css`（1404 行，全局引入，**本轮不删**，T6 统一清）
   - `src/components/base/*`：`AppButton`、`AppField`、`AppInput`、`AppSelect`、`AppTextarea`、`AppIcon`、`AppSkeleton`、`AppState`、`AppPagination`、`AppDialog`、`AppDrawer`、`AppToast`
   - `src/composables/useToast.ts`：`show(message, tone)`；`success` 4 秒自动消失，`error` 常驻；`AppToast` 已挂在 `App.vue`
   - `src/api/asset.ts`（**不许改**）：`pageAssets` / `getAssetStats` / `getAssetDetail` / `createAsset` / `updateAsset` / `deleteAsset` / 部件与延保 CRUD
   - `src/api/types.ts`：`AssetVO` / `AssetDetailVO` / `ComponentVO` / `ExtendedWarrantyVO` / `ServiceStatus` / `PurchaseChannel` / `ComponentType`
4. 后端真实约束（前端校验必须与之一致，不许自己发明）：
   - `brandName` 必填 ≤64；`seriesName` ≤64；`modelExact` ≤128；`serialNoMask` ≤32
   - `paidAmount` / `currentRefPrice` ≥ 0（分位两位）
   - `componentName` ≤64；部件 `specNote` ≤128；延保 `provider` ≤64、`policyNo` ≤64、`remark` ≤255
   - 档案 `remark` 是 `TEXT`，无字段长度限制

**第一轮只出计划，不写代码。** 不超过 15 行：改哪些文件、分几步、怎么验、预判哪里会卡。

---

## 二、先做 T3 遗留（U1–U5）

| # | 位置 | 问题 | 改法 |
|---|---|---|---|
| U1 | `components/base/icons.ts` | T3 新增了 `minus` 图标，但没写进任务清单，收工时靠我比对哈希才发现 | 本轮如需 `edit` / `trash` 图标（详情页编辑与删除要用），**必须写进 §三 清单并在汇报里单列**，不许静默新增；其余图标不许动 |
| U2 | `views/RegisterView.vue` | 局部又定义了一遍 `.sr-only`，`base.css` 已有全局同名类 | 删掉局部副本，确认视觉无变化 |
| U3 | `views/RegisterView.vue` | 密码规则 `<ul>` 与密码输入没有 `aria-describedby` 关联，读屏用户听不到规则 | 给 `<ul>` 加 `id="password-rules"`，密码 `AppInput` 的 `:described-by` 改成 `[describedBy, 'password-rules'].filter(Boolean).join(' ')`（`aria-describedby` 支持空格分隔多 id） |
| U4 | `views/RegisterView.vue` | `.code-input-row > :deep(.app-input)` 依赖子组件内部类名，子组件改结构就断 | 改成直接给 `AppInput` 传 `class="code-input"`（Vue 会合并到根元素），样式写 `.code-input { flex: 1; min-width: 0 }` |
| U5 | `docs/screenshots/` | T3 的 S1/S2 改写了 Landing 三段版式，但没留改版后的截图，等于视觉无证据 | 补 `landing-1440-v2.png` 与 `landing-768-v2.png` 两张，只截首屏到「规则」段，用于对照「不再堆等宽卡片」 |

做完先跑一次构建，把 U1–U5 逐条写进汇报，再开始 §三。

---

## 三、范围

### 做

| # | 文件 | 动作 |
|---|---|---|
| 1 | `src/config/category.ts` | 新建：8 个品类的中文标签与下拉选项（`PHONE`→智能手机 … `OTHER`→其他数码），**列表/详情/表单共用一份** |
| 2 | `src/config/asset.ts` | 新建：`SERVICE_STATUS_LABELS`（5 项）、`PURCHASE_CHANNEL_LABELS`（5 项）、`COMPONENT_TYPE_LABELS`（7 项）与其下拉选项 |
| 3 | `src/views/asset/AssetListView.vue` | 重写模板与样式 |
| 4 | `src/views/asset/AssetDetailView.vue` | 重写模板与样式；保留部件抽屉、延保抽屉、删除确认三处交互 |
| 5 | `src/views/asset/AssetFormView.vue` | 重写模板与样式；新建/编辑同页两用，逻辑与校验保留 |
| 6 | `src/components/asset/` | 新建：至少拆出 `AssetStatBar.vue`、`PartDrawer.vue`、`WarrantyDrawer.vue`；其余按需，但**不许把三页逻辑塞回一个巨型组件** |
| 7 | `src/components/base/icons.ts` | 仅在需要时增补 `edit`、`trash`（24×24、stroke 1.8、圆角端点，与现有一致） |

### 不做（越界即返工）

- 不改 `/verify/**`、`/admin/**`、Landing、登录、注册、`AppLayout`（T4-02 与 T5 负责）
- 不改 `src/api/**`、`src/stores/**`、`src/router/index.ts`（路由已存在，不需要动）
- 不改 `tokens.css`；**不新增任何设计令牌**
- 不删 `styles/app.css`（还有别的页面在用，T6 统一清）
- 不新增依赖、图片、Web Font
- 不做批量操作、导入导出、到期提醒、图表
- 不改后端、不执行 DDL/DML

---

## 四、三页共用的版式规则（先定死，避免各页各写一套）

- 页面一律 `<AppLayout>` 包裹，内容区由 `AppLayout` 给 `--content-max` 与 32px 内边距，页面自己**不要再套一层限宽容器**
- 页头：`h1` `--text-h1` + 副标题 `--text-ui --ink-3`，右侧主操作按钮；页头与内容间距 24px
- 表格（列表、部件、延保三处共用同一组数值）：行高 **56px**、表头高 **44px**、表头文字 `--text-caption` `--ink-3`、行间 `1px solid var(--line)`、数字列加 `.tnum`、单元格左右内边距 12px、**无斑马纹、无卡片包裹、无圆角**
- 分组标题：`h2` `--text-title` + 右侧次要操作，下方 1px `--line`，间距 12px
- 状态徽标：**只用文字 + 中性底**（`--surface-subtle` + `--ink-2`，`FAULTY` 用 `--ink-1` 加 600 字重），**禁止**用 L1–L6 结论色、生命周期色或红黄绿来表达服务状态
- 来源标签只能用 `--source-rule-*` / `--source-user-*` 两套

---

## 五、我的物品 `/assets`（`DESIGN.md` §7.5）

### 5.1 页头

- `h1`：`我的物品`
- 副标题：`管理购买日期、部件保修与核验记录`
- 主按钮：`添加物品`（`AppButton to="/assets/new"`，带 `plus` 图标）

### 5.2 统计条

四项，**一条横排**，不是四张卡：`全部档案` / `正常服役` / `故障待修` / `咨询中`。

- 取自 `AssetStatsVO.total / normal / faulty / inquiring`，**不要**把 `sold`、`scrapped` 混进去
- 数字 `--text-h2` `.tnum`，标签 `--text-caption --ink-3`
- 组间 1px `--line` 竖线；无图标、无底色、无阴影
- 文案固定，**「咨询中」不许写成「维修咨询中」**

### 5.3 筛选

- 关键字（`search` 图标 + `AppInput`，占位 `搜索品牌、系列或型号`）、品类 `AppSelect`（9 项：全部 + 8 品类，中文）、服务状态 `AppSelect`（6 项：全部 + 5 状态）
- 回车或失焦即查；下拉变更即查；不再需要「筛选查询」按钮
- 有条件生效时，工具条下方显示一行：`已筛选：` + 条件 chip（品类名/状态名/关键字原文）+ `清空` 文字按钮；无条件是整行不渲染
- 每次筛选把页码重置为 1

### 5.4 列表

桌面（≥ 960px）高密度行，列顺序固定：

| 列 | 内容 |
|---|---|
| 物品 | 第一行 `品牌 + 型号`（型号空则只显示品牌）；第二行 `系列名`，无则显示 `—` |
| 品类 | 中文品类名（**不许显示 `PHONE` 这类编码**） |
| 关键日期 | `purchaseDate` → `receiveDate` → `invoiceDate` 依次取第一个非空，全空显示 `未填` |
| 状态 | 中性徽标 + 中文状态名 |
| 部件 | `{{ componentCount }} 个` |
| 操作 | `查看` 链接 → 详情 |

- 整行可点（`RouterLink` 包行），但行内不再放第二个跳转
- 移动（< 960px）：每行折成两行紧凑块 —— 第一行 `品牌型号` + 状态徽标，第二行 `品类 · 关键日期 · N 个部件`；块间 1px 分隔，不套卡片

### 5.5 四种状态，必须分开

| 状态 | 呈现 |
|---|---|
| 加载 | `AppSkeleton variant="row" :count="6"`（6 行骨架，列宽与真实行一致） |
| 出错 | `AppState variant="error"`，标题 `档案加载失败`，描述给后端 message 或 `请稍后重试`，action 插槽放 `重新加载` 按钮（**现在只有 `console.error`，必须补上**） |
| 空库 | `AppState variant="empty"`，标题 `还没有物品档案`，描述 `登记第一件物品，之后每次核验都能对上日期和部件`，action 放 `添加第一件物品` → `/assets/new` |
| 筛选无结果 | `AppState variant="empty"`，标题 `没有符合条件的档案`，描述 `换个关键字，或清空筛选条件`，action 放 `清空筛选` |

### 5.6 分页

`AppPagination :page :page-size :total` + `@update:page`，`pageSize = 20`，`total <= 20` 时不渲染。**不要**自己渲染 1..N 个页码按钮。

---

## 六、物品详情 `/assets/:id`（`DESIGN.md` §7.6）

### 6.1 顶部摘要

- 左侧：`品牌 + 型号`（`h1`）、下面一行 `系列 · 序列号掩码`（两者都空则整行不渲染）
- 右侧：状态徽标 + 主操作 `发起保修核验`（`AppButton to="/verify/:id"`）+ 次操作 `编辑档案`（`AppButton to="/assets/:id/edit"`，`secondary`）
- 摘要信息条：`品类` / `购买渠道` / `购买日期` / `收货日期` / `开票日期` / `实付金额` / `当前参考价`，**只为有值的字段渲染**，空值不占位、不显示 `—` 铺满一行
- 金额格式 `¥1,299.00`，`.tnum`

### 6.2 核心部件

- 分组标题 `核心部件` + 右侧 `添加部件`（打开 `PartDrawer`）
- 表格列：`部件`（名称 + 类型中文小字）/ `手填月数` / `到期日` / `来源` / `操作`（`编辑`、`删除`）
- 空值显示 `—`，不显示 `未填写`
- **来源口径（必须照此实现）**：`customExpiryDate` 或 `warrantyMonths` 任一有值 → `用户手填`；两者都为空 → `规则默认`（表示核验时按规则取值）。两者都不为空时以 `customExpiryDate` 为准展示来源
- 空态：`还没有登记部件` + `补充部件保修后，核验才能按部件单独算`
- 删除部件走 `AppDialog` 二次确认

### 6.3 延保

- 分组标题 `延保记录` + 右侧 `添加延保`
- 必须先有一行说明：`延保不改变原厂保修结论，只作为独立保障时段展示。`
- 表格列：`提供方` / `保单号` / `起止`（`startDate ~ endDate`，缺一端显示 `—`）/ `金额` / `操作`
- 空态：`没有延保记录`

### 6.4 危险区

- 页面底部独立分组，标题 `删除档案`，说明 `删除后不再出现在列表里；历史核验记录会保留。`
- `AppButton variant="danger"` + `AppDialog` 二次确认（标题 `确认删除该物品档案？`，描述与上面一致）
- 删除成功 → `router.replace('/assets')` + `toast.success('档案已删除')`

### 6.5 其他入口

- 摘要区下方一行文字链接：`查看该物品的核验记录` → `/verify/records?assetId={{ id }}`（该页已支持 `assetId` 查询参数，不要动它）
- 详情加载失败：`AppState variant="error"` + `重新加载`；404 / 无权限按 `ApiError.message` 原样展示，不自己编文案

### 6.6 抽屉

`PartDrawer`、`WarrantyDrawer` 用 `AppDrawer`（`width=480`）+ `AppField` 系列，字段与校验：

- 部件：`部件类型`（7 项中文必选）、`部件名称`（必填 ≤64）、`规格备注`（≤128）、`手填保修月数`（整数 0–120）、`手填到期日`（日期）；月数与到期日**至少填一个**，都填时以到期日为准（在字段下方写一句说明）
- 延保：`提供方`（必填 ≤64）、`保单号`（≤64）、`开始日期`、`结束日期`（结束不得早于开始）、`金额`（≥0）、`备注`（≤255）
- 提交中按钮 `保存中…` 且禁用；成功关闭抽屉 + 刷新详情 + `toast.success`

---

## 七、档案表单 `/assets/new`、`/assets/:id/edit`（`DESIGN.md` §7.7）

### 7.1 页头

- 新建：`h1` `添加物品`；编辑：`h1` `编辑档案`
- 页头下一句说明：`至少填写一个日期；部件保修可在详情页补充。`

### 7.2 三个分组（顺序固定）

| 分组 | 字段 |
|---|---|
| 基本信息 | 品类（必选，8 项中文）、品牌（必填 ≤64）、系列（≤64）、型号（≤128）、序列号掩码（≤32，help：`只保存掩码，不保存完整序列号`）、服务状态（5 项） |
| 购买与凭证 | 购买渠道（5 项，可空）、购买日期、收货日期、开票日期 |
| 价格与备注 | 实付金额、当前参考价、备注 |

- 桌面两列网格（`1fr 1fr`，间距 16px / 24px），窄字段不跨列；备注整行跨两列；< 960px 单列
- 金额：`AppInput inputmode="decimal"`，右侧固定单位 `元`（`span`，不可输入）；**金额一律左对齐**
- 日期：原生 `type="date"`，**不预填今天**，三个日期都可留空
- 备注：`AppTextarea`，后端是 `TEXT` 不设字数上限，前端只做 `trim`

### 7.3 校验与提交

- 保留现有规则：品牌必填；三个日期至少一个；`收货日期 < 购买日期` 时报错；金额不得为负
- 校验失败：字段下方 `AppField :error`，并把焦点移到第一个错误字段
- 服务端错误：表单顶部汇总条（`role="alert"`，`--feedback-danger` 系列），同时聚焦第一个出错字段；后端 message 原样展示
- 提交按钮：新建 `创建档案`、编辑 `保存修改`，提交中 `保存中…` + 禁用
- 成功：`router.replace('/assets/:id')` + `toast.success('档案已创建' / '修改已保存')`，**不弹阻断式成功对话框**
- 编辑态进入时先拉详情回填；加载失败给 `AppState variant="error"` + 重试

---

## 八、文案与「去 AI 味」

- 沿用 T2/T3 的禁用词全表（`100+ 品牌`、`官方政策实时匹配`、`最优性价比`、`科学测算`、`智能匹配`、`一键解决`、`实时同步`、`全面保障`、`权威认证`、`赋能`、`一站式`、`打造`、`全方位`、`开启旅程`、`立即体验`、`智能管家`、`AI`、`到期提醒`），三页 grep 必须为 0
- 旧页面里的 `开启保修权益守护`、`家庭数码资产`、`清晰掌握` 这类形容词一并去掉
- 状态、渠道、部件类型一律用中文标签，不直接渲染枚举值
- 空值统一 `—`（表格内）或整块不渲染（摘要区），不要写 `暂无` `未设置` `未知` 三种混用

---

## 九、视觉与响应式

- 只用 `tokens.css` 令牌；页面内尺寸（56/44px 行高、480 抽屉宽、两列网格）可写裸数值，**颜色一律走令牌**
- 卡片只在 `AppState`、`AppDialog`、`AppDrawer` 里出现；列表与表格**不包卡片**、不加阴影（`DESIGN.md` §3.6）
- 图标一律 `AppIcon`，页面里出现裸 `<svg>` 即返工
- 禁止内联 `style="..."`（旧的 `style="color: var(--brand)"` 那类全部清掉）
- 375 / 768 / 1024 / 1440 四档无横向滚动；表格在 < 960px 折行而不是横向滚动
- 焦点视觉沿用 `base.css`，不自己再写

---

## 十、可访问性

- 表格用语义 `<table>` + `<th scope="col">`；移动端折行后仍保留可读的字段名（如 `品类 · 智能手机`）
- 行内操作按钮必须有可辨识的名字（`编辑` / `删除` + 对应物品名，用 `aria-label` 补全，如 `删除 电池 部件`）
- 抽屉与对话框的焦点约束由 `AppDrawer` / `AppDialog` 负责，页面不要自己再写 Esc 监听
- 骨架屏容器加 `aria-busy="true"`
- 统计条用 `<dl>`（`dt` 标签 / `dd` 数字），不要用一堆 `div`

---

## 十一、验收

### 11.1 构建与静态检查

0. `docs/task/T4-baseline.sha256` 与 `T4-final.sha256` 的 `Compare-Object`，每个变化文件对应到本单条目
1. `npm run build`（含 `vue-tsc`）通过
2. `npm run lint` 通过
3. 三页内 `class="app-` 为 0（不再引用旧体系）
4. 三页内裸 `<svg` 为 0，`style="` 为 0
5. 三页内 `#[0-9a-fA-F]{3,8}` 与 `rgba(` 为 0
6. `Select-String -Path src\views\asset -Pattern 'console\.error'` 为 0（错误必须落到 `AppState` / toast）
7. `Select-String -Path src\components,src\views,src\router,src\styles -Pattern 'P4'` 为 0；`alert\('` 为 0
8. 禁用词扫描为 0
9. `package.json` 无新增
10. `icons.ts` 只允许出现 `edit`、`trash` 两个新键，汇报里单列

### 11.2 路由与交互（10 条）

| # | 操作 | 预期 |
|---|---|---|
| 1 | 未登录访问 `/assets` | 跳 `/login?redirect=/assets` |
| 2 | 有数据时进列表 | 先 6 行骨架，再出表格；统计条四项与接口一致 |
| 3 | 库里没有档案 | 空态「还没有物品档案」→ `添加第一件物品` 进 `/assets/new` |
| 4 | 关键词无命中 | 空态「没有符合条件的档案」+ `清空筛选`，与 3 的文案不同 |
| 5 | 选品类 + 状态 | 出现 `已筛选：…` chip，页码回 1，`清空` 后条件与结果同时复原 |
| 6 | 进详情 | 摘要只显示有值字段；部件表来源列按 §6.2 口径 |
| 7 | 删除档案 | `AppDialog` 二次确认 → 回 `/assets` + toast；取消则不动 |
| 8 | 新建不填日期 | 阻止提交，焦点落到购买日期；补齐后创建成功 → 详情页 + toast |
| 9 | 编辑后保存 | 详情页显示新值 + toast；URL 停在详情页，不跳列表 |
| 10 | 详情页两个入口 | `发起保修核验` → `/verify/:id`；`查看该物品的核验记录` → `/verify/records?assetId=:id` |

### 11.3 视觉

11. 1440：列表 / 详情 / 表单各 1 张；375：同上各 1 张
12. 状态图：骨架、空库、筛选无结果、删除确认、部件抽屉 各 1 张
13. 三处表格的行高与表头高逐值一致（56 / 44），截图里能数出来
14. Console 无报错、无 Vue warning

### 11.4 交付附件

- U1–U5 与 §三 清单逐条说明
- 10 条交互用例结果表
- 截图路径清单（含 U5 的两张 Landing 复检图）
- 与 `DESIGN.md` 的偏差、遗留问题
- 无法截图时如实说明，**不得虚构路径或复用旧图**

---

## 十二、绝对禁止

- 改 `DESIGN.md` / `RULES.md` / `AGENTS.md` / 本单
- 改 `api/**`、`stores/**`、`router/index.ts`、`tokens.css`、`AppLayout.vue`
- 删 `styles/app.css`、`admin.css`、`verify.css`
- 新增依赖、图片、Web Font；用 UI 库或图标库
- 用结论色（`--verdict-*`）或生命周期色（`--status-*`）表达服务状态
- 把列表做成卡片网格；把统计条做成四张带图标的卡
- 用 `alert()` / `confirm()`；用 emoji 当图标
- 为了让页面「更饱满」编造统计、评分、节省金额

---

## 十三、交付汇报格式

```
T4-01 交付

U1–U5：<逐条 完成/未完成 + 一句说明>
新增文件：<config 两个 + components/asset 清单>
图标增补：<edit / trash 是否新增>

列表：<统计条 / 筛选 chip / 四种状态 三项自检>
详情：<摘要空值处理 / 来源口径 / 危险区 三项自检>
表单：<三分组 / 金额单位 / 校验与聚焦 三项自检>

构建：npm run build <通过/失败>；npm run lint <通过/失败>
静态检查：<§11.1 第 3–10 条结果>
交互用例：<10 条结果表>
截图：<三页 × 两宽度 + 五个状态 + 两张 Landing 复检 路径>

与 DESIGN.md 的偏差：<逐条，没有写「无」>
遗留问题：<逐条>
```

汇报末尾附一句：本轮是否新增了任何依赖 / 图片 / 字体。没有就写「均未新增」。
