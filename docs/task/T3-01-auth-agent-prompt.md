# T3-01 · 登录 / 注册页前端开发 Prompt

你是本项目的 Coding Agent。本轮任务：**把登录页与注册页从旧的 `auth.css` 体系迁到新设计系统**，并按 `DESIGN.md` §7.3 重做左右分栏；同时修掉 T2 验收留下的 8 项问题（§二）。

本单是 T2 的下一张卡。T2 的 Landing 已验收通过内容与结构，但 §八 的两条视觉原则（卡片不加阴影、不把信息拆成等宽卡片）未落实，另有一处 CTA 实际不跳转，全部计入 §二。

依据：`DESIGN.md` §0（登录后落点）、§2（品牌与文案）、§3（令牌）、§6.1–6.5（组件与卡片）、§7.3（登录/注册）、§8（可访问性）、§11（红线）、§12（验收）。**与 `DESIGN.md` 冲突以它为准；与 `backend/RULES.md` 冲突以 `RULES.md` 为准。**

---

## 一、开工前必须读完

1. `DESIGN.md` §0 / §2 / §3 / §6.3 / §6.5（表单）/ §7.3 / §8 / §11 / §12
2. 本单
3. 现状：
   - `src/views/LoginView.vue`、`src/views/RegisterView.vue`（业务逻辑基本可用，**校验与倒计时逻辑保留**，只换外壳与视觉）
   - `src/components/AuthLayout.vue`（旧外壳，含「智能维保决策」「官方政策实时匹配」「100+ 品牌」「一键匹配」「智能测算」「避坑省心」与两处 ambient glow）、`src/components/FormField.vue`、`src/styles/auth.css`（781 行）
   - `src/components/base/{AppField,AppInput,AppButton,AppIcon,BrandMark}.vue`
   - `src/components/landing/LandingHeroPreview.vue`（左栏静态保修卡的复用来源）
   - `src/api/auth.ts`：`sendEmailCode` / `register` / `login` / `logout` / `getMe`，**后端已有 `/api/v1/auth/email-code`，验证码流程可做**
   - `src/router/index.ts`（守卫、`afterEach` 标题）

**第一轮只出计划，不写代码。** 不超过 15 行：改哪些文件、分几步、怎么验、预判哪里会卡。

---

## 二、先做 T2 遗留（S0–S8，做完再动登录/注册）

