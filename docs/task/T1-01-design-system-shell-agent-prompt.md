# T1-01 · 设计系统落地与 App Shell 前端开发 Prompt

你是本项目的 Coding Agent。本轮任务：**把 `DESIGN.md` 里的设计令牌、全局样式、基础组件和应用外壳做出来**，让后面 T2–T5 的页面有统一的底座可用。

本轮**只做底座**。页面内容、文案、业务逻辑一律不动：`/` 仍是现在的重定向，Landing、登录注册、我的物品、核验、管理端的界面在后续任务卡里重做。

本单的依据是仓库根目录 `DESIGN.md`（已定稿，2026-11-02 含色值修正）。**本单与 `DESIGN.md` 冲突时以 `DESIGN.md` 为准；`DESIGN.md` 与 `backend/RULES.md` 冲突时以 `RULES.md` 为准。**

---

## 一、开工前必须读完

按顺序：

1. `DESIGN.md` 全文。重点：§2（品牌与文案）、§3（全部令牌，含 2026-11-02 的色值修正）、§5（图标）、§6（组件规范）、§7.4（App Shell）、§7.10（404 与路由优先级）、§11（实施红线）、§12（验收基线）
2. `backend/RULES.md` §6（安全），了解哪些东西不许碰
3. 现状代码，**不要凭本单猜结构**：
   - `frontend/src/main.ts`、`App.vue`、`index.html`
   - `frontend/src/styles/tokens.css`（91 行）、`app.css`（1404 行，本轮**只读**，用来确认旧类名与旧令牌引用）
   - `frontend/src/components/AppLayout.vue`（本轮重写对象）、`FormField.vue`、`AppNotice.vue`
   - `frontend/src/router/index.ts`、`stores/user.ts`、`api/request.ts`（后两个本轮**不改**）
   - `frontend/src/views/asset/AssetListView.vue`（看页面如何包 `<AppLayout>`，确认插槽契约）

**第一轮只出计划，不写代码。** 用不超过 15 行回答：改哪些文件、分几步、每步怎么验、预判哪里会卡。等确认后再动手。

---

## 二、范围

### 做

| # | 文件 | 动作 |
|---|---|---|
| 1 | `src/styles/tokens.css` | 重写为纯令牌文件（§三），含过渡别名 |
| 2 | `src/styles/base.css` | 新建：reset、排版基线、焦点、`.sr-only`、`.tnum`、动效降级 |
| 3 | `src/config/brand.ts` | 新建：`BRAND_NAME` 唯一来源 |
| 4 | `src/components/base/*` | 新建基础组件（§四） |
| 5 | `src/composables/useToast.ts`、`useFocusTrap.ts` | 新建 |
| 6 | `src/components/AppLayout.vue` | 重写为新的应用外壳（§五），**保持 `<slot />` 契约** |
| 7 | `src/views/NotFoundView.vue` | 新建 404 页（§六） |
| 8 | `src/router/index.ts` | 改兜底路由、守卫顺序、`document.title`（§六） |
| 9 | `src/main.ts` | 增加 `base.css` 引入，顺序见 §3.3 |
| 10 | `index.html` | `<title>` 改为「保修决策助手」 |

### 不做（越界即返工）

- 不改 12 个页面视图的任何内容、文案、结构、交互；不改 `LoginView` / `RegisterView` / `AssetListView` / `AssetDetailView` / `AssetFormView` / `VerifyWorkflowView` / `VerifyRecordListView` / `VerifyRecordDetailView` / `RuleListView` / `RuleEditView` / `ChannelListView` / `ChannelEditView`
- 不改 `src/api/**`、`src/stores/user.ts`、`src/api/request.ts`（401 清令牌与跳转逻辑一个字都不许动）
- 不删除 `app.css` / `admin.css` / `verify.css` / `auth.css`，不删除旧组件（`FormField.vue`、`AppNotice.vue`、`ComponentDrawer.vue`、`WarrantyDrawer.vue`、`VerifyResultCard.vue`、`RedlinePanel.vue`、`EvidencePanel.vue`、`VerifyVerdictBadge.vue`）——它们在 T4/T5 迁移时再删
- 不动 `src/views/HomeView.vue`（死代码，T6 统一清理）
- 不新增路由页面（Landing、登录注册重做、管理端改版都不在本轮）
- 不新增任何依赖：不加 UI 库、图标库、动画库、日期库、字体文件
- 不实现暗色模式、主题切换、字号切换
- 不碰后端：不改任何 Java 文件、不改 `init.sql`、不连数据库、不跑 SQL、不启动 Docker
- 不使用 `git diff` / `git log`；命令一律用 PowerShell 语法

---

## 三、Design Tokens

