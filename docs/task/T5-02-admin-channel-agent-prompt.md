# T5-02 · 管理端官方渠道（列表 + 编辑）前端开发 Prompt

你是本项目的 Coding Agent。本轮任务：**把官方渠道列表与编辑页从旧 `admin.css` 体系迁到新设计系统**，并按 `DESIGN.md` §7.9 重做筛选、四态、行操作、价目表编辑与跳转入口。

本单是 T5-01 的下一张卡，也是 T5 的最后一张。做完这两页，`admin.css` 与 `AppNotice.vue` 在全仓**零引用**，T6 才能删。

依据：`DESIGN.md` §0 / §2.3 / §3.6 / §4.3 / §5.1 / §6.1 / §6.2 / §6.3 / §6.4 / §6.6 / §6.7 / §6.8 / §7.9 / §8 / §11 / §12。**与 `DESIGN.md` 冲突以它为准；与 `backend/RULES.md` 冲突以 `RULES.md` 为准。**

---

## 〇、开工前先修一处 T5-01 遗留（3 行）

`src/views/admin/RuleListView.vue` 第 239 行：

```vue
<AppButton to="/admin/rules/new" variant="primary" leading-icon="plus">
```

`AppButton` **没有** `leading-icon` 这个 prop，它只有 `icon` 插槽（见 `components/base/AppButton.vue` 第 6–23 行）。现在的实际效果是：按钮上没有图标，DOM 里多出一个无效属性 `leading-icon="plus"`。

改成：

```vue
<AppButton to="/admin/rules/new" variant="primary">
  <template #icon>
    <AppIcon name="plus" :size="16" />
  </template>
  新建规则
</AppButton>
```

并把 `AppIcon` 加进该文件的 import。**只改这一处，不要顺手改规则页其他东西**——本轮 `RuleListView.vue` 的唯一允许改动就是这 3 行 + 1 行 import。

---

## 一、开工前必须读完

1. `DESIGN.md` §6.4（操作列最多两个主操作）/ §6.6（错误 ≠ 空态）/ §6.7（禁用 `confirm()`）/ §6.8（Dialog 写明对象与后果）/ §7.9（管理端）/ §11.2 / §12
2. 本单
3. 现状（两页都在旧体系上，业务逻辑可用但校验与文案有硬伤）：
   - `src/views/admin/ChannelListView.vue`（303 行）、`ChannelEditView.vue`（480 行）——**两页都整体重写**
   - `src/styles/admin.css`（945 行，`main.ts` 全局引入，**本轮不删**，但本轮之后应零引用）
   - `src/components/AppNotice.vue`（全局样式 + 裸 `<svg>`，**仅剩 `ChannelEditView` 两处引用**，本轮停用，T6 与 `admin.css` 一起删）
   - 可复用：`components/base/*`（`AppButton` / `AppField` / `AppInput` / `AppSelect` / `AppTextarea` / `AppIcon` / `AppSkeleton` / `AppState` / `AppPagination` / `AppDialog`）、`composables/useToast.ts`、`config/category.ts`、`config/asset.ts`（`COMPONENT_TYPE_LABELS` / `COMPONENT_TYPE_OPTIONS`）
   - `src/api/admin.ts`（`pageAdminChannels` / `getAdminChannelDetail` / `createAdminChannel` / `updateAdminChannel` / `deleteAdminChannel`）、`src/api/types.ts`（**两者都不许改**）
4. 后端真实约束（前端校验必须与之一致，不许自己发明）：
   - `brandName` 必填 ≤64；`categoryCode` 必填 ≤32；**`(brandName, categoryCode)` 全局唯一**，重复时报 `ADMIN_CHANNEL_DUPLICATE`，由后端 message 原样展示
   - `officialHotline` **≤32**（建表 `VARCHAR(32)`）；三个 URL 各 **≤512**；`remark` **≤255**；`mailRepairGuide` 为 `TEXT`，无长度约束
   - 三个 URL 若填写，必须以 `http://` 或 `https://` 开头（后端 `validateChannelFields` 校验）
   - 价目：`serviceItemName` 必填 ≤64、同渠道内不得重名；`referencePrice` 必填、`>= 0`、`NUMERIC(10,2)`（**整数位最多 10 位、小数最多 2 位**）；`priceNote` ≤255；`componentType` 只能取 `WHOLE / MAINBOARD / PANEL / BATTERY / ADAPTER / CHARGING_CASE / EARBUD_UNIT` 或留空（留空 = 不限部件）
   - 保存价目是**整表替换**（先 `delete` 再 `insert`），没有单条编辑接口；价目表行没有 id，前端 `key` 用下标
   - 删除渠道是**物理删除**，同一事务内先删价目（`AdminOfficialChannelServiceImpl.deleteChannel`）。`verify_record` 不引用 `brand_service_price`，历史核验记录仍保留自己的价目快照
   - **渠道接口没有 `rowVersion`，也没有草稿/发布态**——不要伪造 409 冲突提示，不要加「发布」按钮