| # | 位置 | 问题 | 改法 |
|---|---|---|---|
| S0 | 工程流程 | 仓库 0 次提交，无法用 diff 判断「谁改了哪个文件」，T1 的 R7（`verify.css` mtime 突变）至今只能记为「证据不足」 | 开工第一条命令：对 `src` 全量算 SHA256，落到 `docs/task/T3-baseline.sha256`；收工再算一份 `T3-final.sha256` 并用 `Compare-Object` 比对，逐条说明每个变化文件属于本单哪一项。**未列入清单的文件哈希必须完全一致** |
| S1 | `components/landing/*.vue` | 每张卡片都带 `box-shadow: var(--shadow-popover)`（Hero 展示卡、3 个 `preview-box`、`cta-card`）。`DESIGN.md` §1.1 原则 3「阴影只服务层级，不服务气氛」、§3.6「卡片默认无阴影，`1px solid var(--line)`」、§6.3「卡片…不加默认阴影」 | 全部删掉卡片阴影，只留 1px `--line`。阴影只允许出现在弹层（`AppMenu` / `AppDialog` / `AppDrawer`） |
| S2 | `LandingFlow.vue` / `LandingPrivacy.vue` / `LandingRules.vue` / `LandingFeatures.vue` | 全页 10 处 `background-color: var(--surface)`，「三步流程」3 张等宽卡、「数据与隐私」5 张等宽卡、「六级判定」6 张等宽卡。违反 `DESIGN.md` §1.1 原则 1「结构靠网格与分隔线，不靠到处漂浮的卡片」、§6.3「展示型页面优先『标题 + 数据行/表格』，不要把所有信息都拆成等宽卡片」，也违反 T2 单 §八「全页最多两处 `--surface` 底」 | ① 三步流程：改成一行三段，序号 + 标题 + 一句说明，桌面段间 1px 竖线、移动端 1px 横线，无底色无描边无阴影；② 数据与隐私：改成「左侧小标题 + 右侧两列键值行」的定义列表，行间 1px 分隔；③ 六级判定：改成 6 行表格（`L{n}` ｜ 固定文案 ｜ 语义），行间 1px 分隔，保留现有淡底胶囊，不铺大面积底色；④ 三块「示意」面板保留面板形态（要与正文区隔），底色改 `--surface-sunken`、去阴影；⑤ 收工后 `--surface` 只允许出现在 Hero 展示卡与收尾 CTA 卡两处（导航、页脚属 chrome，不计） |
| S3 | `views/LandingView.vue` + `router/index.ts` + `base/AppButton.vue` | Hero 次 CTA `查看核验流程` 写成 `<AppButton to="#flow">`，走 `RouterLink`。实测：`resolve('#flow')` → `{path:'/', hash:'#flow', name:'landing'}`，点击后 `fullPath` 变 `/#flow` 但**页面不滚动** —— `guardEvent()` 已 `preventDefault()`，而 router 没配 `scrollBehavior`，`handleScroll()` 直接 return | ① 给 `AppButton` 增加可选 `href?: string`：有 `href` 时渲染原生 `<a :href>`（不复用 `RouterLink`），无 `href` 时行为不变；Hero 次 CTA 改用它指向 `#flow`；② router 补 `scrollBehavior`：`savedPosition` 优先 → `to.hash` 返回 `{ el: to.hash, top: 72 }` → 其余 `{ top: 0 }`。两条都要做，前者修点击，后者修前进/后退与刷新 |
| S4 | `components/landing/LandingNav.vue` | 登录态用 `localStorage.getItem('luo-repair-token')` 硬编码键名（`TOKEN_KEY` 在 `@/api/request` 里），且没有管理员分支，登出后不响应。T2 §5.1 要求「用 `userStore.user?.role`，store 为空按消费者处理」 | 改 `import { isLoggedIn } from '@/api/request'` + `useUserStore()`；`loggedIn` 用 `computed`（依赖 `userStore.token`，登出即变）；CTA 目标 `userStore.user?.role === 'ADMIN' ? '/admin/rules' : '/assets'`。**不要**为了判断角色在 Landing 触发 `fetchMe()` |
| S5 | `LandingFeatures.vue` `.feature-tag`、`LandingFlow.vue` `.flow-num` | `--accent: #c18b4e` 当 12px / 18px 文字用，对白底实测 2.97:1，达不到 AA 4.5:1，连大字 3:1 都不到 | 文字改 `--ink-3`（5.78:1）或 `--accent-strong`（6.61:1）；`--accent` 只做描边、底色、装饰块，不做文字 |
| S6 | `LandingHeroPreview.vue` `.date-item.highlight` | 「电池到期」日期用 `--accent-strong`。`DESIGN.md` §12 第 6 条：「品牌琥珀未出现在 L1–L6、生命周期、表单反馈或红线对比中」 | 改中性强调（`--ink-1` + 600 字重）；若坚持表达「已过保」，用 `--status-expired-fg`，不许用琥珀 |
| S7 | `LandingPrivacy.vue` / `LandingFaq.vue` | ① 隐私第 3 条写「仅用于**本地**核验计算与档案查阅」——数据在后端 MySQL，不是本地；② FAQ 第 1 条答案出现「暂不支持汽车、家具、服装等其他类别」，T2 §7.3 明令这些品类不得出现 | ① 删「本地」二字；② 改为「其他类别暂不支持」，不带具体品类名 |
| S8 | `LandingNav.vue` `.nav-brand` | 品牌链接写 `<a href="/">`，点一下整页刷新 | 换 `RouterLink to="/"`，保留 `@click` 关移动菜单 |

修完先跑 `npm run build`，把 S0–S8 逐条写进汇报，再开始 §三。

---

## 三、范围

### 做

| # | 文件 | 动作 |
|---|---|---|
| 1 | `src/views/LoginView.vue` | 重写模板与样式，换成新设计系统；校验、错误聚焦、`?registered=1` 提示保留 |
| 2 | `src/views/RegisterView.vue` | 同上；验证码 60 秒倒计时、密码规则实时清单、`sessionStorage` 交接全部保留 |
| 3 | `src/components/auth/AuthAside.vue` | 新建：左栏「一句主张 + 一段说明 + 一张静态保修卡」 |
| 4 | `src/components/auth/AuthShell.vue` | 新建：左右分栏外壳 + 顶部品牌链接 + 移动端紧凑头 |
| 5 | `src/components/base/AppInput.vue` / `AppTextarea.vue` / `AppSelect.vue` | 增加 `describedBy?: string`，绑定到 `aria-describedby`（`AppField` 的 `described-by` slot prop 现在没有消费方，T3 是第一个用它的页面） |
| 6 | `src/components/landing/LandingHeroPreview.vue` | 增加 `density?: 'default' \| 'compact'`，供左栏复用；**只加尺寸变体，不改内容与「示例」标记** |
| 7 | 删除 `src/components/AuthLayout.vue`、`src/components/FormField.vue`、`src/styles/auth.css` | 确认全仓无引用后删除，少三个死文件 |