### 3.1 `src/styles/tokens.css` 只放变量

把现有的 reset 与 `body` 规则搬到 `base.css`。文件结构固定为下面顺序，注释分组不要删，方便后面查。

```css
:root {
  /* 1. 表面与墨色 */
  --paper: #f4f6f9;
  --surface: #ffffff;
  --surface-subtle: #f8fafc;
  --surface-sunken: #eef2f6;
  --aside: #111e2b;
  --aside-deep: #0a131c;
  --ink-1: #14202b;
  --ink-2: #3e4c59;
  --ink-3: #687683;
  --ink-4: #94a1ad;
  --line: #dfe5eb;
  --line-strong: #c5cfd8;
  --line-inverse: rgba(255, 255, 255, 0.12);
  --scrim: rgba(10, 19, 28, 0.45);

  /* 2. 品牌（只承担品牌与强调） */
  --brand: #1b3a57;
  --brand-hover: #142c43;
  --brand-active: #0f2233;
  --brand-ring: rgba(27, 58, 87, 0.14);
  --brand-on: #ffffff;
  --accent: #c18b4e;
  --accent-strong: #805321;
  --accent-soft: #f7efe4;
  --accent-ring: rgba(193, 139, 78, 0.24);

  /* 3. L1–L6 结论（与品牌色不得互相别名） */
  --verdict-l1-fg: #52606d;
  --verdict-l1-bg: #f1f4f6;
  --verdict-l1-border: #d8e0e6;
  --verdict-l2-fg: #b42318;
  --verdict-l2-bg: #fef3f2;
  --verdict-l2-border: #f3c7c2;
  --verdict-l3-fg: #276678;
  --verdict-l3-bg: #eef7fa;
  --verdict-l3-border: #bddde6;
  --verdict-l4-fg: #9a3412;
  --verdict-l4-bg: #fff4ed;
  --verdict-l4-border: #f0c9b6;
  --verdict-l5-fg: #6d597a;
  --verdict-l5-bg: #f6f2f8;
  --verdict-l5-border: #d9cadf;
  --verdict-l6-fg: #147d64;
  --verdict-l6-bg: #edf8f3;
  --verdict-l6-border: #bfe4d7;

  /* 4. 生命周期（表达日期状态，不表达判定结果） */
  --status-active-fg: #147d64;
  --status-active-bg: #edf8f3;
  --status-expiring-fg: #6b5c00;
  --status-expiring-bg: #fdf3b0;
  --status-expired-fg: #a13c2f;
  --status-expired-bg: #fbf0ed;
  --status-unknown-fg: #5f6b76;
  --status-unknown-bg: #f1f4f6;

  /* 5. 来源 */
  --source-rule-fg: #2f5f7f;
  --source-rule-bg: #eef4f8;
  --source-user-fg: #733a5e;
  --source-user-bg: #f7edf3;

  /* 6. 经济性红线（中性，不用红绿） */
  --redline-track: #e6ebef;
  --redline-fill: #52606d;
  --redline-threshold: #14202b;
  --redline-over-zone: #eceff1;

  /* 7. 表单与提示反馈 */
  --feedback-danger: #991b1b;
  --feedback-danger-bg: #fbeaea;
  --feedback-success: #0f6e57;
  --feedback-success-bg: #e8f5f0;

  /* 8. 字体 */
  --font-sans: 'PingFang SC', 'HarmonyOS Sans SC', 'Noto Sans SC', 'Microsoft YaHei',
    system-ui, -apple-system, 'Segoe UI', sans-serif;
  --font-mono: 'SFMono-Regular', Consolas, 'Liberation Mono', Menlo, monospace;

  --text-display: 56px;
  --leading-display: 64px;
  --text-h1: 36px;
  --leading-h1: 44px;
  --text-h2: 28px;
  --leading-h2: 36px;
  --text-h3: 22px;
  --leading-h3: 30px;
  --text-title: 18px;
  --leading-title: 28px;
  --text-body: 16px;
  --leading-body: 26px;
  --text-ui: 14px;
  --leading-ui: 22px;
  --text-sm: 13px;
  --leading-sm: 20px;
  --text-caption: 12px;
  --leading-caption: 18px;

  /* 9. 圆角 */
  --radius-xs: 4px;
  --radius-sm: 6px;
  --radius-md: 8px;
  --radius-lg: 12px;
  --radius-xl: 16px;
  --radius-pill: 999px;

  /* 10. 阴影：只服务层级 */
  --shadow-popover: 0 8px 24px -12px rgba(20, 32, 43, 0.18);
  --shadow-dialog: 0 24px 48px -20px rgba(20, 32, 43, 0.24);

  /* 11. 动效 */
  --motion-fast: 120ms;
  --motion-base: 180ms;
  --motion-slow: 240ms;
  --ease-standard: cubic-bezier(0.2, 0, 0, 1);

  /* 12. 布局与外壳 */
  --shell-sidebar: 232px;
  --shell-topbar: 64px;
  --content-max: 1280px;
  --landing-max: 1200px;
  --shell-border: rgba(255, 255, 255, 0.12);
  --shell-overlay: var(--scrim);
  --shell-group-text: rgba(255, 255, 255, 0.45);
  --shell-item-text: rgba(255, 255, 255, 0.72);
  --shell-item-text-hover: #ffffff;
  --shell-item-text-active: #ffffff;
  --shell-item-bg-hover: rgba(255, 255, 255, 0.06);
  --shell-item-bg-active: rgba(255, 255, 255, 0.09);
  --shell-link-text: rgba(255, 255, 255, 0.6);

  /* 13. 过渡别名：仅供尚未迁移的旧页面使用，T6 删除整段 */
  --ease: var(--ease-standard);
  --ease-spring: var(--ease-standard);
  --danger: var(--feedback-danger);
  --danger-bg: var(--feedback-danger-bg);
  --danger-ring: rgba(153, 27, 27, 0.12);
  --success: var(--feedback-success);
  --success-bg: var(--feedback-success-bg);
  --accent-hover: #a97a44;
  --accent-light: var(--accent-soft);
  --accent-glow: var(--accent-ring);
  --on-aside-1: #ffffff;
  --on-aside-2: rgba(255, 255, 255, 0.72);
  --on-aside-3: #94a1ad;
  --on-aside-meta: rgba(255, 255, 255, 0.45);
  --aside-divider: var(--line-inverse);
  --spinner-track: rgba(255, 255, 255, 0.3);
  --shadow-card: none;
  --shadow-card-elevated: var(--shadow-popover);
  --shadow-btn: none;
  --shadow-btn-hover: none;
}
```

