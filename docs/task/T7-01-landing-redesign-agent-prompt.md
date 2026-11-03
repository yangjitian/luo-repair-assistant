# T7-01 Landing 首页视觉升级（参照 Attio / incident.io / Wix）

> 执行角色：Coding Agent（前端开发）
> 交付物：`/` Landing 单页的全面视觉升级 + `DESIGN.md` 同步 + 截图证据 + 一次 git 提交
> 前置阅读（必须全部读完再动手）：
> 1. `DESIGN.md` §0、§2、§3、§4、§5、§6.1、§6.3、§7.1、§7.2、§10、§11、§12
> 2. `docs/research/landing-references/README.md`（三站截图分析，含可借鉴与禁止借鉴清单）
> 3. `docs/research/landing-references/` 下 6 张参考截图（`attio-hero` / `incident-hero` / `wix-hero` 优先）
> 4. `frontend/src/views/LandingView.vue` 与 `frontend/src/components/landing/` 全部 10 个组件
> 5. `frontend/src/components/base/AppButton.vue`、`AppIcon.vue`、`BrandMark.vue`、`styles/tokens.css`、`styles/base.css`
> 6. `backend/RULES.md` §1（功能白名单，本卡不新增任何功能）

### 0.1 开工前的人类确认（Coding Agent 先检查这一节）

- [x] D1–D5 全部同意（2026-11-03 23:59 人类确认）
- [x] §七 新增文案认可，并授权决策 Agent 终审润色（同上）；**本卡文案为终审版，开发不得再改写、增删或"优化"**
- [x] 允许本次同步修改 `DESIGN.md`（同上）

三项均已确认，**可直接开工，无需再向人类索取授权**。若执行中发现规格自相矛盾或缺失，按「不扩范围、不改业务、不加依赖」的最保守方案处理，并写进交付汇报的「遗留与建议」；**不要停工等待确认，本任务为一次交付**。

---

## 一、目标与判断标准

现在的 Landing 是「左文右小卡 Hero + 8 个同质化信息段」，每段都是 `96px padding + 1px 顶线`，视觉上没有重点、没有节奏，看起来像文档而不是产品首页。

本次要改成参考站的产品首页气质，判断标准只有三条：

1. **首屏有冲击力**：居中超大标题 + 居中双 CTA + 下方占据视觉重心的大型产品界面（浏览器窗），而不是右侧一张 500px 小卡片。
2. **段落有节奏**：白底 / 浅色容器 / 深品牌底交替；有大数字带、有大字号列表、有整段产品视觉，不再是 8 段一模一样的「标题 + 正文 + 卡片」。
3. **信息仍然真实**：不出现任何虚构用户量、客户 Logo、好评、媒体报道、认证标识。所有数字必须是系统真实参数，所有界面必须是静态 DOM 并带「示例」标记。

只改 Landing 与其专用样式，**不动任何业务页面、业务组件、接口、路由逻辑**。

---

## 二、§0 设计变更授权（本卡同时更新 DESIGN.md）

以下 5 项变更是本次需求的必要前提，已由人类在需求中授权（「首页效果要和这三个网站类似」）。**开工第一步就是把这些变更写进 `DESIGN.md` 与 `tokens.css`**，并在交付汇报中单独列出供人类复核。

| # | 变更 | 改法 |
|---|---|---|
| D1 | Hero 标题从 56/64 升到 64/72，字重从 700 改为 600 | `tokens.css` 新增 `--text-hero` / `--leading-hero`；`DESIGN.md` §3.5 表格加一行「`--text-hero` 64/72，仅 Landing Hero 桌面，weight 600」；移动端仍 ≤36px |
| D2 | 按钮允许胶囊形，仅限 Landing | `AppButton` 新增可选 prop `shape?: 'default' \| 'pill'`，默认 `default`；`DESIGN.md` §3.6 `--radius-pill` 用途改为「状态徽标；Landing 营销区按钮（`shape="pill"`）」；§6.1 补一句「业务页面按钮一律 8px，不得使用 pill」 |
| D3 | Hero 允许一层静态、极淡的品牌色径向渐变 | 新增 `--landing-hero-glow`（见 §六）；`DESIGN.md` §3.7 允许清单补「Landing Hero 背景静态渐变，无动画、无 blur 滤镜、无位移」；§10「不借鉴紫蓝渐变」含义不变——本渐变用自身 `--brand`，透明度 ≤0.07 |
| D4 | Landing 段落标题允许 40/48，能力列表项允许 32/40 | 新增 `--text-section` / `--leading-section` / `--text-feature-item` / `--leading-feature-item` / `--text-metric` / `--leading-metric`；`DESIGN.md` §3.5 注明「仅 Landing，其他页面标题仍用 `--text-h1/h2/h3`」 |
| D5 | 收尾 CTA 允许 `--brand` 深底整段 | `DESIGN.md` §7.1「收尾 CTA」补「可用 `--brand` 整段深底，标题用 `--brand-on`，按钮用 `variant="secondary"`，不得引入 `--shell-*` 令牌」 |