### 不做（越界即返工）

- 不改 `/assets`、详情、表单、核验、记录、管理端任何一页（T4–T5 负责）
- 不改 `src/api/**`、`src/stores/user.ts`、`src/api/request.ts`
- 不改 `DESIGN.md` / `RULES.md` / `AGENTS.md` / 本单
- 不新增依赖（表单库、图标库、校验库、动画库一律不加）
- 不用任何图片、Web Font、第三方脚本
- 不做「记住我」「忘记密码」「第三方登录」，后端不支持
- 不改后端、不执行 DDL/DML、不用 Docker、不用 `git diff` / `git log`

---

## 四、路由与落点

### 4.1 路由不动

`/login`、`/register` 保持现在的 path / name / 无 `meta`。`afterEach` 已按 `meta.title` 出标题，**不要**给这两条加 `title`（会变成「登录 · 保修决策助手」，与其他页不一致的写法另说，本轮不动）。

两页**不套 `AppLayout`**，走 `AuthShell` 自己的整页布局。

### 4.2 登录成功落点（`DESIGN.md` §0）

```ts
// 合法 redirect 优先；否则按角色
function safeRedirect(raw: unknown): string | null {
  if (typeof raw !== 'string') return null
  if (!raw.startsWith('/') || raw.startsWith('//')) return null // 挡掉 //evil.com
  return raw
}

const target =
  safeRedirect(route.query.redirect) ??
  (userStore.user?.role === 'ADMIN' ? '/admin/rules' : '/assets')
await router.replace(target)
```

当前代码默认 `'/'`。T2 把 `/` 从「重定向到 `/assets`」改成了 Landing，**这条默认值已经变成「登录完被送回首页」**，必须改掉。这是 T2 路由改动带出的回归，本单负责收口。

### 4.3 注册成功落点

保持现状：`sessionStorage.setItem('auth.pendingAccount', account)` → `router.replace({ path: '/login', query: { registered: '1' } })`。邮箱不放进 URL。

---

## 五、页面结构

### 5.1 桌面（≥ 960px）：5 / 7 分栏

| 位置 | 内容 |
|---|---|
| 左 5 份 | 一张静态保修卡（复用 `LandingHeroPreview`，`density="compact"`，必须带「示例」标记）+ 一句主张 + 一段说明 |
| 右 7 份 | 表单区，最大宽 400px；顶部「返回首页」品牌链接（`BrandMark` + `BRAND_NAME`） |

左栏文案（照抄，不要扩写）：

- 主张：**先确认保修，再决定修还是换。**
- 说明：**同一件物品，整机和部件的保修期限可能不同。录清购买日期与部件，再对照规则看结论。**

禁止在左栏出现：三张卖点卡、图标阵列、评分、用户数、「他们都在用」。

### 5.2 移动（< 960px）

隐藏左栏，只保留：顶部一行紧凑品牌头（`BrandMark` + `BRAND_NAME`，点击回 `/`）+ 表单。表单宽度 100%，`max-width: 400px` 居中，左右内边距 16px。

### 5.3 登录表单

| 字段 | 类型 | 约束 |
|---|---|---|
| 登录邮箱 | `AppInput type="email"` | `autocomplete="username"`、`inputmode="email"`、`maxlength=254`、必填、格式校验（沿用现有 `EMAIL_RE`） |
| 密码 | `AppInput type="password"` | `autocomplete="current-password"`、必填、不校验强度 |

- 两个字段都用 `AppField` 包裹（`label`、`forId`、`required`、`:error`），并把 slot 的 `described-by` 绑到 `AppInput` 的 `describedBy`
- 顶部 `role="alert"` 错误条只在接口报错时出现；`?registered=1` 时显示 `role="status"` 的成功提示，**不抢焦点**
- 提交按钮 `AppButton type="submit" :loading="submitting" block`，`<fieldset :disabled="submitting">` 保留
- 首次聚焦：有 `pendingAccount` 时聚焦密码，否则聚焦邮箱
- 页脚一行：`还没有账号？创建一个` → `/register`

### 5.4 注册表单