### 3.2 三条硬规则

1. **新写的组件与页面只准用新令牌**（第 1–12 组），不得引用第 13 组过渡别名，更不准写裸色值。唯一例外：`BrandMark` / `AppIcon` 的 `stroke="currentColor"`。
2. **第 13 组是给旧页面续命用的**，`app.css` / `admin.css` / `verify.css` / `auth.css` 里还在引用 `--danger`、`--shadow-card`、`--on-aside-*` 等旧名。这一段不许删、不许改用途，只允许在 T6 整体移除。**别名的具体条目不靠人脑记，以 §8.1 第 8 条扫描结果为准**：旧代码引用到哪个旧名，这里就必须有哪个；下面列出的只是已确认的一批，扫描发现漏项要补进来。
3. **品牌色与结论色是两套**：`--accent*` 不得出现在 `--verdict-*`、`--status-*`、`--feedback-*`、`--redline-*` 的取值里，也不得写 `--verdict-l6-fg: var(--status-active-fg)` 这类跨组别名。

### 3.3 `src/styles/base.css`

新建，`main.ts` 里的引入顺序必须是：

```ts
import './styles/tokens.css'
import './styles/base.css'
import './styles/app.css'
import './styles/admin.css'
import './styles/verify.css'
```

`base.css` 内容清单（不要多做）：

- `*, *::before, *::after { box-sizing: border-box; }`
- `html { -webkit-text-size-adjust: 100%; }`
- `body`：`margin: 0`、`min-height: 100dvh`、`background: var(--paper)`、`color: var(--ink-1)`、`font-family/size/line-height` 取 `--font-sans` / `--text-ui` / `--leading-ui`、开启 `-webkit-font-smoothing` 与 `-moz-osx-font-smoothing`
- `#app { min-height: 100dvh; }`
- 标题与段落归零：`h1–h6, p, figure, blockquote, dl, dd { margin: 0; }`；`h1–h4 { font-weight: 500; }`
- 链接：`a { color: var(--brand); text-decoration: none; }`、`a:hover { text-decoration: underline; }`
- 焦点：`:focus-visible { outline: 2px solid var(--brand); outline-offset: 2px; }`；深色侧栏区域由外壳自身覆盖为 `--accent`
- `.sr-only`（视觉隐藏但读屏可读）
- `.tnum { font-variant-numeric: tabular-nums; }`
- `@media (prefers-reduced-motion: reduce)`：把 `animation-duration` / `transition-duration` 压到 `0.01ms`，`scroll-behavior: auto`

**不要**在这里重置 `ul/ol` 的 `list-style`、不要给 `img` 加 `display:block`、不要给 `svg` 加全局规则——旧页面会受影响。

---

## 四、基础组件