同步修改 `DESIGN.md` §7.1 的「结构顺序固定为」清单，替换为本卡 §三 的新顺序；§7.1 Hero 小节替换为本卡 §4.2 / §4.3 的规格（原文的「左侧主张 / 右侧真实界面 HTML 还原」不再适用，但**「示例标记、静态 DOM、禁止挂载真实业务组件」三条原文保留**）。

---

## 三、新页面结构（12 段，顺序固定）

| 顺序 | 段落 | 组件 | 底色 |
|---|---|---|---|
| 1 | 顶部导航 | `LandingNav`（改） | 透明 → 滚动后 `--surface` |
| 2 | Hero 居中文案 | `LandingView` 内联（改） | `--paper` + `--landing-hero-glow` |
| 3 | Hero 产品主视觉 | `LandingHeroShowcase`（新） | `--surface-subtle` 浅色容器 |
| 4 | 真实参数带 | `LandingFacts`（新） | `--paper` |
| 5 | 支持品类带 | `LandingCategories`（新） | `--paper`，上下 1px `--line` |
| 6 | 痛点场景 | `LandingProblems`（改版式） | `--surface` |
| 7 | 三步流程 | `LandingFlow`（改版式） | `--paper` |
| 8 | 核心能力（大字号手风琴 + sticky 视觉） | `LandingFeatures`（重构） | `--surface` |
| 9 | 规则透明 | `LandingRules`（改版式） | `--paper` |
| 10 | 数据与隐私 | `LandingPrivacy`（改版式） | `--surface` |
| 11 | 常见问题 | `LandingFaq`（改版式） | `--paper` |
| 12 | 收尾 CTA + 页脚 | `LandingCta`（改）+ `LandingFooter`（改） | CTA `--brand`；页脚 `--paper` |

锚点 id 保持 `features` / `flow` / `rules` / `faq` 不变（导航与其他页面可能引用）；新增 `categories` 锚点可选，不新增导航项。

---

## 四、文件清单与基线纪律

### 4.0 基线（开工第一条命令）

在 `frontend/` 下对 `src` 全量计算 SHA256，写入 `docs/task/T7-01-baseline.sha256`，格式 `<hash>  src/...`。收工再算一次写入 `T7-01-final.sha256`，逐文件比对，**未列入下面清单的文件哈希必须完全一致**。本机 Git Bash 的 PATH 会在启动时丢失，每条命令开头先：

```bash
export PATH="/c/Users/Asus/.workbuddy/binaries/PortableGit/versions/1.2.0/usr/bin:/c/Users/Asus/.workbuddy/binaries/PortableGit/versions/1.2.0/bin:/c/Windows/System32:$PATH"
```

### 4.1 ADD（3 个新组件 + 1 个静态文案数据文件）

| 文件 | 作用 |
|---|---|
| `src/components/landing/LandingHeroShowcase.vue` | 浏览器窗 + 窗内静态界面（复用 `LandingHeroPreview`） |
| `src/components/landing/LandingFacts.vue` | 4 项真实参数带 |
| `src/components/landing/LandingCategories.vue` | 8 个支持品类文字带 |
| `src/config/landing.ts` | 集中存放 Landing 全部静态文案（事实带、品类、痛点、流程、能力、规则、隐私、FAQ），组件只负责渲染。**文案必须逐字使用 §九** |

### 4.2 MOD

- `src/views/LandingView.vue`：结构重排为 §三；Hero 改为居中；删除旧的双栏 grid 与 `fade-up` 以外的多余样式
- `src/components/landing/LandingNav.vue`：主按钮改 `shape="pill"`；锚点顺序与新结构对齐；其余行为不变
- `src/components/landing/LandingFeatures.vue`：重构为「左 sticky 视觉 + 右大字号手风琴」
- `src/components/landing/LandingProblems.vue`、`LandingFlow.vue`、`LandingRules.vue`、`LandingPrivacy.vue`、`LandingFaq.vue`：统一新版式（见 §4.6 起的逐段规格），**业务文案内容不变，只改版式与容器**
- `src/components/landing/LandingCta.vue`：深品牌底整段
- `src/components/landing/LandingFooter.vue`：三列 + 底行
- `src/components/landing/LandingHeroPreview.vue`：保留并作为 Showcase 窗内右侧内容；如确需微调间距，逐条写进汇报
- `src/components/base/AppButton.vue`：新增 `shape` prop（§五）
- `src/styles/tokens.css`：新增 §六 的令牌，集中放在文件末尾新一节 `/* 13. Landing 展示专用（T7-01） */`
- `src/config/brand.ts`：**不改**
- `DESIGN.md`：按 §0 同步