**第一轮只出计划，不写代码。** 不超过 15 行：改哪些文件、分几步、怎么验、预判哪里会卡。

---

## 二、旧实现的七处硬伤（V1–V7，重写时必须消失）

| # | 位置 | 问题 | 改法 |
|---|---|---|---|
| V1 | `ChannelEditView.vue` 第 296 / 448 / 362 行；第 157–164 行 | 字段上限与后端不一致：`officialHotline` 写 `maxlength="64"`（后端 32）、`priceNote` 写 `maxlength="128"`（后端 255）、`remark` 的 `<textarea>`（第 362 行）**完全没有 maxlength**（后端 255）。参考价只校验 `>= 0`，不校验后端要求的两位小数。结果是前端全过、整页提交后才被服务端打回，且打回位置说不清 | 上限一律按 §一-4 的常量写：`officialHotline` 32、`remark` 255、`priceNote` 255、URL 512；参考价补「最多两位小数、整数位不超过 10 位」校验 |
| V2 | `ChannelListView.vue` 第 81 行 | 用原生 `confirm()` 删除，`DESIGN.md` §6.7 明确禁止；文案虽提到价目会被清除，但没有回述「不可恢复」与「历史核验记录不受影响」，也没写清删的是哪一条 | 改 `AppDialog`：标题写明「品牌 · 品类」，正文写价目条数 + 不可恢复 + 历史记录不受影响，删除按钮 `variant="danger"`，取消不发请求 |
| V3 | `ChannelListView.vue` 第 12–13、74–78、277–299 行 | 自绘「上一页 / 下一页」+ 文本页码，`pageSize = 10`，与规则列表的 20 不一致 | `AppPagination`，`pageSize = 20`，`total <= 20` 不渲染 |
| V4 | 两页共 25 处内联 `style="..."`（列表 14 / 编辑 11）、7 处裸 `<svg>`（列表 4 / 编辑 3）；`ChannelEditView` 用 `AppNotice` 接管成功/错误提示 | 违反「禁止内联样式」「图标一律 `AppIcon`」。更实际的问题：第 195 / 199 行先给 `successNotice` 赋值、紧接着 `router.push`，`AppNotice` 随页面卸载，**成功提示用户从来没看见过** | 全部换 `App*` 组件与令牌；成功提示改 `useToast().success()`（`AppToast` 挂在 `App.vue`，跨路由存活）；服务端错误改页内 `role="alert"` 汇总条；**不再 import `AppNotice`** |
| V5 | `ChannelListView.vue` 第 172–197 行；`ChannelEditView.vue` 第 103–107 行 | 四态不分：加载态是表格里一行「加载中...」，空库与筛选无结果共用一段文字（只有标题不同），错误态只在表格上方加一条横幅、表格照旧渲染——断网时看起来就像「没有数据」。详情加载失败后表单仍然渲染成可编辑空白页，用户可以直接把一条正常渠道覆盖成空 | 列表：骨架 / 错误 / 空库 / 筛选无结果四态分开，**请求失败不得落到空态**。编辑页：详情加载失败显示 `AppState variant="error"` + `重新加载`，**不渲染表单** |
| V6 | `ChannelEditView.vue` 第 386–389 行；第 64–73 行 | ① 价目区说明还写着「本轮不参与计算，P5 阶段正式启用」——P5 已交付，经济性红线正在用这张表，这句话现在是**错的**；② 部件类型下拉直接渲染枚举：`整机 (WHOLE)`、`屏幕面板 (PANEL)`，`DESIGN.md` 禁止把枚举值给用户看 | ① 改成真实说明：价格是核验时经济性红线的唯一价格来源，用户选中的维修项按此价计算；② 用 `config/asset.ts` 的 `COMPONENT_TYPE_LABELS`，选项前置一项「不限部件」（值 `''`），标签里不出现英文枚举 |
| V7 | `ChannelListView.vue` 第 159–169、215–247 行；`ChannelEditView.vue` 第 271 / 312 / 327 / 342 / 418 / 438 行 | 可访问性缺口：表头无 `scope="col"`；「线上服务入口」三个 2 字链接（查询 / 网点 / 报修）只靠 `title` 区分，读屏念出来是三个「查询」；6 处字段错误都是裸 `<div class="admin-field-error">`，与输入框没有 `aria-describedby` 关联，也没有 `aria-invalid`；删除按钮 `disabled` 时没有任何原因说明；两页都没有 `aria-busy` | 表头补 `scope="col"`；三个外链写完整 `aria-label`（含品牌与「在新窗口打开」）；字段错误统一走 `AppField :error`（组件内部已做 `aria-describedby` + `role="alert"`）；删除禁用时按钮旁给原因；骨架容器 `aria-busy="true"` |