全部放 `src/components/base/`，全部 `<script setup lang="ts">` + `<style scoped>`。命名与已有组件保持 PascalCase，props 用 `defineProps<{...}>()` 类型写法。

| 文件 | 关键 props / 事件 | 必须做到 |
|---|---|---|
| `BrandMark.vue` | `size?: number = 24` | 见下方 SVG；`currentColor`；`aria-hidden="true"`；不重复品牌名 |
| `AppIcon.vue` | `name: IconName`、`size?: number = 18`、`title?: string` | 数据来自 `icons.ts`；有 `title` 时渲染 `<title>` 且 `role="img"`，否则 `aria-hidden="true"`；`viewBox="0 0 24 24"`、`fill="none"`、`stroke="currentColor"`、`stroke-width="1.5"`、圆角端点 |
| `AppButton.vue` | `variant?: 'primary'\|'secondary'\|'ghost'\|'danger'\|'link'`、`size?: 'sm'\|'md'\|'lg'`、`type`、`disabled`、`loading`、`block`、`iconOnly`；插槽 `default` / `icon` | 高度 32/40/48；`loading` 保留原文案 + 12px spinner + `aria-busy="true"` + 禁止重复提交；`iconOnly` 必须要求 `aria-label`（TS 上用注释约定即可，不引入运行时校验）；`link` 变体 hover 才出下划线 |
| `AppBadge.vue` | `kind: 'verdict'\|'status'\|'source'\|'neutral'`、`tone: string`（`l1..l6` / `active\|expiring\|expired\|unknown` / `rule\|user` / `neutral`）、`dot?: boolean`；插槽 `default` | 高 22px、字号 `--text-caption`、胶囊圆角；颜色只用对应组令牌；**必须同时有文字**，禁止纯色块 |
| `AppField.vue` | `label`、`forId`、`required?`、`optional?`、`hint?`、`error?`；插槽 `default` | 可见 `<label :for>`；必填/选填用文字不用红星；`error` 与 `hint` 同位替换；`aria-describedby` 指向 hint 或 error 的 id |
| `AppInput.vue` | `v-model`、`id`、`invalid?`、`disabled?`、`placeholder?`、`autocomplete?`、`inputmode?`、`maxlength?` | 高 44px；`--surface` 底 + `--line` 描边；focus 用 `--brand-ring` 3px 阴影；`invalid` 时描边 `--feedback-danger`；透传原生属性与事件 |
| `AppTextarea.vue` | 同上 + `rows? = 4` | 最小高 96px；可纵向拉伸，不可横向 |
| `AppSelect.vue` | `v-model`、`id`、`invalid?`、`placeholder?`、`options: {label,value}[]` | 原生 `<select>`，不自绘下拉；高 44px；右侧 chevron 用 `AppIcon` |
| `AppMenu.vue` | `v-model:open`、`items: {key,label,icon?,danger?,disabled?}[]`、`align?: 'start'\|'end'`；事件 `select`；插槽 `trigger` | 触发器透传 `aria-haspopup="menu"`、`aria-expanded`；打开后焦点进第一项；`↑/↓` 移动、`Enter/Space` 选中、`Esc` 关闭并还焦点；点外部关闭；`role="menu"` / `role="menuitem"` |
| `AppDialog.vue` | `v-model:open`、`title`、`description?`、`size?: 'sm'\|'md'\|'lg'`；插槽 `default` / `footer` | `role="dialog"` + `aria-modal="true"` + `aria-labelledby`；打开锁 body 滚动；焦点进第一个可操作元素；Tab 循环；Esc 关闭；关闭还焦点 |
| `AppDrawer.vue` | `v-model:open`、`title`、`side?: 'right' = 'right'`、`width?: 480`；插槽 `default` / `footer` | 与 Dialog 同一套焦点逻辑（抽到 `useFocusTrap`）；遮罩点击关闭；移动端全宽；底部操作区固定 |
| `AppSkeleton.vue` | `variant?: 'text'\|'block'\|'row'`、`count?: 1`、`height?` | 底色 `--surface-sunken`，**不做 shimmer / 流光动画**；`aria-hidden="true"` + 一个 `.sr-only` 的「正在加载」；不要自带 300ms 延迟（延迟由使用方控制） |
| `AppState.vue` | `variant: 'empty'\|'error'`、`title`、`description?`；插槽 `icon` / `action` | 错误态必须能放「重试」；不使用插画；文案由调用方传入，组件内不写死业务文案 |
| `AppPagination.vue` | `page`、`pageSize`、`total`；事件 `update:page` | 文案「共 X 条 · 第 Y / Z 页」；上一页/下一页按钮带 `aria-label`；首末页禁用态；页码窗口最多 5 个 |

补充约定：