### 4.3 DEL

无。`LandingHeroPreview.vue` 必须被复用，不允许变成死代码。

---

## 五、AppButton 的 shape prop（唯一改动的基础组件）

```ts
shape?: 'default' | 'pill'   // 默认 'default'
```

- 三个分支（`<a>` / `<RouterLink>` / `<button>`）的 `:class` 都要加 `'is-pill': shape === 'pill'`。
- 样式只加一条：`.app-button.is-pill { border-radius: var(--radius-pill); }`，并保证它覆盖 `.size-sm` 的 `--radius-sm`（把 `.is-pill` 规则写在 size 规则之后，或提高选择器优先级为 `.app-button.is-pill`）。
- 不改任何 variant 配色、高度、字号、焦点环。
- **只有 `src/components/landing/**` 与 `LandingView.vue` 允许传 `shape="pill"`**。验收时 `grep -rn 'shape="pill"' src` 命中只允许出现在这些路径。

---

## 六、新增设计令牌（逐字写入 tokens.css）

```css
/* 13. Landing 展示专用（T7-01） */
--text-hero: 64px;
--leading-hero: 72px;
--text-section: 40px;
--leading-section: 48px;
--text-metric: 40px;
--leading-metric: 48px;
--text-feature-item: 32px;
--leading-feature-item: 40px;
--landing-hero-glow: radial-gradient(65% 55% at 50% 0%, rgba(27, 58, 87, 0.07), rgba(27, 58, 87, 0) 100%);
--landing-stage-max: 960px;
--landing-stage-height: 520px;
```

说明：
- `--landing-hero-glow` 是背景图，不是颜色；只允许用在 `.landing-hero` 的 `background-image`，且不得叠加动画、`filter: blur()` 或第二层彩色渐变。
- `--landing-stage-height` 只用于桌面裁切产品视觉下缘；768px 及以下改为 `auto`（不裁切）。
- 除此之外**不得再新增任何令牌**。缺什么先在现有令牌里找，找不到就写进汇报问，不要自己造。

---

## 七、逐段规格

### 7.1 导航 `LandingNav`

- 高度 72px 不变；首次加载透明，滚动 >24px 后 `--surface` 底 + 1px `--line` 底边，**不加 `backdrop-filter`**。
- 左 `BrandMark` + `BRAND_NAME`；中 `功能`(`#features`) / `流程`(`#flow`) / `规则`(`#rules`) / `常见问题`(`#faq`)；右：未登录「登录」`variant="secondary"` + 「注册账号」`variant="primary" shape="pill"`；已登录「进入控制台」`shape="pill"`。
- 移动端行为不变（收锚点、留品牌与主 CTA、无障碍菜单按钮）。

### 7.2 Hero 居中文案（`LandingView` 内）

```
padding: 96px 24px 64px        /* 桌面 */
background-color: var(--paper)
background-image: var(--landing-hero-glow)
text-align: center
```

内部容器 `max-width: 880px; margin: 0 auto; display: flex; flex-direction: column; align-items: center; gap: 24px`

| 元素 | 规格 | 文案 |
|---|---|---|
| eyebrow | `--text-sm` / `--ink-3`，字距 `0.04em`，上下各 8px 的 1px `--line` 短横线装饰可选（不加也可） | `个人消费品 · 保修识别与维修决策` |
| `<h1>` | `--text-hero` / `--leading-hero`，weight 600，`--ink-1`，`letter-spacing: -0.01em`，两行，第二行用 `<span class="hero-line">` 包裹以便桌面强制换行 | 第一行 `先确认保修，`<br>第二行 `再决定修还是换。` |
| 副标题 | `--text-body` / `--leading-body`，`--ink-2`，`max-width: 620px` | `把购买日期、部件保修、适用规则和官方维修价放在一处。每条结论都附判定依据和来源。` |
| CTA 行 | 两按钮并排，`gap: 16px`，`size="lg"` | 主：`注册账号` → `to="/register"` `variant="primary" shape="pill"`；次：`查看核验流程` → `href="#flow"` `variant="secondary" shape="pill"` |
| CTA 下小字 | `--text-sm` / `--ink-3` | `邮箱即可注册。结论为初步参考，不等同于品牌官方认定。` |

响应式：
- `< 1280px`：`--text-hero` 降为 56/64（媒体查询内直接写字号数值会违反裸值禁令？**字号数值不是颜色，可以直接写**，但优先引用 `--text-display` / `--leading-display`）。
- `< 1024px`：Hero `padding: 64px 20px 48px`；`<h1>` 用 `--text-h1` / `--leading-h1`；两行改为自然换行（`.hero-line { display: inline }`）。
- `< 640px`：CTA 行改纵向、按钮 `block` 全宽；`padding: 48px 16px 40px`。