做完 `V1–V7` 后先跑一次构建，逐条写进汇报，再开始 §三。

---

## 三、范围

### 做

| # | 文件 | 动作 |
|---|---|---|
| 1 | `src/config/channel.ts` | 新建：三个外链字段的定义（key / 短标签 / 长标签 / 占位示例）、字段上限常量（32 / 64 / 255 / 512）、价目部件选项（「不限部件」+ 7 项中文）、价目表说明文案 |
| 2 | `src/components/admin/ChannelEntryLinks.vue` | 新建：把 `warrantyQueryUrl / serviceMapUrl / onlineRepairUrl` 渲染成最多三个紧凑外链（`external` 图标 + 短标签 + 完整 `aria-label`），全空显示 `—` |
| 3 | `src/components/admin/PriceRowsEditor.vue` | 新建：保外价目动态行编辑（表头 44、行内输入、增删、字段错误），只负责渲染与校验展示，不持有提交逻辑 |
| 4 | `src/views/admin/ChannelListView.vue` | 重写模板与样式；筛选、四态、分页、行操作、删除弹窗按 §五 |
| 5 | `src/views/admin/ChannelEditView.vue` | 重写模板与样式；三个固定分区 + 价目表，逻辑与校验保留并补齐 |
| 6 | `src/views/admin/RuleListView.vue` | 只改 §〇 提到的 4 行（`leading-icon` → `#icon` 插槽 + import `AppIcon`） |

### 不做（越界即返工）

- 不改 `/admin/rules` 两页（除 §〇 那 4 行）、`/assets/**`、`/verify/**`、Landing、Auth、`AppLayout`、`NotFoundView`
- 不改 `src/api/**`（含 `types.ts`）、`src/stores/**`、`src/router/index.ts`
- 不改 `tokens.css`；**不新增设计令牌**
- 不删、不改 `styles/admin.css` 与 `styles/app.css`；**不删 `components/AppNotice.vue`**（停用即可，T6 统一清）
- 不新增依赖、图片、Web Font、图标（`icons.ts` **零改动**）
- 不改后端、不执行 DDL/DML、不新增接口、不做「价目单条编辑」
- 不做渠道导入导出、批量删除、渠道与规则的关联配置
- 不做「未保存离开」拦截（本轮无此范围）

---

## 四、共用规则（先定死）

- 页面一律 `<AppLayout>` 包裹；内容区宽度与 32px 内边距由 `AppLayout` 的 `.shell-content` 提供，页面**不要再套限宽容器**
- 页头：`h1` `--text-h1`（字重 **600**，不许 700）+ 副标题 `--text-ui --ink-3`，右侧主操作；页头与内容间距 24px
- 表格：行高 **56px**、表头 **44px**、表头 `--text-caption --ink-3`、行间 `1px solid var(--line)`、单元格左右内边距 12px、数字/日期 `.tnum`、**无斑马纹、无卡片包裹、无圆角**
- 表单：`AppField` + `AppInput/AppSelect/AppTextarea`，错误走 `AppField :error`；`hint` 与 `error` 二选一（错误替换 hint 位置）
- 按钮：`AppButton`；危险动作 `variant="danger"`；表格内 `size="sm"`；图标一律 `<template #icon><AppIcon … /></template>`（**没有 `leading-icon` 这个 prop**）
- 禁止 emoji、禁止裸 `<svg>`、禁止静态 `style="..."`、禁止 `#hex` / `rgba()`
- 移动端（< 960px）：宽表格**横向滚动**并让首列「品牌 / 品类」可见（`position: sticky; left: 0` + 白底），不折成卡片、不 `display:none` 隐藏字段
- 枚举一律中文：`PHONE` → 智能手机、`PANEL` → 屏幕面板；任何位置都不出现 `PHONE` / `(WHOLE)` 这类枚举值
- 空值在表格里统一 `—`（U+2014），不用 `-`、不用 `暂无`、不用 `未配置`

