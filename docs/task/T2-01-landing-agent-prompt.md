# T2-01 · Landing 首页前端开发 Prompt

你是本项目的 Coding Agent。本轮任务：**做公开首页 Landing**，并把 `/` 从「重定向到 `/assets`」改成真正的首页。

本单是 T1 的下一张卡。T1 的底座（令牌、15 个基础组件、App Shell、404、路由守卫）已验收，**先完成 §0 的 7 项小修，再动 Landing**。

依据：`DESIGN.md` §0（决策）、§2（品牌与文案）、§3（令牌）、§7.1（Landing 十段）、§7.2（8 个品类）、§11（红线）、§12（验收）。**与 `DESIGN.md` 冲突以它为准；与 `backend/RULES.md` 冲突以 `RULES.md` 为准。**

---

## 一、开工前必须读完

1. `DESIGN.md` §0 / §2 / §3 / §6.1–6.5 / §7.1 / §7.2 / §11 / §12
2. 本单
3. 现状：
   - `src/router/index.ts`（`/` 现在的 redirect、守卫顺序、`afterEach` 标题）
   - `src/components/base/{AppButton,BrandMark,AppIcon,AppBadge}.vue` 与 `src/config/brand.ts`
   - `src/views/NotFoundView.vue`（T1 写的整页样式，可作为「无壳页面」的参考，但不要抄它的 `<RouterLink><AppButton>` 写法，见 §0 R1）
   - `src/styles/tokens.css`（`--landing-max`、`--text-display`、`--accent-*` 本轮开始真正使用）

**第一轮只出计划，不写代码。** 不超过 15 行：改哪些文件、分几步、怎么验、预判哪里会卡。

---

## 二、先做 T1 小修（7 项，做完再开始 Landing）

| # | 位置 | 问题 | 改法 |
|---|---|---|---|
| R1 | `views/NotFoundView.vue` | `<RouterLink><AppButton></RouterLink>` 把 `<button>` 套进 `<a>`，HTML 不合法，一个入口出现两个焦点 | 给 `AppButton` 增加可选 `to?: string`：有 `to` 时用 `RouterLink` 渲染并复用同一套 class/尺寸/变体，无 `to` 时仍渲染 `<button>`（现有调用不受影响）。NotFoundView 改成 `<AppButton :to="primaryTarget.to" variant="primary">` |
| R2 | `components/base/AppMenu.vue` + `AppLayout.vue` | 触发器外层 div 带 `tabindex="0"`，里面又是 `<button>`，同一控件两个 Tab 停靠点；`aria-haspopup` / `aria-expanded` 挂在 div 上，读屏关联不到按钮 | 外层去掉 `tabindex` 与 `aria-*`；通过 slot prop 暴露 `triggerAttrs`（`aria-haspopup`、`aria-expanded`、`aria-controls`），AppLayout 在 `<button class="shell-user-btn">` 上 `v-bind="triggerAttrs"`。Esc / ↑ / ↓ 的监听留在外层容器即可 |
| R3 | `components/AppLayout.vue` | 320px 下面包屑逐字断行（`segment-e-shell-320px.png` 里「工作 / 台」） | `< 480px` 隐藏根级与分隔符，只显示 `route.meta.title`，单行 `text-overflow: ellipsis` |
| R4 | `styles/base.css` | 焦点只有 2px outline，`DESIGN.md` §8 要求再加 `--brand-ring` 外扩 | `:focus-visible` 增加 `box-shadow: 0 0 0 3px var(--brand-ring)`；深色侧栏内改 `--accent-ring`；已有组件里的 `outline` 保留，不要叠第二圈 outline |
| R5 | 验收脚本 | `P4` 扫描把 `src/api/types.ts` 的历史注释也算进去，与「不改 `api/**`」自相矛盾 | 扫描范围限定 `src/components`、`src/views`、`src/router`、`src/styles`。本单 §九 已按新口径写 |
| R6 | `components/AppLayout.vue` | 消费端分组标题「我的物品」与第一个导航项同名，读起来像重复 | 分组标题改「物品与核验」，导航项文案不动 |
| R7 | `styles/verify.css` | 该文件 mtime 为 21:10，但 T1 规定不得改动，汇报未提 | 若是格式化，说明一句并保留；若改过规则，回退并说明。不许沉默 |