### 7.3 Hero 产品主视觉 `LandingHeroShowcase`

这是首屏的视觉重心，**必须做成"界面"，不是"卡片"**。

外层 stage：
```css
.hero-stage {
  max-width: var(--landing-max);
  margin: 0 auto;
  padding: 48px 48px 0;          /* 底部 0，让窗体贴下缘 */
  background-color: var(--surface-subtle);
  border: 1px solid var(--line);
  border-bottom: none;
  border-radius: var(--radius-xl) var(--radius-xl) 0 0;
  max-height: var(--landing-stage-height);
  overflow: hidden;               /* 下缘裁切，营造 fold */
}
```
stage 在 Hero section 内、文案之后，`margin-top: 64px`。

浏览器窗：
- 宽 `min(100%, var(--landing-stage-max))`，居中；`--surface` 底；`1px solid var(--line)`；`border-radius: var(--radius-lg) var(--radius-lg) 0 0`；阴影**只允许** `0 -1px 0 0 var(--line)` 或无阴影，禁止彩色阴影与大投影。
- 窗框高 40px，flex 居中：
  - 左：3 个 8px 圆点，`background: var(--line-strong)`，`gap: 6px`，`aria-hidden="true"`（**不用红黄绿**）
  - 中：地址条，`--text-caption` / `--ink-4`，文本 `app.local/assets`，`--surface-subtle` 底，`--radius-xs`，`padding: 2px 12px`
  - 右：`示例` 标记，`--text-caption` / `--ink-3`
- 窗体内容 `display: grid; grid-template-columns: 220px 1fr; gap: 0; min-height: 360px`：
  - 左列：静态物品列表，右 1px `--line` 分隔。三行，每行 `padding: 14px 16px`，上行物品名 `--text-ui` weight 500，下行品类 `--text-caption` `--ink-3`。第一行为选中态：`background: var(--surface-subtle)` + 左 2px `--brand` 竖条。
  - 右列：`padding: 24px`，内嵌 `<LandingHeroPreview density="compact" />`。

整个 Showcase 根元素：
```
role="img"
aria-label="产品界面静态示例：左侧物品列表，右侧某品牌手机的 L6 初步符合结论与部件到期日"
```
内部容器 `aria-hidden="true"`，根元素 `pointer-events: none; user-select: none`，**内部不得出现任何可聚焦元素**（无 button、无 a、无 input、无 tabindex≥0）。
不得 import 任何会发请求或读 store 的组件（`VerifyResultCard` / `RepairDecisionPanel` / `WarrantyTimeline` 等一律禁止）。

响应式：
- `< 1024px`：stage `padding: 32px 24px 0`，`max-height: none`（不裁切）；窗体 `grid-template-columns: 180px 1fr`。
- `< 768px`：左列隐藏（`display: none`），右列 `padding: 16px`；stage `padding: 24px 16px 0`；窗框地址条可省略只留三点与「示例」。

### 7.4 真实参数带 `LandingFacts`

- 布局：四列 grid，`max-width: var(--landing-max)` 居中，`padding: 64px 24px`；列间用 1px `--line` 竖分隔（第一列无左线）。
- 每项：数字 + 标签，居中或左对齐（桌面左对齐更克制，选左对齐）。
  - 数字：`--text-metric` / `--leading-metric`，weight 600，`--brand`，`tnum`
  - 标签：`--text-sm` / `--ink-2`，数字下方 8px
- 内容（全部为系统真实参数，**禁止改成用户量、覆盖率、准确率**）：

| 数字 | 标签 |
|---|---|
| `6` | `级核验结论，L1–L6 逐级可追溯` |
| `8` | `类支持物品，从手机到家用电器` |
| `3` | `步完成一次核验，无需上传凭证` |
| `65%` | `维修 / 换新参考阈值，算式完整展示` |

- `< 768px`：两列两行，竖分隔去掉，改用上行间距 32px。

### 7.5 支持品类带 `LandingCategories`

- `padding: 32px 24px`，上下各 1px `--line`，`--paper` 底。
- 第一行小标题：`--text-caption` / `--ink-3`，`当前支持的物品品类`，居中，下 margin 16px。
- 品类行：flex 居中换行，`gap: 12px 32px`，每项 `--text-ui` / `--ink-2`，**纯文字，不加图标、不加 Logo、不加卡片**：
  `智能手机` `平板电脑` `笔记本电脑` `智能手表 / 手环` `无线耳机 / 音响` `摄影摄像` `家用电器` `其他数码`
  （顺序与命名必须与 `DESIGN.md` §7.2 一致）
- 底部一句：`--text-sm` / `--ink-3`，居中，`margin-top: 16px`：
  `支持品类不等于每个品牌都有已发布规则；没有适用规则时，结论是 L1 需人工核实。`