---

## 五、渠道列表 `/admin/channels`

### 5.1 页头

- `h1`：`官方售后渠道`
- 副标题：`维护各品牌的官方服务入口与保外参考价目，核验时按品牌与品类匹配。`
- 主按钮：`新建渠道` → `/admin/channels/new`，`plus` 图标（**用 `#icon` 插槽**）

### 5.2 筛选

- 关键字（`search` 图标，占位 `搜索品牌名称`，回车或失焦即查）、品类（9 项：全部分类 + 8 品类）
- 页码回 1
- 有条件时工具条下方一行：`已筛选：` + 条件 chip + `清空`；无条件整行不渲染
- 工具条不写「共 N 条」——分页组件已经显示

### 5.3 表格

列顺序固定：

| 列 | 内容 |
|---|---|
| 品牌 / 品类 | 第一行 `brandName`（500 字重），第二行品类中文名（`--text-sm --ink-3`）；首列 `< 960px` 吸附 |
| 官方热线 | `officialHotline` 原样输出，`.tnum`；为空 `—` |
| 服务入口 | `ChannelEntryLinks`：最多三个 `external` 图标 + 短标签（保修查询 / 服务网点 / 在线报修），`target="_blank"` + `rel="noopener noreferrer"`；全空 `—` |
| 价目数 | `priceCount` 纯数字右对齐 `.tnum`，列头写 `价目数`，**不要**在单元格里再写「项维修价目」 |
| 更新时间 | `updatedAt` 原样输出，`--text-sm --ink-3 .tnum` |
| 操作 | 见下 |

行操作（**只有两个**）：

| 主操作 | 次操作 |
|---|---|
| `编辑` → `/admin/channels/:id`（`variant="ghost" size="sm"`） | `删除`（`variant="danger" size="sm"`，打开 `AppDialog`） |

- 行本身不可点，不额外做「查看」——渠道没有只读态，编辑页就是详情页
- 删除中该行按钮 `loading`，其他行按钮 `disabled` 且不发请求

### 5.4 四种状态

| 状态 | 呈现 |
|---|---|
| 加载 | `AppSkeleton variant="row" :count="6"`，容器 `aria-busy="true"` |
| 出错 | `AppState variant="error"`，标题 `渠道列表加载失败`，描述给后端 message 或 `请稍后重试`，`#action` 放 `重新加载` |
| 空库 | `AppState variant="empty"`，标题 `还没有官方售后渠道`，描述 `录入品牌的官方服务入口与保外参考价目，核验时才能给出维修决策参考`，`#action` 放 `新建第一个渠道` |
| 筛选无结果 | `AppState variant="empty"`，标题 `没有符合条件的渠道`，描述 `换个关键字，或清空筛选条件`，`#action` 放 `清空筛选` |

- **请求失败不得落到空态**（`DESIGN.md` §6.6）
- 空库与筛选无结果必须是两套不同文案与不同动作

### 5.5 删除弹窗

- 标题：`删除「{brandName} · {品类中文}」的官方渠道？`
- 正文：`该渠道下的 {priceCount} 条保外参考价目会一并删除，不可恢复。已产生的核验记录不受影响，仍保留当时的价目快照。`（`priceCount` 为 0 时改写成 `该渠道下暂无保外参考价目。删除后不可恢复。已产生的核验记录不受影响。`）
- 按钮：`取消`（secondary）/ `删除渠道`（danger，`loading`）
- 取消不发请求；成功 → `toast.success('官方渠道已删除')` + 重新拉列表；若删完当前页为空且 `page > 1`，回上一页

### 5.6 分页

`AppPagination :page :page-size="20" :total` + `@update:page`；`total <= 20` 不渲染。

---

## 六、渠道编辑页 `/admin/channels/new`、`/admin/channels/:id`

### 6.1 页头