修完先跑 `npm run build`，把 R1–R7 逐条写进汇报，再开始 §三。

---

## 三、范围

### 做

| # | 文件 | 动作 |
|---|---|---|
| 1 | `src/views/LandingView.vue` | 新建，整页落地（十段） |
| 2 | `src/components/landing/*.vue` | 新建，纯展示的子组件（见 §五） |
| 3 | `src/router/index.ts` | `/` 改为渲染 Landing；`/` 的管理员跳转；`afterEach` 标题不重复 |
| 4 | `src/views/NotFoundView.vue` | 只做 R1 的调用改法，其余不动 |

### 不做（越界即返工）

- 不改登录 / 注册 / 我的物品 / 详情 / 表单 / 核验 / 记录 / 管理端任何一页（T3–T5 负责）
- 不改 `src/api/**`、`src/stores/user.ts`、`src/api/request.ts`
- 不改 `AppLayout.vue` 的导航文案与结构（除 R3、R6）
- 不新增依赖（图表、动画、图标、日期库一律不加）
- 不用任何图片：Hero 的产品展示是 **HTML + CSS 还原**，不是截图、不是插画、不是 SVG 大图
- 不做「到期提醒」相关内容（黑名单功能），十段结构里没有这一段
- 不写规划中能力：OCR、发票识别、商家报价、PDF 导出、推送、TOPSIS
- 不碰后端、不执行 DDL/DML、不用 Docker、不用 `git diff` / `git log`；命令用 PowerShell

---

## 四、路由与入口

### 4.1 `/` 改为首页

```ts
{
  path: '/',
  name: 'landing',
  component: () => import('@/views/LandingView.vue'),
},
```

- **删掉** 原来的 `{ path: '/', redirect: '/assets' }`
- **不要** 给这条路由加 `requiresAuth`
- **不要** 给 `meta.title` 赋值：`afterEach` 在无 title 时本来就输出 `BRAND_NAME`，写 `title: '首页'` 会变成「首页 · 保修决策助手」

### 4.2 已登录访问 `/`

在 `beforeEach` 里、现有三条判定**之前**插入：

```ts
if (to.name === 'landing' && isLoggedIn() && userStore?.user?.role === 'ADMIN') {
  return { path: '/admin/rules' }
}
```

- **只在 store 里已有 user 时才跳**，不要为了判断角色在 Landing 触发 `fetchMe()`：令牌过期时 `request.ts` 的 401 会把访客从公开首页直接甩到登录页，那是更糟的体验
- 管理员刷新后首次进 `/` 会看到 Landing，点「进入控制台」再由目标页守卫拉 `/me` —— 这是刻意选择，不要「优化」成请求
- 消费者访问 `/` 正常看 Landing，顶栏按钮显示「进入控制台」

### 4.3 标题

`afterEach` 保持现状即可。Landing 无 `meta.title` → `document.title` 为 `BRAND_NAME`。

---

## 五、页面结构（十段，锚点固定）

顺序不可调换，锚点 id 固定，导航与页脚只能指向这四个：

| 段 | 锚点 | 内容要点 |
|---|---|---|
| 1 顶部导航 | — | 品牌（`BrandMark` + `BRAND_NAME`）、四个锚点、右侧登录/注册或「进入控制台」 |
| 2 Hero | — | 左文案右「产品展示」（静态 HTML），见 §六 |
| 3 痛点场景 | `#problems` | 三条具体记录，不用图标卡阵列 |
| 4 三步流程 | `#flow` | 录入档案 → 六级核验 → 看清下一步 |
| 5 核心能力 | `#features` | 三块交替图文，一块只讲一件事 |
| 6 规则透明 | `#rules` | 规则选取维度、两种来源、L1–L6 名称、无规则≠故障 |
| 7 数据与隐私 | `#privacy` | 只写能证明的事实（见 §七） |
| 8 常见问题 | `#faq` | 6 条，原生 `<details>` |
| 9 收尾 CTA | — | 「先把手里的物品记清楚。」+ 注册账号 |
| 10 页脚 | — | 真实存在的锚点与页面 + 版权 |

### 5.1 导航