### 7.6 痛点 `LandingProblems`

- 底色 `--surface`，`padding: 96px 24px`。
- 段头统一新版式（本节起所有段头一致）：
  ```
  eyebrow: --text-caption / --ink-3，字母感间距，居中
  h2:      --text-section / --leading-section，weight 600，--ink-1，居中
  描述:    --text-body / --ink-2，居中，max-width 640px，margin-top 16px
  段头下 margin-bottom: 56px
  ```
- eyebrow `痛点`，h2 `修之前，通常卡在这三处`，描述 `不是不想修，是信息散在保修卡、发票和客服电话里。`
- 三条记录改为**三行大字号陈述**，不是三张卡：
  - 每行 `display: flex; gap: 24px; padding: 28px 0; border-top: 1px solid var(--line)`，最后一行再加 `border-bottom`
  - 左序号 `01/02/03`：`--text-sm` / `--ink-4`，`tnum`，`padding-top: 6px`
  - 右文字：`--text-h3` / `--leading-h3`，weight 500，`--ink-1`
  - 内容沿用现有三句（保修卡发票找不到 / 部件可能单独算 / 报价接近新机价不知值不值），**逐字不改**
- 移动端：序号与文字上下排，`gap: 8px`，文字降为 `--text-title`。

### 7.7 三步流程 `LandingFlow`

- 底色 `--paper`，段头：eyebrow `流程`，h2 `三步得到结论`，描述 `录入档案，回答事实确认单，看清下一步。`
- 保留现有三步内容与任何小界面局部；步骤编号 `01/02/03` 放大到 `--text-metric` / `--ink-4`，weight 600。
- 三列 grid，列间距 32px；`< 960px` 单列。
- **不得出现"到期提醒"**，不得新增第四步。

### 7.8 核心能力 `LandingFeatures`（本卡改动最大的一段）

结构：左 sticky 视觉 + 右大字号手风琴（Wix Solutions 的手法）。

```
<section id="features" class="landing-section">
  段头：eyebrow 核心能力 / h2 把保修算到部件，把结论落到依据 / 描述 整机与部件分开算，结论有依据，过保再算维修账。
  <div class="features-body">     <!-- grid: 1fr 1fr; gap: 64px -->
    <div class="features-stage">  <!-- position: sticky; top: 96px; align-self: start -->
      三个 preview 面板，按 activeIndex 只显示一个
    </div>
    <div class="features-list">
      三个 <article class="feature-item">，各含一个 <button class="feature-trigger"> 与展开区
    </div>
  </div>
</section>
```

右侧每一项：
- `<button>` 整行可点，`width: 100%`，`text-align: left`，`padding: 24px 0`，`border-top: 1px solid var(--line)`，`aria-expanded` + `aria-controls` 指向展开区 id。
- 按钮内：标签行 `--text-caption` / `--ink-3`（`01 · 部件独立` 等，沿用现有标签文案）+ 标题行 `--text-feature-item` / `--leading-feature-item`，weight 500。
- **未选中标题用 `--ink-4`，选中用 `--ink-1`**；hover 时未选中项变为 `--ink-2`。这是本段唯一的"颜色表达选中"，不得使用 `--brand` 或 `--accent` 给标题上色。
- 展开区：正文 `--text-body` / `--ink-2`（沿用现有三段正文，逐字不改），高度过渡 180ms（`grid-template-rows: 0fr → 1fr` 或等效方案），`prefers-reduced-motion` 时直接切换。
- 默认 `activeIndex = 0`；点击已展开项不折叠（始终保留一项展开，保证左侧视觉不为空）。
- 键盘：Tab 可依次聚焦三个 trigger，Enter/Space 切换；焦点环 `outline: 2px solid var(--brand); outline-offset: 4px`。

左侧视觉：
- 复用现有三个 preview（部件日期表 / L1–L6 列表 / 65% 对比条）的 DOM 与样式，抽成文件内三个局部块，用 `v-show` 按 `activeIndex` 切换，切换只做 180ms 透明度渐变。
- 视觉容器：`--surface-subtle` 底 + 1px `--line` + `--radius-xl`，`padding: 32px`，**不加阴影**。
- 每个 preview 的「示例」标记必须保留且可见；红线对比条只画静态算式，**不得挂载 `RepairDecisionPanel`，不得触发 evaluate**。

响应式：
- `< 960px`：`.features-body` 单列；`.features-stage` 取消 sticky，移到列表**上方**，高度自适应；右侧标题降为 24/32。

### 7.9 规则透明 `LandingRules`