- 新建：`h1` `新建渠道`，副标题 `填写品牌、服务入口与保外参考价目，保存后立即生效。`
- 编辑：`h1` `编辑渠道`，副标题 `{brandName} · {品类中文}`
- 右侧动作：`保存`（`variant="primary"`，`loading` 时文案保留「保存」并显示 `保存中…`）
- 详情加载中：页头只渲染 `h1`，不渲染副标题与按钮

### 6.2 三个固定分区（顺序不变）

| 分区 | 字段 |
|---|---|
| 01 渠道主体 | `品牌名称`（必填 ≤64，占位 `例如：小米`）、`适用品类`（必选 8 项，编辑态可改）、`官方服务热线`（选填 ≤32，占位 `例如：400-100-5678`，`.tnum`） |
| 02 服务入口 | `保修状态查询链接`、`服务网点与直营店链接`、`在线预约报修链接`（各选填 ≤512，hint `以 http:// 或 https:// 开头`）、`寄修与送修指引`（`AppTextarea` rows 4，hint `纯文本，保存后会显示在核验结果的官方渠道信息里`）、`备注`（`AppTextarea` rows 3，≤255，hint `仅管理员可见，不展示给消费者`） |
| 03 保外参考价目 | `PriceRowsEditor` + 说明 + `添加一条价目` + 条数与整表替换提示 |

- 分区标题 `h2` `--text-title` + 一句目的说明 `--text-sm --ink-3`，标题下 1px `--line`
- 01 区桌面双列（首列品牌、次列品类、热线跨整行）；02 区三个 URL 整行、两个 textarea 整行；< 960px 全部单列
- 01 区说明：`同一品牌在同一品类下只能有一条渠道记录，重复保存会被服务端拒绝。`

### 6.3 价目表（03 区）

表头（44px，`scope="col"`）：`维修项目名称` `对应部件类型` `参考价（元）` `价格口径说明` `操作`

- 列宽：名称 240 / 部件类型 180 / 参考价 160 / 说明自适应（最小 200）/ 操作 80
- 行内控件高度 40px（不强制 56px 行高，错误文案会把行撑高；仍保持 1px 分隔线与无斑马纹）
- `维修项目名称`：`AppInput` ≤64，占位 `例如：更换屏幕总成`，必填
- `对应部件类型`：`AppSelect`，选项为「不限部件」+ `COMPONENT_TYPE_LABELS` 7 项中文
- `参考价（元）`：`AppInput inputmode="decimal"`，必填、`>= 0`、最多两位小数
- `价格口径说明`：`AppInput` ≤255，占位 `例如：含 100 元人工费`
- `操作`：`删除`（`variant="ghost" size="sm"`，`aria-label="删除价目 更换屏幕总成"`；名称为空时用 `删除第 {n} 条价目`）
- 空态：整块不再渲染表格，改一行说明 `还没有价格条目。保外维修价目是核验时经济性红线的唯一价格来源，建议至少录入一条。` + `添加第一条价目`
- 表下方左侧 `添加一条价目`（secondary + `plus` 图标），右侧 `共 {n} 条。保存时会整表替换该渠道下的全部价目。`（`--text-caption --ink-3`）
- 不再出现「本轮不参与计算」「P5 阶段」这类内部阶段说明

### 6.4 加载中与加载失败

- 加载中：`AppSkeleton variant="block" :count="4"` 铺在表单位置，容器 `aria-busy="true"`；页头只留 `h1`
- 加载失败：`AppState variant="error"`，标题 `渠道详情加载失败`，描述给后端 message 或 `请稍后重试`，`#action` 放 `重新加载`
- **失败时不渲染表单**（避免用空表单覆盖已有数据）
- 后端返回 404（`ApiError.code === 404`，`ApiError` 从 `@/api/request` 引入）时标题改 `该渠道不存在或已被删除`，`#action` 放 `返回列表`

---

## 七、行为契约（不许改语义）