- 高 72px；首屏透明，`scrollY > 24` 后加 `--surface` 底 + 1px `--line` 底边（监听 `scroll` 用 `passive`，卸载时移除）
- 桌面：左品牌、中锚点、右按钮组；`< 960px` 收起锚点，只留品牌与主 CTA，菜单按钮 40×40，`aria-expanded` + `aria-controls`
- 锚点点击用原生 `href="#flow"` + `scroll-behavior: smooth`（`prefers-reduced-motion` 时已是 auto，由 base.css 处理），**不要写 `scrollIntoView` + `setTimeout`**
- 已登录：显示「进入控制台」→ 管理员 `/admin/rules`、其余 `/assets`（用 `userStore.user?.role`，store 为空按消费者处理）
- 未登录：「登录」次按钮 +「注册账号」主按钮

### 5.2 Hero

- H1（全页唯一 `<h1>`）：**先确认保修，再决定修还是换。**
- 副文案：**把购买日期、部件保修、适用规则和官方维修价放在一处。每条结论都附判定依据和来源。**
- 主 CTA `注册账号` → `/register`；次 CTA `查看核验流程` → `#flow`
- 右侧产品展示：一张档案摘要 + 一条 L6 结论 + 来源标签，见 §六
- 桌面左右 6/6 分栏；`< 1024px` 上下堆叠，展示放在文案下方；`< 640px` 展示只保留标题、一条结论、两个日期，不横向滚动

### 5.3 痛点

三条，按 DESIGN §7.1 原文，不要扩写、不要加第三条之外的点：

- 保修卡和发票躺在抽屉里，到了要修的时候找不到。
- 整机过了保修，电池、屏幕这些部件可能还是单独算的。
- 官方维修报价接近新机价，却不知道值不值得修。

版式：左序号 `01/02/03`（`--font-mono`、`--ink-4`）+ 右侧一行正文，行间 1px 分隔线；**不要三张圆角卡片 + 圆形图标**。

### 5.4 三步流程

三步，每步一句动作 + 一句产出，编号 01–03：

1. **录入档案**：购买日期、渠道、部件与延保。
2. **六级核验**：选择故障部件，回答事实确认单。
3. **看清下一步**：查看规则依据、官方渠道与维修/换新建议。

不要出现「到期提醒」「自动提醒」任何字样。

### 5.5 核心能力

三块，左右交替（文字 / 示意），每块只讲一件事：

1. **整机与部件分开算** —— 展示「整机已过保、电池仍在保」的日期结构，并显示 `规则默认` 与 `用户手填` 两个来源标签，说明手填优先。
2. **六级结论有依据** —— 展示 L1–L6 编号体系与证据包局部；必须写「初步判定，不等同于品牌官方结论」。
3. **过保后再算维修账** —— 展示维修价、新机参考价、65% 阈值与建议；数字必须标「示例」，且**不出现可点击的计算按钮**。

### 5.6 规则透明

- 说明规则按品牌、品类、购买日期、型号、渠道选取
- 明确 `规则默认` / `用户手填` 两种来源，用户手填优先
- 没有适用规则时为 L1「需人工核实」，这是正常结果，不是故障
- 列出 L1–L6 六个名称与固定文案（§3.3），但**不得声称覆盖所有品牌**
- 不做「规则库已收录 N 条」这类无法实时证明的数字

### 5.7 数据与隐私

只允许以下事实，逐条对应现有实现，不要加形容词：

- 邮箱注册；密码只保存 BCrypt 哈希
- 手机号可存真实值，接口返回时脱敏
- 序列号只保存掩码，不保存完整明文
- 购买日期、金额、部件与核验记录用于计算与留档
- 当前不做发票 OCR、不存上传凭证、不接商家询价
- 登录态用 JWT 与 Redis；不接第三方统计与广告脚本

禁止：「绝不泄露」「银行级加密」「100% 安全」「已通过某某认证」。

### 5.8 FAQ

原生 `<details>` / `<summary>`，六条，答案必须与代码一致：