- 段头：eyebrow `规则`，h2 `每条结论都能追到规则`，描述 `按品牌、品类、购买日期、型号与渠道选取适用规则；用户手填优先于规则默认。`
- 保留 L1–L6 表格（行高 56、表头 44、1px `--line`、无斑马纹、不包卡片），结论列始终 `L{n}` + 文字。
- 表下补一句 `--text-sm` / `--ink-3`：`没有适用规则时输出 L1 需人工核实，这是正常结果，不是系统故障。`
- `.v-code` 的 `font-weight: 700` 改为 600（全站标题字重上限 600）。

### 7.10 数据与隐私 `LandingPrivacy`

- 底色 `--surface`，段头：eyebrow `数据`，h2 `你的数据怎么用`，描述 `只写能实现的事实，不写无法证明的承诺。`
- 六条事实改两列定义列表（`< 768px` 单列），每条：标题 `--text-title` weight 600 + 正文 `--text-ui` / `--ink-2`，行间 1px `--line`。
- 内容沿用现有六条（邮箱注册与 BCrypt / 手机号脱敏 / 序列号只存掩码 / 数据用途 / 不做 OCR 不接询价 / JWT+Redis 且无第三方统计），**逐字不改**；不得新增"绝不泄露""银行级加密"。

### 7.11 常见问题 `LandingFaq`

- 段头：eyebrow `FAQ`，h2 `常见问题`，描述可省略。
- 保留六问六答逐字不改，手风琴交互与 `aria-expanded` 保留；每项 `padding: 24px 0`，问题 `--text-title` weight 600，答案 `--text-body` / `--ink-2`。
- 最后一问必须明确回答「当前不支持发票 OCR，需手动录入」。

### 7.12 收尾 CTA + 页脚

CTA（`LandingCta`）：
- **整段 `--brand` 深底**，`padding: 96px 24px`，居中。
- 标题：`--text-section` / `--leading-section`，weight 600，`color: var(--brand-on)`，文案 `先把手里的物品记清楚。`
- 副句：`--text-body`，`color: var(--brand-on)`，`opacity: 0.75`，文案 `从手边一台设备开始，跑通一次完整核验。`
- 按钮：`注册账号` → `to="/register"` `variant="secondary" shape="pill" size="lg"`（白底深字，深底上合规）。
- 按钮下一行：`已有账号？` + 「登录」链接 → `/login`，`color: var(--brand-on)` + 下划线；字号 `--text-sm`。
- **不得使用 `--shell-*` 令牌**，不得加光晕、不加插图、不加第二个按钮。

页脚（`LandingFooter`）：
- `--paper` 底，上 1px `--line`，`padding: 48px 24px 32px`。
- 三列（`< 768px` 单列）：
  - 列 1：`BrandMark` + `BRAND_NAME`，下一行 `--text-sm` / `--ink-3` `个人消费品保修识别与维修决策系统`
  - 列 2：标题 `产品`，链接 `功能 / 流程 / 规则 / 常见问题`（真实锚点）
  - 列 3：标题 `账号`，链接 `登录 / 注册`；下加一行 `边界` 说明 `--text-caption` / `--ink-3`：`结论为初步参考，不等同于品牌官方认定；不支持发票 OCR。`
- 底行：`© 2026 保修决策助手`（品牌名用 `BRAND_NAME` 插值，不硬编码其他名字），右侧可放 `回到顶部` 原生 `<a href="#">`？**不要**，用 `<a href="#top">` 并在页面根设 `id="top"`；若增加无意义交互则省略。
- 不得出现备案号、社交媒体图标、应用商店徽章、假隐私政策链接。

---

## 八、动效白名单（超出即违规）

允许：
1. 各 section 首次进入视口时 `8px 上移 + 淡入`，只播放一次（可用现有 IntersectionObserver 方案；若无则只为 Hero 保留 CSS 动画，其余段不做）。
2. 手风琴高度与透明度过渡，`--motion-base`。
3. 按钮 / 链接 / 品类文字的颜色与背景过渡，`--motion-fast`。

禁止：视差、鼠标跟随、循环漂浮、打字机、数字滚动、滚动驱动缩放、`backdrop-filter`、`filter: blur()`、大面积光晕入场、任何动画库、任何 `setInterval` 驱动的视觉变化。
`prefers-reduced-motion: reduce` 时关闭全部位移与平滑滚动。

---

## 九、文案硬约束

- 所有文案集中在 `src/config/landing.ts`，组件内不写死段落文字（按钮与标签除外）。
- 新增文案只能使用本卡 §七 给出的句子；沿用的文案**逐字不改**。
- 全站品牌名只取 `BRAND_NAME`；不出现「罗小修」。
- 禁用词（出现即验收失败）：`100+ 品牌`、`官方政策实时匹配`、`最优性价比`、`科学测算`、`智能匹配`、`实时同步`、`到期提醒`、`AI`、`人工智能`、`大数据`、`千万用户`、`好评`、`客户信赖`、`银行级`、`绝不泄露`。
- 不声称与任何品牌官方合作；不出现真实品牌 Logo 或真实品牌政策承诺；示例一律「某品牌手机 / 某品牌笔记本 / 某品牌耳机」。
- 品类只允许 §7.5 的 8 个。
- 全文无 emoji。