| 动作 | 行为 |
|---|---|
| 保存（新建） | `createAdminChannel(payload)` → `toast.success('渠道已创建')` → `router.replace('/admin/channels/:newId')` 并重新拉详情 |
| 保存（编辑） | `updateAdminChannel(id, payload)` → `toast.success('渠道已保存')` → 重新拉详情（刷新 `updatedAt` 与价目），**停留在本页** |
| 删除 | 仅列表页：`deleteAdminChannel(id)` → `toast.success('官方渠道已删除')` → 重新拉列表（必要时回上一页） |
| 重复渠道 | 后端 `ADMIN_CHANNEL_DUPLICATE` 的 message 原样进页内 `role="alert"` 汇总条，不自己拼文案、不猜是哪个字段 |
| 前端校验 | `brandName` 必填 ≤64；`officialHotline` ≤32；三个 URL 若填必须以 `http(s)://` 开头且 ≤512；`remark` ≤255；价目名称必填 ≤64 且同渠道不重名；参考价必填、`>= 0`、最多两位小数；`priceNote` ≤255。失败时字段下方报错 + 焦点移到第一个错误 |
| 失败提示 | 保存/删除失败：页内 `role="alert"` 汇总条（列表页在表格上方，编辑页在页头下方），文案为后端 message；不用 `toast.error` 顶替，避免 4 秒后消失 |
| 409 | **渠道接口没有 `rowVersion`，不做冲突检测**，不要伪造这条提示 |

---

## 八、文案与「去 AI 味」

- 沿用禁用词全表（`100+ 品牌`、`官方政策实时匹配`、`最优性价比`、`科学测算`、`智能匹配`、`一键解决`、`实时同步`、`全面保障`、`权威认证`、`赋能`、`一站式`、`打造`、`全方位`、`开启旅程`、`立即体验`、`智能管家`、`AI`、`到期提醒`），两页 grep 必须为 0
- 内部阶段词一律不出现：`P5`、`T5`、`RULES §`、`MVP`、`本轮`、`阶段正式启用`
- 不写感叹号，不写「请放心」「已为您」
- 状态、品类、部件类型一律中文标签，不直接渲染枚举值
- 空值：表格内 `—`，表单 hint 不写「无」

---

## 九、可访问性

- 每页一个 `<h1>`；分区标题 `h2`
- 筛选下拉必须有可见 `<label>`（可 `sr-only`），不许只有 placeholder
- 表格 `<th scope="col">`；三个外链 `aria-label` 必须能区分（含品牌 + 入口名 + `在新窗口打开`）
- 价目表每一行的输入都要有可辨识名：用 `AppField` 的 `label`（可 `sr-only`，文案带行号），不能只靠 placeholder
- `AppDialog` 的焦点约束、Esc、焦点归还未交由页面自己实现
- 骨架容器 `aria-busy="true"`；错误汇总条 `role="alert"` 且 `tabindex="-1"`，报错后聚焦
- 参考价输入 `inputmode="decimal"`；错误用文字 + `aria-invalid`，不只靠颜色

---

## 十、验收

### 10.1 构建与静态检查

0. 开工第一条命令：`src` 全量 SHA256 落 `docs/task/T5-02-baseline.sha256`；收工落 `T5-02-final.sha256`，格式沿用 `T4-02-final.sha256`（`<hash>  src/...`）。**未列入清单的文件哈希必须完全一致**
1. `npm run build`（含 `vue-tsc`）通过
2. `npm run lint` 通过
3. `confirm(` 与 `alert(` **全仓**为 0（本轮清掉最后一处）
4. `class="admin-` 两页为 0；`AppNotice` **全仓引用**为 0
5. 静态 `style="` 为 0；裸 `<svg` 为 0；`#[0-9a-fA-F]{3,8}` 与 `rgba?\(` 为 0
6. `console.` 为 0；`P5` / `T5` / `P4` / `MVP` 为 0
7. 两页出现 `AppPagination`；`pageSize` 为 20
8. 禁用词扫描为 0
9. `icons.ts`、`package.json`、`api/**`、`styles/admin.css`、`styles/app.css`、`components/AppNotice.vue` **哈希与基线一致**
10. `styles/admin.css` 仍被 `main.ts` 引入，但 `grep -rn 'class="admin-' src` 已为 0（T6 才能删文件）
11. 表格数值：列表行高 56 / 表头 44，与 T5-01 截图口径一致

### 10.2 路由与交互（16 条）