| 问题 | 答案要点 |
|---|---|
| 支持哪些物品？ | 只列 §7.2 的 8 个品类 |
| 没有适用规则怎么办？ | 判 L1「需人工核实」，不是系统故障 |
| 手填保修期和规则冲突以谁为准？ | 用户手填优先，界面同时标来源 |
| 延保会改变原厂保修结论吗？ | 不改变，延保单独展示 |
| 为什么是「初步符合 / 初步不符合」？ | 确定性规则判定，不等于品牌官方认定 |
| 能上传发票自动识别吗？ | 当前不支持，需手动录入 |

### 5.9 收尾 CTA 与页脚

- CTA 标题：**先把手里的物品记清楚。** 按钮：`注册账号`
- 页脚：功能 / 流程 / 规则 / 常见问题 / 登录 / 注册，全部为真实锚点或真实页面
- 版权行：`© 2026 保修决策助手`（名字取 `BRAND_NAME`，不要硬编码）
- 不放备案号、社交媒体、应用商店徽章、虚假链接

---

## 六、Hero 产品展示（本轮最容易翻车的地方）

这是**静态示意**，不是真组件。

### 6.1 硬约束（三条，缺一即返工）

1. **纯静态 DOM**：`src/components/landing/**` 不得 `import` 任何 `@/api/*`、`@/stores/*`，不得发起请求，不得挂载 `VerifyResultCard` / `RedlinePanel` / `WarrantyTimeline` / `AppBadge` 之外的真实业务组件
2. **每块可见「示例」标记**：右上角或标题旁，12px、`--ink-3`、不加底色
3. **不出现可触发按钮**：展示区里的按钮一律 `<span>` 造型，不绑事件，不加 `tabindex`

### 6.2 展示内容

| 元素 | 内容 |
|---|---|
| 档案 | 「某品牌手机」+ 一行小字「示例档案 · 非真实政策」 |
| 日期 | 购买 `2025-03-12`、整机到期 `2026-03-12`、电池到期 `2025-09-12` |
| 结论 | `L6` 徽标 + `初步符合`（用 `--verdict-l6-*`） |
| 来源 | 两个徽标：`规则默认`、`用户手填` |
| 依据 | 一行 `证据包：3 条排除项均未命中 · 规则版本 v1` |

- 数字用 `.tnum` 或 `font-variant-numeric: tabular-nums`
- 徽标可以用 `AppBadge`（纯展示组件，不读接口），但**不建议**：`AppBadge` 将来改样式会牵动首页，直接写静态 span + scoped 类更稳
- 日期字符串原样显示 `YYYY-MM-DD`，不做本地化格式

### 6.3 不得出现

- 真实品牌名与真实政策数字（如「Apple 官方保修 12 个月」）
- 任何「已同步」「实时更新」字样
- 假的用户头像、评分、销量

---

## 七、文案与「去 AI 味」清单

### 7.1 禁用（全页 grep 必须为 0）

`100+ 品牌`、`官方政策实时匹配`、`最优性价比`、`科学测算`、`智能匹配`、`一键解决`、`实时同步`、`全面保障`、`权威认证`、`赋能`、`一站式`、`打造`、`全方位`、`不仅……更……`、`开启旅程`、`立即体验`、`智能管家`、`AI`、`到期提醒`

### 7.2 语气

- 用动词 + 具体对象：`注册账号`、`查看核验流程`、`添加物品`
- 一句话只表达一个意思；标题优先短句
- 数字必须带单位或口径；示例必须标「示例」
- 不用感叹号，不制造「错过就亏」的焦虑，不写「你还在为……发愁吗」
- 合格的反例（要避免）："让每一份保修权益都不被辜负" —— 空、煽情、不可验证

### 7.3 品类

只允许这 8 个展示名：智能手机、平板电脑、笔记本电脑、智能手表 / 手环、无线耳机 / 音响、摄影摄像、家用电器、其他数码。

不得出现汽车、家具、食品、服装、服务订阅；示例优先用手机、笔记本、耳机。

---

## 八、视觉与响应式