- 弹层遮罩统一 `background: var(--scrim)`；Dialog 用 `--shadow-dialog`、Menu / Toast 用 `--shadow-popover`。
- 本目录下**任何文件都不准出现字面颜色**（`#`、`rgb()`、`rgba()`）。需要新颜色时先回到 `tokens.css` 加令牌，再来用；`currentColor` 不算。
- 所有组件默认 `inherit` 字号，不自设 `font-family`（继承 `body` 的 `--font-sans`）。

### 4.1 `icons.ts` 初始图标集

只注册下面这些，缺的后面任务卡再加，**不要一次抄一整套图标库**：

`inventory`、`verify`、`history`、`rules`、`channel`、`menu`、`close`、`chevron-down`、`chevron-right`、`chevron-left`、`check`、`alert`、`info`、`logout`、`plus`、`search`、`external`、`calendar`、`wallet`、`user`

类型导出 `export type IconName = keyof typeof icons`。

### 4.2 `BrandMark.vue` 的图形

固定用这个（24×24，1.5 线宽，`currentColor`），不要另画盾牌、魔法棒、字母标：

```html
<svg :width="size" :height="size" viewBox="0 0 24 24" fill="none"
     stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"
     aria-hidden="true">
  <path d="M4 6.75V19a2.25 2.25 0 0 0 2.25 2.25H17" />
  <rect x="7.75" y="2.75" width="11.5" height="15" rx="2" />
  <path d="M10.75 10.5l2 2 4-4" />
</svg>
```

### 4.3 `useToast.ts`

- 模块级单例（`reactive` 数组或单值即可），导出 `useToast()` 返回 `{ show, success, error, dismiss }`
- 同一时刻**最多显示一条**，新消息替换旧消息
- `success` 4 秒自动消失；`error` 不自动消失，必须手动关闭
- 挂载点：`App.vue` 里加一个 `<AppToast />`（新建 `components/base/AppToast.vue`），不要在每个页面重复挂
- `role`：成功 `status`，失败 `alert`；不抢焦点；`pointer-events` 只作用于自身
- 这是**新增**的提示通道，旧 `AppNotice.vue` 不动

### 4.4 `useFocusTrap.ts`

输入一个 `Ref<HTMLElement | null>` 与 `Ref<boolean>`，负责：记录触发元素、打开时聚焦容器内第一个可聚焦元素、Tab/Shift+Tab 循环、关闭时还焦点。Dialog 与 Drawer 共用，**不要写两份**。

---

## 五、App Shell（重写 `AppLayout.vue`）

**契约不变**：仍然是 `<AppLayout><页面内容 /></AppLayout>` 的默认插槽用法，10 个页面一行都不用改。`AppLayout` 不接收 props、不读路由参数。

深色侧栏的令牌出处是 `DESIGN.md` §3.8，对应 §3.1 第 12 组 `--shell-*`；本组只服务侧栏与遮罩，浅色区不要引用。

### 5.1 结构

```
<aside class="shell-aside">   品牌行 + 导航 + 底部留白
<div class="shell-main">
  <header class="shell-topbar">  面包屑 + 用户菜单
  <main id="main" class="shell-content" tabindex="-1">  <slot />
```

- 外壳整体 `display:flex; min-height:100dvh; background:var(--paper)`
- 侧栏：宽 `var(--shell-sidebar)`（232px），`background: var(--aside)`，`position: sticky; top:0; height:100dvh`，纵向 flex，**不铺渐变**
- 品牌行：高 64px，左右 20px，`BrandMark`（20px，`--accent`）+ `BRAND_NAME`（14px / 500 / `--shell-item-text-active`），底部 1px `--shell-border`
- 导航区：`padding: 12px`；分组标题 12px、`--shell-group-text`、左右 12px、上 16 下 8
- 导航项：高 40px、圆角 `--radius-md`、左右 12px、图标 18px、间距 10px、文字 `--shell-item-text`
  - hover：底色 `--shell-item-bg-hover`、文字 `--shell-item-text-hover`
  - 当前项：底色 `--shell-item-bg-active`、文字 `--shell-item-text-active`、左侧 3px `--accent` 竖条（用 `::before` 画，不要多包一层 div）
  - 焦点环改为 `--accent`（深色底上 `--brand` 不可见）
- 主区：`flex:1; min-width:0; display:flex; flex-direction:column`
- 顶栏：高 `var(--shell-topbar)`（64px）、白底、底部 1px `--line`、`position:sticky; top:0; z-index:20`、左右 24px
- 内容区：`padding:32px`、`max-width: var(--content-max)`、`width:100%`、`margin:0 auto`
- **侧栏底部不再放用户信息**，用户菜单移到顶栏右侧；原来的 `.app-sidebar-footer` 整个删掉
- **本组件内不得出现任何字面颜色**（`#`、`rgb()`、`rgba()` 都不行，`currentColor` 除外），深色侧栏全部走第 12 组 `--shell-*` 令牌；浅色区走 `--surface` / `--line` / `--ink-*`