| 字段 | 类型 | 约束 |
|---|---|---|
| 登录邮箱 | `AppInput type="email"` | 同登录 |
| 邮箱验证码 | `AppInput inputmode="numeric" maxlength="6"` + 右侧「获取验证码」按钮 | 6 位数字；按钮 40px 高，与输入框底对齐 |
| 密码 | `AppInput type="password"` | 8–64 位且同时含字母与数字（`PASSWORD_RE` 不变） |
| 确认密码 | `AppInput type="password"` | 与密码一致；改密码后同步重算 |
| 昵称 | `AppInput` | 选填，≤ 64 字符、非唯一 |

- 密码规则清单三项（≥ 8 位 / 含字母 / 含数字）：**文字 + 对勾/短横**，已满足用 `--feedback-success`，未满足用 `--ink-3`；不允许只用颜色区分，每项后面必须有「已满足 / 未满足」文字或等价表达
- 验证码按钮三态：`获取验证码` → `发送中…`（禁用）→ `{n}s 后重发`（禁用）；归零恢复可点
- 倒计时数字**不加** `aria-live`（每秒播报会打断读屏）；归零时用一个 `role="status"` 的句子播报一次「可以重新发送验证码」
- 发送失败走顶部 `role="alert"`，文案用后端 message
- 页脚一行：`已有账号？去登录` → `/login`

### 5.5 表单通用

- 输入框高度 40px（`AppInput` 默认），圆角 `--radius-sm`
- 字段间距 16px，字段组与按钮间距 24px
- 错误文案 12px，`--feedback-danger`，挂在字段下方，不弹 toast
- 提交中：按钮 loading + 全表单 `disabled`，防重复提交
- `novalidate` 保留，校验全部自己写

---

## 六、文案与「去 AI 味」

### 6.1 禁用（两页 grep 必须为 0）

T2 §7.1 全表照旧：`100+ 品牌`、`官方政策实时匹配`、`最优性价比`、`科学测算`、`智能匹配`、`一键解决`、`实时同步`、`全面保障`、`权威认证`、`赋能`、`一站式`、`打造`、`全方位`、`不仅……更……`、`开启旅程`、`立即体验`、`智能管家`、`AI`、`到期提醒`。

另外三个是旧 `AuthLayout` 带进来的，也必须清零：`智能维保决策`、`智能测算`、`避坑省心`。

### 6.2 语气

- 按钮写动作：`登录`、`注册`、`获取验证码`、`返回首页`
- 不写「欢迎回来！」「开启你的专属…」「只需一步」
- 错误文案说清「哪里错了、怎么改」，不写「操作失败」

### 6.3 标题与副标题

- 登录：`登录` / `进入你的设备档案，继续上一次的核验`
- 注册：`注册账号` / `用邮箱接收验证码，密码只保存哈希`

---

## 七、视觉与响应式

- 只用 `tokens.css` 的令牌；两页的尺寸（分栏比例、400px、96px 内边距）可写裸数值，**颜色一律走令牌**
- 页面底色 `--paper`，表单区一块 `--surface` + 1px `--line` + `--radius-lg`，**不加阴影**（`DESIGN.md` §3.6）
- 禁止：光晕、渐变、毛玻璃、装饰插画、悬浮阴影、入场动画序列（旧 `AuthLayout` 的 `auth-ambient-glow` 两处必须消失）
- 375 / 768 / 1024 / 1440 四档无横向滚动；200% 缩放不裁切
- 焦点视觉沿用 `base.css` 的 `:focus-visible`（2px `--brand` + 3px `--brand-ring`），不要自己再写一套

---

## 八、可访问性

- 每个输入都有可见 `<label>`（`AppField` 已实现），不要用 placeholder 代替 label
- 错误字段 `aria-invalid="true"` + `aria-describedby` 指向错误文案；错误出现后焦点移到顶部 alert
- 提交按钮 loading 时 `aria-busy="true"`
- 密码规则清单用 `<ul>`，每项文本自带状态词，读屏可独立理解
- 全页 Tab 顺序：品牌链接 → 邮箱 → 验证码 → 获取验证码 → 密码 → 确认密码 → 昵称 → 提交 → 页脚链接

---

## 九、验收

### 9.1 构建与静态检查