- 只用 `tokens.css` 的令牌；Landing 专属尺寸（72px 导航、段落间距 96px）可以写裸数值，**颜色一律走令牌**
- 内容最大宽 `--landing-max`（1200px）；段落上下留白桌面 96px、平板 72px、移动 56px
- H1 桌面 `--text-display`，`< 1024px` 降到 36px；正文 `--text-body`
- 板块之间用 1px `--line` 分隔或纯留白，**不用卡片堆叠**；全页最多两处 `--surface` 底
- 禁止：装饰渐变、光晕、毛玻璃、渐变文字、悬浮阴影、滚动视差、鼠标跟随、循环动画
- 允许的唯一入场动效：段落首次进入 8px 上移 + 淡入，只播一次；`prefers-reduced-motion` 下关闭
- 375 / 768 / 1024 / 1440 四档无横向滚动；200% 缩放与 320px 不裁切

---

## 九、验收

### 9.1 构建与静态检查

1. `npm run build`（含 `vue-tsc`）通过
2. `npm run lint` 通过
3. `Select-String -Path src\components\landing,src\views\LandingView.vue -Pattern '@/api|@/stores' -Recurse` 结果为 0（**静态展示不碰数据层**）
4. `Select-String -Path src\components,src\views,src\router,src\styles -Pattern 'P4' -Recurse` 结果为 0（范围按 R5 修正，不含 `src/api`）
5. `Select-String -Path src\components,src\views -Pattern 'alert\(' -Recurse` 结果为 0
6. 禁用词扫描为 0（§7.1 全表，用一条正则或逐词扫）
7. 依赖不变：`package.json` 无新增
8. `Select-String -Path src\views\LandingView.vue,src\components\landing -Pattern '到期提醒'` 为 0

### 9.2 路由用例

| # | 操作 | 预期 |
|---|---|---|
| 1 | 未登录访问 `/` | 渲染 Landing，导航右侧为「登录 / 注册账号」 |
| 2 | 消费者登录后访问 `/` | 渲染 Landing，导航右侧为「进入控制台」→ `/assets` |
| 3 | 管理员登录后（store 已有 user）访问 `/` | 跳 `/admin/rules` |
| 4 | 访问 `/not-exist` | 404 页，主按钮「返回首页」现在真的回到 Landing |
| 5 | 退出登录后访问 `/` | 回到未登录态 Landing，不残留「进入控制台」 |

### 9.3 视觉与交互

9. 四宽度截图：375 / 768 / 1024 / 1440，各 1 张整页（可用滚动拼接或分段截）
10. Hero 展示区局部截图 1 张，能看清「示例」标记
11. 键盘：Tab 顺序合理、锚点可用回车跳转并滚到对应段落、`<details>` 可用键盘展开、焦点环可见
12. Console 无报错、无 Vue warning
13. 首屏无图片请求、无 Web Font 请求（DevTools Network 截图或说明）

### 9.4 交付附件

- 每段出口证据（命令输出摘要 + 截图路径）
- 5 条路由用例结果表
- R1–R7 七项小修的逐条说明
- 与 `DESIGN.md` 的偏差、遗留问题
- 无法截图时如实写明原因与需人工验收项，**不得虚构路径或复用旧图**

---

## 十、绝对禁止

- 改 `DESIGN.md` / `RULES.md` / `AGENTS.md` / 本单
- 改 T3–T5 负责的页面、`api/**`、`stores/user.ts`、`request.ts`
- 在 Landing 引入任何会发请求的组件或 store 读取（`userStore.user` 的**只读展示**除外，用于顶栏 CTA）
- 新增依赖、图片、Web Font、第三方脚本
- 用 `--accent*` 表达 L1–L6 或「即将到期」
- 写「到期提醒」或任何黑名单功能
- 为了让页面「更饱满」编造数据、用户量、合作品牌、认证
- 用 `alert()` / `confirm()`；用 emoji 当图标

---

## 十一、交付汇报格式

```
T2-01 交付

R1–R7 小修：<逐条 完成/未完成 + 一句说明>
Landing 十段：<逐段 完成/未完成 + 锚点>
Hero 展示：<静态 DOM / 示例标记 / 无按钮 三条自检>
路由：<5 条用例结果表>

构建：npm run build <通过/失败>；npm run lint <通过/失败>
静态检查：<§9.1 第 3–8 条结果>
截图：<四宽度 + Hero 局部 路径>
与 DESIGN.md 的偏差：<逐条，没有写「无」>
遗留问题：<逐条>
```

汇报末尾附一句：本轮是否新增了任何依赖 / 图片 / 字体。没有就写「均未新增」。