### 5.2 导航项

消费者（`role !== 'ADMIN'`）：

| 文案 | 路径 | 图标 | 激活判断 |
|---|---|---|---|
| 我的物品 | `/assets` | `inventory` | `route.path.startsWith('/assets')` |
| 保修核验 | `/verify` | `verify` | `route.path.startsWith('/verify') && !route.path.startsWith('/verify/records')` |
| 核验记录 | `/verify/records` | `history` | `route.path.startsWith('/verify/records')` |

管理员（`role === 'ADMIN'`）：

| 分组 | 文案 | 路径 | 图标 |
|---|---|---|---|
| 管理 | 保修规则 | `/admin/rules` | `rules` |
| 管理 | 官方渠道 | `/admin/channels` | `channel` |

分组标题用「管理」「我的物品」两个中文词组，不要用「管理中心 / 消费品视角」这类旧文案，也不要新造。

管理员侧栏底部保留一条文字链接「查看消费者端 → `/assets`」，`13px`、`--shell-link-text`，不放进主任务列表。

### 5.3 顶栏

- 左：面包屑。第一级按角色：消费者「工作台」→ `/assets`，管理员「管理」→ `/admin/rules`；分隔符 `/`（`--ink-4`）；当前级取 `route.meta.title`，`--ink-1`、13px
- 右：`AppMenu`，触发器是「28px 圆形头像（显示名首字）+ 显示名 + chevron-down」，整体高 36px
- 菜单项只有两项：不可点的账号行（显示 `userAccount`，小字，`disabled`）+ 分隔线 + 「退出登录」（`danger`，图标 `logout`）
- 退出登录沿用现有逻辑：`await userStore.logout()` → `router.push('/login')`，**不要改 store，不要改 request.ts**
- 不要出现「账号设置」「偏好」「帮助」等没有页面的入口

### 5.4 移动端（`< 960px`）

- 侧栏变成抽屉：`position: fixed; transform: translateX(-100%)`，加 `.is-open` 后 `translateX(0)`，过渡用 `--motion-base` + `--ease-standard`
- 遮罩：`background: var(--shell-overlay)`，`z-index` 侧栏 100 / 遮罩 90
- 触发按钮在顶栏左侧，40×40，`aria-label="打开导航"`、`aria-expanded`、`aria-controls="shell-nav"`
- 侧栏内右上角有关闭按钮（44×44，`aria-label="关闭导航"`）
- 打开时锁 body 滚动；`Esc` 关闭；焦点进侧栏并循环；关闭后还焦点到触发按钮
- 路由跳转后自动关闭（`router.afterEach` 或监听 `route.fullPath` 均可，别用 `setTimeout`）

### 5.5 保留的现有行为

- 挂载时若 `!userStore.user` 才调 `fetchMe()`，失败不额外处理（401 由 `request.ts` 处理）；**不要把它改成每次路由跳转都请求**
- 不要新增全局 loading 遮罩

---

## 六、路由与 404

### 6.1 兜底路由

把现在的 `{ path: '/:pathMatch(.*)*', redirect: '/assets' }` 换成：

```ts
{
  path: '/:pathMatch(.*)*',
  name: 'not-found',
  component: () => import('@/views/NotFoundView.vue'),
  meta: { title: '页面不存在' },
}
```

**不加 `requiresAuth`。**

### 6.2 守卫顺序（照抄 §7.10，不许调换）

```ts
router.beforeEach(async (to) => {
  const loggedIn = isLoggedIn()

  // 1) 未登录访问 /admin/** —— 先要求登录，避免用 404 探测管理端路径
  if (!loggedIn && (to.path === '/admin' || to.path.startsWith('/admin/'))) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }

  // 2) 其它需要登录的页面（现状保留）
  if (to.meta.requiresAuth && !loggedIn) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }

  // 3) 管理员校验（现状保留，判定条件与跳转目标都不许改）
  if (to.meta.requiresAdmin) {
    const userStore = useUserStore()
    if (!userStore.user && isLoggedIn()) {
      try {
        await userStore.fetchMe()
      } catch {
        return { name: 'login', query: { redirect: to.fullPath } }
      }
    }
    if (userStore.user?.role !== 'ADMIN') {
      console.warn('权限不足：该页面仅管理员可访问')
      return { path: '/assets' }
    }
  }

  return true
})
```