---

## 十、绝对禁止

- 新增功能、接口、字段、页面、依赖、UI 库、图标库、Web Font、图片素材（**本页零图片文件，全部界面用 DOM + CSS 画**）。
- 修改 `src/views/**` 中除 `LandingView.vue` 外的任何文件；修改 `src/components/**` 中除 `landing/` 与 `base/AppButton.vue` 外的任何文件。
- 修改后端、执行 DDL/DML、直接 SQL 造数据、连接本项目以外数据库。
- 点击「计算换新建议」、触发红线 evaluate、新增核验记录。
- 挂载会发请求或读 store 的真实业务组件；Landing 全程 0 接口调用。
- 使用裸色值（`#hex` / `rgb()` / `rgba()` 字面量）。唯一例外：`--landing-hero-glow` 定义行内的 `rgba(27, 58, 87, ...)`。
- 使用 `--accent` 作文字色；把 `--verdict-*` 用于非结论；把 `--status-*` 用于服务状态以外；使用 `--shell-*` 于 Landing。
- 虚构截图、虚构测试结果、把「没跑」写成「通过」；用同一张图改名充数。
- `git push --force`、`git reset --hard`、`git rebase -i`。

---

## 十一、验收（逐条给结果，不许只写「通过」）

**本节由 Coding Agent 自我验收，即为最终验收，不再经过人类或其他 Agent 复核。** 因此每条必须附真实命令与实测输出；缺输出、写「应该通过」、跳项，都视为任务未完成。全部通过后直接按 §11.5 提交，不要等待确认。

### 11.1 构建与静态检查

逐个直调二进制，**不要用 `npm run build` / `npm run lint`**（`run-p` / `run-s` 在本机会挂住）：

| # | 命令 / 检查 | 期望 |
|---|---|---|
| 1 | `node node_modules/vite/bin/vite.js build` | 通过 |
| 2 | `node node_modules/vue-tsc/bin/vue-tsc.js --build` | exit 0 |
| 3 | `node node_modules/oxlint/bin/oxlint .` | 0 warning 0 error |
| 4 | `node node_modules/eslint/bin/eslint.js .` | exit 0 |
| 5 | `grep -rnE '#[0-9a-fA-F]{3,8}' src --include=*.vue` | 0 |
| 6 | `grep -rn "rgb(\|rgba(" src --include=*.vue` | 0 |
| 7 | `grep -rn "<svg" src --include=*.vue` | 仍只有 `AppIcon.vue` / `BrandMark.vue` |
| 8 | `grep -rn 'shape="pill"' src` | 只在 `landing/` 与 `LandingView.vue` |
| 9 | `grep -rn "console\.\|alert(\|confirm(" src` | 0 |
| 10 | 令牌审计（`var(--x)` 与 tokens.css 定义比对） | 除 `--bar` / `--threshold`（`:style` 就地赋值）外 MISSING 0 |
| 11 | `grep -rn "font-weight: *700" src` | 只剩 `NotFoundView.vue`（Landing 已改 600，LandingRules `.v-code` 已改 600） |
| 12 | 禁用词与 emoji 扫描（§九全表） | 0 |
| 13 | `grep -rn "backdrop-filter\|filter: *blur\|parallax\|setInterval" src/components/landing src/views/LandingView.vue` | 0 |
| 14 | `grep -rn "import" src/components/landing` | 不得出现 `api/`、`stores/`、`VerifyResultCard`、`RepairDecisionPanel`、`WarrantyTimeline` |
| 15 | `grep -rn "http" src/config/landing.ts` | 0（无外链、无图片 URL） |

### 11.2 行为检查

1. 导航四个锚点都能滚动到对应段，且不被 72px 导航遮住（`scroll-margin-top`）。
2. 手风琴：默认展开第 1 项；点第 3 项后左侧视觉换成红线对比条；再点第 3 项不折叠；Tab + Enter 可完成同样操作；`aria-expanded` 随之变化。
3. Showcase 内无任何可聚焦元素，Tab 不会进入；屏幕阅读器只读到一条 `role="img"` 描述。
4. 未登录点「注册账号」→ `/register`；点「登录」→ `/login`；登录后导航变「进入控制台」。
5. 已登录访问 `/` 再点「查看核验流程」→ 页内锚点，不跳路由。
6. 全程 Console 0 报错、0 Vue warning；**Network 面板 0 业务接口请求**（除静态资源与 vite 自身）。
7. 页面 `<h1>` 恰好 1 个；每个 section 有 `aria-labelledby`。