| # | 操作 | 预期 |
|---|---|---|
| 1 | 未登录访问 `/admin/channels` | 跳 `/login?redirect=/admin/channels` |
| 2 | 消费者账号访问 `/admin/channels` | 回 `/assets`（现状保留） |
| 3 | 有数据进列表 | 先 6 行骨架，再出表格；品类显示中文、热线原样、价目数是纯数字 |
| 4 | 库里没有渠道 | 空态 `还没有官方售后渠道` → `新建第一个渠道` 进新建页 |
| 5 | 关键字/品类筛选 | 出现 `已筛选：` chip，页码回 1，`清空` 后复原 |
| 6 | 筛选无结果 | 空态 `没有符合条件的渠道`，与 4 的文案和按钮都不同 |
| 7 | 断开后端 | `AppState` 错误 + `重新加载`，**不出现空态** |
| 8 | 行操作 | 只有 `编辑`、`删除` 两个入口 |
| 9 | 点 `删除` | `AppDialog` 标题含「品牌 · 品类」，正文含价目条数与「不可恢复」；取消不发请求 |
| 10 | 确认删除 | toast + 列表刷新；删掉第 2 页最后一条时回第 1 页 |
| 11 | 新建：品牌留空点保存 | 阻止保存，品牌字段下报 `品牌名称不能为空`，焦点落在品牌输入框 |
| 12 | 热线填 40 个字符 | 输入被截在 32 字（`maxlength`），不会等到提交才失败 |
| 13 | 参考价填 `12.345` | 阻止保存，该行报 `参考价最多两位小数` |
| 14 | 备注填 300 字 | 输入被截在 255 字（`maxlength`），与后端上限一致 |
| 15 | 保存成功 | 编辑态：停留本页 + toast `渠道已保存`，`更新时间` 变化；新建态：跳到 `/admin/channels/:newId` + toast `渠道已创建` |
| 16 | 访问 `/admin/channels/999999` | `AppState` 错误 `该渠道不存在或已被删除` + `返回列表`，**不渲染空白表单** |

### 10.3 视觉

1. 列表 1440 / 1024 / 375 各 1 张（1024 与 375 用来证明横向滚动 + 首列粘住）
2. 新建页 1440 / 375 各 1 张；编辑页（含至少 2 条价目）1440 1 张
3. 状态图：骨架、空库、筛选无结果、加载失败、删除确认弹窗、详情 404，各 1 张
4. 表格行高 56 / 表头 44，截图里能数出来
5. Console 无报错、无 Vue warning
6. **每张截图必须唯一**：收工前跑 `sha256sum docs/screenshots/channel-*.png | sort | uniq -w64 -D`，必须无输出

### 10.4 交付附件

- V1–V7 与 §三 清单逐条说明
- 16 条交互用例结果表
- 截图路径清单
- 与 `DESIGN.md` 的偏差、遗留问题
- 无法截图时如实说明，**不得虚构路径或复用旧图**

---

## 十一、绝对禁止

- 改 `DESIGN.md` / `RULES.md` / `AGENTS.md` / 本单
- 改 `api/**`、`stores/**`、`router/index.ts`、`tokens.css`、`AppLayout.vue`、`/admin/rules`（除 §〇 那 4 行）、`/assets/**`、`/verify/**`
- 删或改 `styles/admin.css`、`styles/app.css`；删 `AppNotice.vue`
- 新增依赖、图片、Web Font、图标；用 UI 库或图标库
- 用 `confirm()` / `alert()`；用阻断式成功弹窗
- 用结论色（`--verdict-*`）或生命周期色（`--status-*`）表达渠道状态（渠道没有状态）
- 伪造 `rowVersion`、409 提示、发布/撤回按钮等渠道接口不存在的东西
- 把宽表格在移动端折成卡片、或用 `display:none` 隐藏业务字段
- 用 `err.message.includes(...)` 猜字段位置
- 在单元格里直接渲染 `PHONE` / `(WHOLE)` 这类枚举值

---

## 十二、交付汇报格式

```
T5-02 交付

〇 T5-01 遗留：leading-icon 已改为 #icon 插槽 <是/否>
V1–V7：<逐条 完成/未完成 + 一句说明>
新增文件：<config/channel.ts + components/admin/* 清单>
停用：AppNotice 全仓引用已为 0 <是/否>

列表：<六列 / 两个操作 / 四态 / 分页 / 删除弹窗 五项自检>
编辑：<三个分区 / 价目表 / 详情失败态 / 校验上限 四项自检>
行为：<新建保存 / 编辑保存 / 删除 / 重复渠道 / 失败提示 五项自检>

构建：npm run build <通过/失败>；npm run lint <通过/失败>
静态检查：<§10.1 第 3–11 条结果>
交互用例：<16 条结果表>
截图：<§10.3 全部路径 + 查重命令输出>

与 DESIGN.md 的偏差：<逐条，没有写「无」>
遗留问题：<逐条>
```