- 未匹配路径（除 `/admin/**` 外）直接渲染 404，**不再跳 `/assets`**
- **`/` 本轮不动**，仍 `redirect: '/assets'`。Landing 由 T2 接管；因此 T1 阶段未登录点 404 的「回首页」会落到登录页，这是预期，不要顺手改

### 6.3 标题

```ts
router.afterEach((to) => {
  const t = to.meta.title
  document.title = t ? `${t} · ${BRAND_NAME}` : BRAND_NAME
})
```

不要让各页面自己写 `document.title`。

### 6.4 `NotFoundView.vue`

- 独立的整页布局，**不套 `AppLayout`**，不请求任何接口
- 结构：顶部小号 `BrandMark` + `BRAND_NAME`（链接回 `/`）→ 居中区块：`404`（`--text-display` / `--font-mono` 可选 / `--ink-4`）→ 标题「这个归档页不存在，或已经移动。」→ 一句说明「检查地址是否拼错，或从下面的入口重新开始。」→ 按钮组
- 主按钮：已登录管理员 → `/admin/rules`；已登录消费者 → `/assets`；未登录 → `/`
- 次按钮：「返回上一页」，`history.length > 1 ? router.back() : router.push('/')`
- 只读 `useUserStore().user` 判断角色，不触发请求
- 不要插画、不要漂浮动画、不要故障机器人、不要堆栈信息
- 375px 下按钮纵向排列、内容不裁切

---

## 七、执行顺序（每段结束停下汇报，构建通过再继续）

| 段 | 内容 | 出口条件 |
|---|---|---|
| A | `brand.ts` + 重写 `tokens.css` + 新建 `base.css` + `main.ts` 引入顺序 + `index.html` 标题 | `npm run build` 通过；9 个旧页面各截 1 张图，无「颜色丢失 / 文字不可见 / 元素错位」 |
| B | `components/base/` 的 15 个组件 + 2 个 composable + `App.vue` 挂 `<AppToast />` | `npm run build` + `npm run lint` 通过；不接入任何旧页面 |
| C | 重写 `AppLayout.vue`（含移动端抽屉、用户菜单） | 登录后 10 个旧页面都能正常显示；侧栏导航可切换；退出登录可用 |
| D | `router/index.ts` 兜底与守卫 + `NotFoundView.vue` | §8.3 的 6 条路由用例逐条记录 |
| E | 回归 + 四宽度截图 + 汇报 | §八 全部打勾 |

每段结束只汇报本段结果，不要一口气全做完再报。

---

## 八、验收标准

### 8.1 构建与静态检查

1. `npm run build` 通过（含 `vue-tsc`）
2. `npm run lint` 通过
3. `Select-String -Path src -Pattern 'P4' -Recurse` 结果为 0
4. `Select-String -Path src -Pattern 'alert\(' -Recurse` 结果为 0
5. 裸色值检查：`src/components/base/**`、`src/components/AppLayout.vue`、`src/views/NotFoundView.vue` 内不得出现 `#` 开头的颜色字面量与 `rgb(`/`rgba(`，`currentColor` 除外
6. `src/components/base/**` 内不得出现 `var(--danger`、`var(--success`、`var(--shadow-card`、`var(--on-aside`、`var(--ease)`（过渡别名只给旧页面用）
7. 依赖数量不变：`package.json` 的 `dependencies` 与 `devDependencies` 无新增
8. **令牌引用完整性：未定义数为 0。** 不靠人眼数别名，用下面这段命令核对，并把结果写进段 A 的出口证据（已定义数 / 被引用数 / 未定义数各一行）：

```powershell
$defined = Select-String -Path src\styles\tokens.css -Pattern '(--[a-z0-9-]+)\s*:' -AllMatches |
  ForEach-Object { $_.Matches } | ForEach-Object { $_.Groups[1].Value } | Sort-Object -Unique
$used = Get-ChildItem src -Recurse -File |
  Where-Object { $_.Extension -in '.css', '.vue' } |
  Select-String -Pattern 'var\(\s*(--[a-z0-9-]+)' -AllMatches |
  ForEach-Object { $_.Matches } | ForEach-Object { $_.Groups[1].Value } | Sort-Object -Unique
Write-Output ("defined=" + $defined.Count + " used=" + $used.Count)
Compare-Object $defined $used | Where-Object SideIndicator -eq '=>' | Select-Object -ExpandProperty InputObject
```

- 扫描范围必须覆盖 `app.css` / `admin.css` / `verify.css` / `auth.css` 与全部 `.vue`，用来证明第 13 组过渡别名没有漏项；**不预设别名的数量**，以命令输出为准
- 最后一条命令输出为空即通过；若逐行列出变量名，说明旧页面引用了未定义令牌，必须补进第 13 组后重跑
- 汇报里贴「已定义 N 个 / 被引用 M 个 / 未定义 0 个」，不要写「大约」「应该都覆盖了」