0. `docs/task/T3-baseline.sha256` 与 `T3-final.sha256` 的 `Compare-Object` 结果，逐条对应到本单条目（见 S0）
1. `npm run build`（含 `vue-tsc`）通过
2. `npm run lint` 通过
3. `Select-String -Path src\components\auth,src\views\LoginView.vue,src\views\RegisterView.vue -Pattern 'auth.css|AuthLayout|FormField'` 结果为 0（旧体系已拔干净）
4. 全仓 `Select-String -Path src -Pattern 'AuthLayout|FormField|styles/auth.css'` 结果为 0（含删除是否彻底）
5. `Select-String -Path src\components,src\views,src\router,src\styles -Pattern 'P4'` 为 0
6. `Select-String -Path src\components,src\views -Pattern 'alert\('` 为 0
7. 禁用词扫描为 0（§6.1 全表）
8. 两页与 `components/auth/**` 内无字面色值（`#[0-9a-f]{3,8}` / `rgba(`），无 `box-shadow`
9. 依赖不变：`package.json` 无新增
10. `Select-String -Path src\components\landing,src\views\LandingView.vue -Pattern 'box-shadow'` 为 0（S1 收口）
11. `Select-String -Path src\components\landing,src\views\LandingView.vue -Pattern 'background-color: var\(--surface\)'` 计数 ≤ 2（S2 收口）

### 9.2 路由与行为用例（8 条）

| # | 操作 | 预期 |
|---|---|---|
| 1 | 未登录访问 `/assets` | 跳 `/login?redirect=/assets` |
| 2 | 在该页登录消费者账号 | 回 `/assets` |
| 3 | 未登录直接访问 `/login` 后登录消费者账号 | 落到 `/assets`（**不是 `/`**） |
| 4 | 登录管理员账号（无 redirect） | 落到 `/admin/rules` |
| 5 | 访问 `/login?redirect=//evil.com` 后登录 | 忽略非法 redirect，按角色落 `/assets` |
| 6 | 注册成功 | `/login?registered=1`，邮箱已预填，光标在密码框 |
| 7 | 验证码：点「获取验证码」 | 按钮变 `发送中…` → `60s 后重发`，逐秒递减，归零恢复；期间不可重复点击 |
| 8 | 已登录状态直接访问 `/login` | 仍可打开（不强制跳走），但提交后按 §4.2 落点；**不得出现来回弹跳** |

### 9.3 视觉与交互

9. 四宽度截图：375 / 768 / 1024 / 1440，登录与注册各 1 张（共 8 张）
10. 三个状态截图：字段级错误（邮箱格式错 + 密码为空）、接口报错（顶部 alert）、验证码倒计时中
11. 键盘：Tab 顺序按 §八 逐项走一遍，回车可提交，焦点环可见
12. 200% 缩放：1440 下缩放到 200%，表单不裁切、不横向滚动（截图或说明）
13. Console 无报错、无 Vue warning
14. 首屏无图片请求、无 Web Font 请求

### 9.4 交付附件

- S0–S8 逐条说明 + 命令输出摘要
- 8 条路由用例结果表
- 截图路径清单
- 与 `DESIGN.md` 的偏差、遗留问题
- 无法截图时如实写明原因与需人工验收项，**不得虚构路径或复用 T1/T2 的旧图**

---

## 十、绝对禁止

- 改 `DESIGN.md` / `RULES.md` / `AGENTS.md` / 本单
- 改 T4–T5 负责的页面、`api/**`、`stores/user.ts`、`request.ts`
- 新增依赖、图片、Web Font、第三方脚本
- 引入 UI 库、图标库、表单校验库
- 用 `alert()` / `confirm()`；用 emoji 当图标
- 把 `--accent*` 用在结论色、生命周期、表单反馈上
- 为了让页面「更饱满」编造数据、用户量、合作品牌、认证
- 保留 `AuthLayout.vue` / `FormField.vue` / `auth.css` 任何一个文件（确认无引用后必须删）

---

## 十一、交付汇报格式

```
T3-01 交付

S0 基线：baseline/final 差异 <列出变化文件 + 对应条目>
S1–S8：<逐条 完成/未完成 + 一句说明>

登录页：<结构 / 落点 / 校验 三项自检>
注册页：<验证码三态 / 密码规则清单 / 预填 三项自检>
旧体系清理：<AuthLayout / FormField / auth.css 删除结果>

构建：npm run build <通过/失败>；npm run lint <通过/失败>
静态检查：<§9.1 第 3–11 条结果>
路由用例：<8 条结果表>
截图：<四宽度 + 三状态 路径>

与 DESIGN.md 的偏差：<逐条，没有写「无」>
遗留问题：<逐条>
```

汇报末尾附一句：本轮是否新增了任何依赖 / 图片 / 字体。没有就写「均未新增」。