### 11.3 四宽度

375 / 768 / 1024 / 1440 各过一遍整页：无横向溢出；Hero 标题不溢出；CTA 按钮在 375 全宽；Facts 在 375 为两列；品类带换行不挤；手风琴在 768 以下为单列且视觉在上方；深底 CTA 文字对比度可读；表格只在自身容器内横向滚动。

### 11.4 截图（12 张，全部进 `docs/screenshots/`，并追加进该目录 `README.md` 索引）

```
T7-01-landing-hero-1440.png        首屏（含 Hero 文案 + stage 内产品窗）
T7-01-landing-hero-1024.png
T7-01-landing-hero-768.png
T7-01-landing-hero-375.png
T7-01-landing-facts-1440.png       参数带 + 品类带
T7-01-landing-problems-flow-1440.png
T7-01-landing-features-1440.png    手风琴第 1 项展开
T7-01-landing-features-redline-1440.png  切到第 3 项，左侧为 65% 对比条
T7-01-landing-rules-1440.png
T7-01-landing-privacy-faq-1440.png
T7-01-landing-cta-footer-1440.png  深底 CTA + 页脚
T7-01-landing-full-1440.png        整页长图
```

- 每张图必须真实截取，尺寸正确；`sha256sum T7-01-*.png | sort | uniq -w64 -D` **必须无输出**。
- 同时保留改前对照：若 `docs/screenshots/` 已有 `landing-1440.png`，不要删，在汇报里写「改前 landing-1440.png ↔ 改后 T7-01-landing-full-1440.png」的对比结论（首屏信息层级、段落节奏、视觉重心三句话）。
- 截图用无头 Chrome 即可（本机 `C:\Program Files\Google\Chrome\Application\chrome.exe`，`--headless=new --screenshot=<Windows 绝对路径> --window-size=宽,高 --hide-scrollbars --virtual-time-budget=8000`），手风琴第 3 项那张需先交互，可用 CDP 或临时把默认 `activeIndex` 改为 2 截完再改回——**若用后者，必须在汇报中说明并确认最终代码 `activeIndex = 0`**。

### 11.5 基线与提交

- `T7-01-final.sha256` 与 baseline 比对：ADD 4 / MOD 见 §4.2 / DEL 0，清单一一对应，**多出任何未申报文件改动都视为失败**。
- `DESIGN.md` 的改动单独列出（§0 的 D1–D5 + §7.1 结构顺序）。
- 全部验收通过后**直接做一次 git 提交，无需等待任何复核**：`feat(landing): 重构首页为居中超大标题与产品界面主视觉`。允许 `git add` / `git commit` / `git status`，不要 push。提交后把 commit 哈希写进交付汇报。

---

## 十二、交付汇报格式

```
T7-01 交付

0 设计变更
  D1–D5：逐条写「DESIGN.md 哪一节哪一行 → 改成什么」；tokens.css 新增几行

1 基线比对
  ADD <n> / MOD <n> / DEL <n>，与 §4 清单是否一致；不一致处说明原因

2 逐段落地
  Hero / Showcase / Facts / Categories / Problems / Flow / Features / Rules / Privacy / Faq / Cta / Footer
  每段一句结论 + 关键尺寸（Hero 字号、stage 高度、手风琴标题字号、CTA 底色）

3 手风琴与无障碍
  默认展开项 / aria 属性 / 键盘路径 / Showcase 是否 0 可聚焦元素

4 验收 15 条静态 + 7 条行为 + 四宽度
  逐条给命令与实测输出

5 截图
  12 张路径 + 查重输出（应为空）+ 改前改后对比三句话

6 遗留与建议
  任何未满足项、需要人类决定的事（例如 D3 渐变是否保留）
```

---

## 附：运行环境（本任务只需要前端）

- **不需要起后端、不需要数据库、不需要 Redis、不需要演示账号**。Landing 全静态，验收中的「Network 0 业务接口请求」以后端不起为前提也能成立。
- 启动开发服务器（在 `frontend/` 下）：`node node_modules/vite/bin/vite.js --host 127.0.0.1 --port 5173`，访问 `http://127.0.0.1:5173/`。
- 若 `node` 报找不到或版本异常，把托管 Node  prepend 到 PATH：
  `export PATH="/c/Users/Asus/.workbuddy/binaries/node/versions/22.22.2-3:$PATH"`
- 截图：本机 Chrome `C:\Program Files\Google\Chrome\Application\chrome.exe`，无头参数见 §11.4；`--screenshot` 必须给 **Windows 绝对路径**，Git Bash 相对路径会报「系统找不到指定的路径」。
- 已登录态截图不需要；若导航要验证「进入控制台」，可用任何既有账号登录一次再回 `/`，**不得为此新建核验记录或触发红线计算**。