### 8.2 视觉与交互

9. 令牌抽查：devtools 里确认 `--status-expiring-fg` 为 `#6b5c00`、`--source-user-fg` 为 `#733a5e`、`--feedback-danger` 为 `#991b1b`
10. 「即将到期」徽标与品牌琥珀并排截图各 1 张（可临时写一个 demo 区块，截完删除），肉眼可分
11. 外壳在 375 / 768 / 1024 / 1440 四档截图：无横向滚动、侧栏抽屉在 375 正常开合、内容不压顶栏
12. 键盘走查：Tab 顺序合理、焦点环可见（深色侧栏为琥珀色）、用户菜单可用方向键操作、`Esc` 关闭菜单与抽屉、抽屉关闭后焦点回到触发按钮
13. 200% 缩放与 320px 宽度下，外壳不出现内容裁切
14. 旧页面回归：`/assets`、`/assets/new`、`/assets/:id`、`/verify`、`/verify/records`、`/admin/rules`、`/admin/channels`、`/login`、`/register` 全部能打开，且没有因为令牌替换出现空白、黑块、不可读文字

### 8.3 路由用例（逐条记录）

| # | 操作 | 预期 |
|---|---|---|
| 1 | 未登录访问 `/admin/rules` | 跳 `/login?redirect=/admin/rules` |
| 2 | 未登录访问 `/admin/not-exist` | 跳登录页，`redirect=/admin/not-exist`（不是 404） |
| 3 | 未登录访问 `/not-exist` | 直接显示 404 页，不跳登录 |
| 4 | 登录后访问 `/not-exist` | 显示 404 页，不跳 `/assets` |
| 5 | 消费者登录后访问 `/admin/rules` | 回 `/assets`（现状保留） |
| 6 | 404 页主按钮 | 管理员去 `/admin/rules`、消费者去 `/assets`、未登录去 `/` |

### 8.4 汇报时附

- A–E 每段的出口证据（命令输出摘要 + 截图路径）
- 令牌扫描结果：已定义 N 个 / 被引用 M 个 / 未定义 0 个（附命令输出）
- 6 条路由用例结果表
- 未完成项或与 `DESIGN.md` 的偏差（有就写，没有写「无」）
- 如缺少截图，逐项写明「缺什么 + 为什么 + 需人工验收」

---

## 九、绝对禁止

- 改任何后端文件、`init.sql`、`RULES.md`、`AGENTS.md`、`DESIGN.md`
- 执行 DDL / DML、清库、连生产库、启动 Docker
- 使用 `git diff`、`git log`
- 引入 UI 库、图标库、动画库、日期库、Web Font
- 改 `src/api/**`、`src/stores/user.ts`、`src/api/request.ts`（尤其 401 清令牌与跳转）
- 改 12 个页面视图的任何一行（本轮只允许它们因为令牌与外壳变化而跟着变样）
- 删除 `app.css` / `admin.css` / `verify.css` / `auth.css` 或任何旧组件
- 用 emoji 当图标；用 `alert()` / `confirm()`
- 把品牌名写进任何组件模板（只能从 `brand.ts` 取）
- 用 `--accent*` 表达 L1–L6、生命周期、表单反馈、红线
- 为了让颜色「好看」而调整 `DESIGN.md` 里的色值——色值已经过对比度与同色异义检查

---

## 十、交付汇报格式

```
T1-01 交付

A 令牌与全局样式：<做了什么> / 证据：<命令输出摘要 + 截图路径>
   令牌引用：已定义 N 个 / 被引用 M 个 / 未定义 0 个
B 基础组件：<15 个组件清单，逐个标 完成/未完成>
C App Shell：<侧栏、顶栏、抽屉、用户菜单>
D 路由与 404：<6 条用例结果表>
E 回归：<旧页面回归结果 + 四宽度截图路径>

构建：npm run build <通过/失败>；npm run lint <通过/失败>
与 DESIGN.md 的偏差：<逐条列，没有写「无」>
遗留问题：<逐条列>
```

两条汇报纪律：

1. 不要贴大段代码，只写**改动说明**（哪个文件、改了什么、为什么）与文件清单；模板、样式、命令输出摘要可以贴片段。
2. **截图与命令输出必须真实存在。** 如因环境限制无法截图（后端未启动、没有管理员账号、浏览器不可用等），写「未截图 + 原因 + 需要人工验收的具体项」，由人工验收补；**不得虚构截图路径、不得复用旧图、不得把上一轮的图当本轮证据。** 同理，没跑过的命令不许写「通过」。
