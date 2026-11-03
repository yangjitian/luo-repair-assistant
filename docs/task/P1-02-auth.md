# P1-02 · 认证模块：视觉重构 + 前后端联调

> 本单有两件事，缺一不可：**把登录 / 注册页重做成「档案」质感的成品页**，以及**把这套认证链路真正跑通并留下联调记录**。
> 只改样式不联调 = 没做完；只联调不改样式 = 上一版已经做过了。
> 开工前请完整读完本单，再按 §3 的顺序分阶段执行。

## 0. 目标

1. 认证两页达到「截图可以直接放进答辩 PPT 首页」的水准
2. 注册 → 登录 → 进首页 → 刷新保持 → 登出，全链路在真实数据库与 Redis 上跑通，13 条用例逐条有记录

## 1. 现状（请自行核对，不要凭本单猜测）

**后端已实现且逻辑正确，本单只改 2 处（§4.1）：**

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/v1/auth/register` | 只能注册 CONSUMER，成功不签发令牌 |
| POST | `/api/v1/auth/login` | 返回 `{ token, expiresIn, user }`，写入 Redis 单会话 |
| POST | `/api/v1/auth/logout` | 删除 Redis 登录态 |
| GET | `/api/v1/auth/me` | 当前用户，手机号在 VO 层脱敏 |

- 统一返回 `BaseResponse<T>{ code, message, data }`
- `AuthInterceptor` 拦全部路径 + 白名单放行，校验顺序：JWT 签名有效期 → Redis 令牌比对 → `/api/v1/admin/**` 角色
- 端口 8081；CORS 白名单 `http://localhost:5171`

**前端已实现：** `api/request.ts`（fetch 封装、`ApiError`、401 统一处理）、`api/auth.ts`、`stores/user.ts`、`router/index.ts`（`requiresAuth` 守卫）、两个 `views`、`styles/auth.css`；Vite 固定端口 5171（`strictPort: true`）。

**现有页面的问题：**
1. 居中 380px 白卡，没有品牌区，与任意模板站无法区分
2. 主色是默认蓝 `#2563eb`，与产品调性无关
3. 没有字段级校验，错误只有顶部一行文字
4. 密码不能切换可见性，注册要盲输两遍
5. 加载态只换按钮文字，宽度会跳动
6. 没有响应式降级、动效、键盘焦点样式

## 2. 设计方向：摊开的档案夹

不是「左边放个插画、右边放个表单」的通用分栏，而是把整页做成**一份摊开的档案**：左封面（深墨布面）、右内页（暖纸）、中间一列**活页装订孔**。

三个记忆点，缺一个这套设计就不成立：

| 记忆点 | 作用 |
|---|---|
| **活页装订孔** | 用一排 10px 圆孔把两栏「物理」缝在一起，一眼看出这不是普通分栏 |
| **保修时间轴卡** | 左栏不是文案堆砌，而是产品输出的真实形态：起算日 → 到期日 + 剩余天数 |
| **档案编号与日期戳** | `LUO-2026-0417` 与倾斜的「已核验」戳，提供纸质文书的细节密度 |

**三条硬性约束：**

- **不用**光晕渐变、玻璃拟态、彩色投影、卡通插画、超过 16px 的大圆角
- **不引**外部字体、图标库、UI 组件库；图标一律内联 SVG（1.5px 线宽）
- 页面上每一处颜色都必须来自 §2.2 的令牌，**禁止裸色值**

### 2.1 为什么是墨蓝，不是绿色

绿 / 琥珀 / 红在本系统里是**结论语义**（在保、信息不足、过保）。品牌色一旦占用绿色，将来「在保」的绿色标签会和主按钮撞在一起，整套色彩体系就废了。墨蓝安全，且天然带「官方 / 档案」的调性。

### 2.2 设计令牌

写入 `src/styles/tokens.css` 的 `:root`，全局唯一来源。

```css
--paper:        #F3F0E9;   /* 页面底色，暖纸 */
--surface:      #FFFFFF;
--aside:        #14212B;   /* 左封面，深墨 */

--ink-1:        #16202B;   /* 标题 */
--ink-2:        #3D4C5C;   /* 正文 */
--ink-3:        #5D6B78;   /* 辅助、占位符（对纸底 4.9:1） */
--on-aside-1:   #F2EFE9;
--on-aside-2:   rgba(242, 239, 233, 0.62);

--brand:        #1B3A57;
--brand-hover:  #142C43;
--brand-ring:   rgba(27, 58, 87, 0.14);
--accent:       #A8763F;   /* 铜：仅用于编号、时间轴、印记、焦点环 */

--line:         #E1D9CC;
--line-strong:  #CFC5B4;

--danger:       #B42318;
--danger-bg:    #FCF2F0;
--danger-ring:  rgba(180, 35, 24, 0.12);
--success:      #1B6B4F;
--success-bg:   #EFF7F2;

--radius-sm:    8px;
--radius-md:    10px;
--radius-lg:    14px;
--shadow-card:  0 1px 2px rgba(22,32,43,.04), 0 12px 32px -12px rgba(22,32,43,.16);
--shadow-btn:   0 1px 2px rgba(22,32,43,.10);
--shadow-btn-hover: 0 6px 18px -6px rgba(22,32,43,.28);
--ease:         cubic-bezier(.22,.61,.36,1);
--font-sans:    "PingFang SC","HarmonyOS Sans SC","Noto Sans SC","Microsoft YaHei",
                system-ui,-apple-system,"Segoe UI",sans-serif;
```

### 2.3 布局

```text
≥900px
┌────────────────────────────┬──────────────────────────────────┐
│ 深墨封面 46%（max 620）    │ 暖纸内页                          │
│                            │                                  │
│ ◆ 保修决策助手         ●   │ 身份核验                  01 / 01 │
│ 档案编号 · LUO-2026-0417 ● │ ──────────────────────────────── │
│                        ●   │                                  │
│ 先确认保修，           ●   │  登录                             │
│ 再决定修还是换         ●   │  进入你的设备档案                  │
│                        ●   │                                  │
│ 录入购买日期与故障现象，    │  登录邮箱                         │
│ 按品牌政策逐级核验。       │  ┌────────────────────────┐      │
│                            │  └────────────────────────┘      │
│ ┌ 保修核验 · 示例 ───────┐ │  密码                            │
│ │ 小米 14 Pro            │ │  ┌────────────────────┐ ◉ ┐     │
│ │ 3872****91             │ │  └────────────────────┘   ┘     │
│ │ ●━━━━━━━━━○            │ │                                  │
│ │ 2025-03-12   2026-03-12│ │  [        登 录        ]         │
│ │ ● 整机在保 · 剩余 237 天│ │                                  │
│ └────────────────────────┘ │  还没有账号？创建一个             │
│                            │                                  │
│ © 2026 毕业设计      已核验戳│                                 │
└────────────────────────────┴──────────────────────────────────┘
```

- 外层：`display: grid; grid-template-columns: minmax(420px, 46%) 1fr; min-height: 100dvh;`
- 左封面：`padding: 56px 56px 40px; display: flex; flex-direction: column; position: relative;`
- 右内页：`display: grid; place-items: center; padding: 48px 24px; position: relative;`
- 表单容器：`width: 100%; max-width: 392px;` —— **不套卡片、不加投影**，直接落在纸面上

### 2.4 左封面（自上而下）

1. **品牌行**：24×24 内联 SVG（圆角方形描边 + 内部对勾，1.5px `--accent`）+「保修决策助手」14px / 500 / `--on-aside-1`
2. **档案编号**：`档案编号 · LUO-2026-0417`，11px / `rgba(242,239,233,0.45)` / 字距 0.06em / 距品牌行 10px，数字用 `font-variant-numeric: tabular-nums`
3. **主张**（距编号 40px）：`先确认保修，` / `再决定修还是换`
   - 34px / 600 / 1.35 / `--on-aside-1` / letter-spacing -0.02em
4. **说明**（距主张 20px）：
   `录入购买日期、购买渠道与故障现象，系统按品牌政策逐级核验，给出「在保 / 过保 / 需人工确认」的结论与下一步。`
   - 15px / 400 / 1.75 / `--on-aside-2` / 最大宽 360px
5. **保修核验卡**（`margin-top: auto`，距说明至少 40px）
   - 背景 `rgba(255,255,255,.05)`、边框 1px `rgba(255,255,255,.12)`、圆角 `--radius-lg`、内边距 20px
   - 内容：
     ```text
     保修核验 · 示例            11px  #9FAAB4
     小米 14 Pro                15px / 500 / --on-aside-1
     3872****91                 12px  #9FAAB4  tabular-nums
     ─────────────────────────  1px rgba(255,255,255,.10)
     ●━━━━━━━━━━○               时间轴，见下
     2025-03-12   2026-03-12    11px  #9FAAB4
     ● 整机在保 · 剩余 237 天     11px pill
     ```
   - **时间轴**：轨道 2px `rgba(255,255,255,.14)`；已完成段 `--accent`，宽度 35%；左端 7px 实心 `--accent` 圆点，右端 7px 空心圆（描边 `rgba(255,255,255,.4)`）
   - **状态 pill**：底 `rgba(111,191,158,.14)`、字 `#7FD1A9`、圆点 5px、圆角 999px
6. **日期戳**（`position: absolute; right: 56px; bottom: 48px;`）
   - 88×88 圆形，边框 1.5px `--accent`，`transform: rotate(-7deg)`，整体 `opacity: .45`
   - 两行居中：`已核验` 13px / `2026.10.28` 11px，字距 0.1em
7. **页脚**（左下角，与日期戳同一水平带）：`© 2026 毕业设计 · 结论为初步判断，最终以品牌售后检测为准`
   - 11px / `rgba(242,239,233,.45)` / 最大宽 300px

**装饰底线**：不加图片、不加渐变光斑。质感靠留白、字号层级和那一列装订孔建立。

### 2.5 活页装订孔

- 绝对定位在左封面内：`right: 14px; top: 56px; bottom: 56px;`
- 结构：`display: flex; flex-direction: column; justify-content: space-between;`
- 单个：10×10 圆，`background: var(--paper)`，`opacity: .85`，`box-shadow: inset 0 0 0 1px rgba(20,33,43,.25)`，共 **6 个**
- 视觉逻辑：孔透出纸色，看起来是打在深色封面上的装订孔
- `< 900px` 单列时 `display: none`

### 2.6 右内页

**页眉**（`position: absolute; top: 40px; left: 56px; right: 56px;`，`<900px` 隐藏）：

- 左：`身份核验` 11px / `--ink-3` / 字距 0.18em
- 右：`01 / 01` 11px / `--ink-3` / `tabular-nums`
- 下方 1px `--line` 细线，左右边界对齐表单容器

**表单区：**

| 元素 | 规格 |
|---|---|
| 标题 | 30px / 600 / `--ink-1` / letter-spacing -0.02em |
| 副标题 | 14px / 400 / `--ink-3` / 距标题 8px / 距表单 32px |
| 分组标题（仅注册页） | `01 账号` / `02 资料（选填）`：数字 `--accent` 12px，文本 `--ink-3` 12px，右侧延伸 1px `--line` 至容器右边界；组间距 28px |
| label | 13px / 500 / `--ink-2` / 距 input 8px |
| input | 高 46px / padding 0 14px / 14px / `--ink-1` / 圆角 `--radius-md` / 边框 1px `--line` / 底色 `--surface` |
| input:focus | 边框 `--brand` + `box-shadow: 0 0 0 3px var(--brand-ring)` |
| input 错误 | 边框 `--danger` + `box-shadow: 0 0 0 3px var(--danger-ring)` |
| hint / error | 12px / 距 input 6px；hint `--ink-3`，error `--danger` |
| 字段间距 | 20px |
| 主按钮 | 高 46px / 全宽 / 15px / 500 / 底 `--brand` / 白字 / 圆角 `--radius-md` / `box-shadow: var(--shadow-btn)` |
| hover | 底 `--brand-hover` + `translateY(-1px)` + `var(--shadow-btn-hover)` |
| active | `translateY(0)`，阴影收回 |
| disabled | `opacity: .55`，`cursor: not-allowed`，**尺寸不变** |
| 页脚 | 13px / `--ink-3` / 距按钮 24px / 居中；链接 `--brand`，hover 下划线 |

**文案（逐字使用，不要改写）：**

| 位置 | 登录页 | 注册页 |
|---|---|---|
| 标题 | 登录 | 创建账号 |
| 副标题 | 进入你的设备档案，继续上一次的核验 | 一个邮箱就够了，30 秒完成 |
| 主按钮 | 登录 | 注册 |
| 页脚 | 还没有账号？创建一个 | 已有账号？返回登录 |

### 2.7 字段与校验

**登录页**：登录邮箱、密码。
**注册页**：登录邮箱、密码、确认密码、昵称（选填）。

密码框右侧有可见性切换按钮：20×20 内联 SVG，`type="button"`，`aria-label` 在「显示密码 / 隐藏密码」间切换。

**校验时机**：失焦校验单字段；提交时全量校验；校验不过不发请求。**最终以后端返回为准**，后端文案原样展示在顶部提示条。

| 字段 | 规则 | 错误文案 |
|---|---|---|
| 登录邮箱 | 非空 | 请输入登录邮箱 |
| 登录邮箱 | `/^[^\s@]+@[^\s@]+\.[^\s@]+$/` | 邮箱格式不正确 |
| 登录邮箱 | ≤ 254 | 邮箱不能超过 254 个字符 |
| 密码 | 非空 | 请输入密码 |
| 密码（注册） | 8–64 位，且同时含字母与数字 | 密码需为 8-64 位，且包含字母和数字 |
| 确认密码 | 与密码一致 | 两次输入的密码不一致 |
| 昵称 | ≤ 64 | 昵称不能超过 64 个字符 |

**注册页密码规则清单**（密码框下方，12px，三条竖排）：

- `至少 8 位` / `包含字母` / `包含数字`
- 满足：前置实心对勾 + `--success`；未满足：前置空心圆点 + `--ink-3`
- 实时更新，不阻塞输入

### 2.8 状态设计

| 状态 | 表现 |
|---|---|
| 聚焦 | input 边框 + 3px 光环；键盘 Tab 到按钮/链接时 `outline: 2px solid var(--accent); outline-offset: 2px` |
| 字段错误 | 边框转红、下方错误文案、`aria-invalid="true"`、`aria-describedby` 指向错误 id |
| 提交中 | 按钮左侧 14px spinner（2px 圆环，`border-top-color:#fff`，700ms 线性旋转），**文案与宽度都不变**；输入框全部 `disabled`；按钮 `aria-busy="true"` |
| 服务端错误 | 表单顶部提示条：`--danger-bg` 底 + 左侧 3px `--danger` 竖线 + 13px 文案 + `role="alert"`；出现后焦点移到提示条（`tabindex="-1"`） |
| 注册成功（登录页） | 顶部提示条：`--success-bg` 底 + 3px `--success` 竖线，文案「注册成功，用刚才的邮箱登录」 |
| 注册完成 | 跳 `/login?registered=1`，不自动登录 |

- 防重复提交：`submitting` 为真直接 return（保留现有逻辑）
- 注册成功预填：把邮箱写入 `sessionStorage` 的 `auth.pendingAccount`，登录页 `onMounted` 读取一次后立即 `removeItem`，用于预填并 focus 密码框。**不要把邮箱放进 URL query**（会留在浏览器历史）

### 2.9 动效

- 表单容器：`opacity 0→1` + `translateY(8px)→0`，300ms，`var(--ease)`
- 左封面元素依次入场，延迟 0 / 60 / 120 / 180ms
- 保修卡：`translateY(12px)→0` + 淡入，延迟 120ms
- 日期戳：`scale(1.15)→1` + 淡入，延迟 420ms，200ms —— 制造「盖章」的收尾感
- 全部包在 `@media (prefers-reduced-motion: no-preference)` 内；`reduce` 时一律不加动效

### 2.10 响应式

| 断点 | 表现 |
|---|---|
| ≥1180px | 左栏 46%，padding 56px |
| 900–1179px | 左栏 42%，padding 40px，主张降到 28px，隐藏日期戳 |
| <900px | 单列：左栏收缩为 72px 高顶部深色条（只留品牌行，`padding: 0 20px`），隐藏编号、主张、说明、保修卡、日期戳、页脚、页眉、装订孔；表单在纸底居中，padding 40px 20px |
| <560px | 标题 26px；input 与按钮降为 44px；表单 padding 24px 16px |

必须在 375 / 768 / 1024 / 1440 四个宽度检查：无横向滚动、无截断、无重叠。

### 2.11 可访问性

- 每个 input 都有 `<label for>` 绑定
- 错误态：`aria-invalid="true"` + `aria-describedby` 指向错误文案
- 提示条：`role="alert"`，`tabindex="-1"` 可聚焦
- 触控目标 ≥ 44px
- 正文对比度 ≥ 4.5:1，大标题 ≥ 3:1
- Tab 顺序：邮箱 → 密码（→ 确认密码 → 昵称）→ 提交 → 页脚链接；Enter 可提交

## 3. 执行顺序（分三段，每段结束停下汇报）

| 阶段 | 内容 | 出口条件 |
|---|---|---|
| A | 后端 2 处小改（§4.1） | `mvn clean verify` 全绿 |
| B | 前端视觉重构（§5） | `npm run build` 通过 |
| C | 前后端联调（§4.2–4.5） | 13 条用例全部记录 |

不要跨阶段并行：B 阶段改的是同一批文件，C 阶段要验证的正是 B 的产物。

## 4. 后端改动与联调

### 4.1 必须改的 2 处

**（1）注册密码规则**

`RegisterRequest.password`：把现有的 `@Size(min = 8, max = 64, ...)` **替换**为

```java
@Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,64}$",
         message = "密码需为 8-64 位，且同时包含字母和数字")
```

保留 `@NotBlank`。**不要同时保留 `@Size`**，否则两个注解会给出互相矛盾的提示。

**（2）管理员种子账号**

`init.sql` 目前没有任何 `INSERT`，导致 `/api/v1/admin/**` 的 403 分支无法验证。

- 在 `sys_user` 建表语句之后追加一行 ADMIN 账号：`user_account = 'admin@luo.local'`，初始口令 `Admin@123456`
- BCrypt 哈希必须用项目里的 `BCryptPasswordEncoder`（strength 10）真实生成后回填，**不要手写或从网上复制**，更不要写明文
- 文件头变更记录追加一行 `R3`，写明「新增管理员种子账号」
- 同步在 `RULES.md` §6 补一句：该初始口令仅用于本地演示，部署前必须更换

### 4.2 联调环境与顺序

1. 人类在云库手动执行 `init.sql`（Agent **不得**执行任何 DDL、清库、`TRUNCATE`）
2. 确认 `application-local.yml` 中数据源与 Redis 可用（Agent 不得读取或修改其中的敏感项）
3. 启动后端：`mvn spring-boot:run -Dspring-boot.run.profiles=local`，确认 8081 监听
4. 启动前端：`npm run dev`，确认 5171（`strictPort`，端口被占会直接失败，不会静默换端口）
5. 打开 `http://localhost:5171/login`

### 4.3 联调用例（13 条，逐条记录）

| # | 场景 | 操作 | 预期 |
|---|---|---|---|
| 1 | 注册新邮箱 | `it_zhang@example.com` / `abc12345` | 200，`data.userAccount` 为小写，`role=CONSUMER` |
| 2 | 重复注册（大写形式） | `IT_ZHANG@example.com` | 400，「该邮箱已被注册」 |
| 3 | 注册弱密码 | `abc123`（6 位） | 400，密码规则文案 |
| 4 | 注册纯字母密码 | `abcdefgh` | 400，密码规则文案 |
| 5 | 登录成功 | 用例 1 的账号 | 200，返回 `token` 与 `expiresIn≈604800` |
| 6 | 登录密码错误 | 正确邮箱 + 错密码 | 401，「用户名或密码错误」；页面不跳转、输入不清空 |
| 7 | 携带令牌取当前用户 | `GET /me` + `Authorization: Bearer <token>` | 200，手机号已脱敏 |
| 8 | 不带令牌取当前用户 | `GET /me` | 401，「未登录」 |
| 9 | 伪造令牌 | `Bearer abc.def.ghi` | 401 |
| 10 | 登出后复用旧令牌 | logout 后再 `GET /me` | 401，「登录状态已失效」 |
| 11 | 单会话互踢 | 同账号二次登录后用第一次的令牌 | 401 |
| 12 | CORS 预检 | 浏览器发起跨域请求 | 响应带 `Access-Control-Allow-Origin: http://localhost:5171`，预检不被 401 拦截 |
| 13 | 管理员越权 | CONSUMER 令牌访问任一 `/api/v1/admin/**` | 403，「该接口仅管理员可访问」 |

> 用例 13 需要 `/api/v1/admin/**` 下存在至少一个接口。若当前没有，用临时探针接口验证后删除，或在该行注明「无接口可验，已用拦截器单元测试替代」。

### 4.4 已知风险点（联调时重点看）

1. **`LOGIN_FAILED` 的码值是 401**
   `request.ts` 的 401 分支会**无条件**执行 `clearToken()`。登录请求虽已传 `auth: false`，但 `clearToken()` 不看这个标志——用户在已登录状态下到 `/login` 输错一次密码，会被静默登出。
   建议在本单内一并修掉：仅在 `auth === true` 时才清令牌。

2. **密码规则改动会与前端提示打架**
   `RegisterView.vue` 现在只校验长度。后端改了前端不同步，会出现「前端放行、后端报错」的割裂。两处必须同口径、同文案。

3. **`init.sql` 的 admin 哈希必须真实生成**
   手写的 BCrypt 字符串格式可能对、校验却永远失败，排查成本很高。

4. **端口**
   前端 BASE_URL 默认 `http://localhost:8081`，后端 CORS 白名单写死 5171。任何一端改端口，另一端要同步，否则表现为「浏览器报 CORS、后端日志里没有任何请求」。

### 4.5 联调记录表（交付时必须填满）

| # | 用例 | 实际结果 | 通过 | 备注 |
|---|---|---|---|---|
| 1 | 注册新邮箱 | | ☐ | |
| 2 | 重复注册 | | ☐ | |
| 3 | 弱密码 | | ☐ | |
| 4 | 纯字母密码 | | ☐ | |
| 5 | 登录成功 | | ☐ | |
| 6 | 密码错误 | | ☐ | |
| 7 | 带令牌 /me | | ☐ | |
| 8 | 无令牌 /me | | ☐ | |
| 9 | 伪造令牌 | | ☐ | |
| 10 | 登出后旧令牌 | | ☐ | |
| 11 | 单会话互踢 | | ☐ | |
| 12 | CORS 预检 | | ☐ | |
| 13 | 管理员越权 | | ☐ | |

## 5. 前端实现要求

| 文件 | 动作 |
|---|---|
| `src/styles/tokens.css` | **新增**。`:root` 令牌 + 最小 reset（`box-sizing`、`margin`、body 字体与底色、`#app{min-height:100dvh}`、`-webkit-font-smoothing`）。不要引入 normalize / reset.css |
| `src/main.ts` | 在 `createApp` 前 `import './styles/tokens.css'`（只加这一行） |
| `src/styles/auth.css` | **整体重写**。只放认证页样式，类名统一 `auth-` 前缀，禁止全局元素选择器 |
| `src/components/AuthLayout.vue` | **新增**。左封面结构（品牌、编号、主张、说明、保修卡、日期戳、页脚、装订孔）+ 右内页页眉 + `<slot />` |
| `src/components/FormField.vue` | **新增**。封装 label + input + hint + error + 密码可见切换。props：`id`、`label`、`modelValue`、`type`、`autocomplete`、`placeholder`、`hint`、`error`；emits：`update:modelValue`、`blur` |
| `src/views/LoginView.vue` | 重写 template；script 增加字段级错误、焦点管理、`sessionStorage` 预填。`userStore.login` 调用方式不变 |
| `src/views/RegisterView.vue` | 重写 template；script 增加字段级错误、密码规则实时判断、分组标题。`userStore.register` 调用方式不变 |
| `src/App.vue` | 确认只剩 `<RouterView />`；残留的脚手架 header / nav / logo / 全局样式一并删除 |
| `src/api/request.ts` | **仅允许 §4.4 第 1 条那一处修正**（`clearToken()` 前加 `auth` 判断），其余不动 |

**禁止改动**：`api/auth.ts`、`api/types.ts`、`stores/user.ts`、`router/index.ts` 的对外行为。若确需改动，先停下说明理由。

## 6. 明确不做

- 不引入 Element Plus / Naive UI / Ant Design Vue / Tailwind / UnoCSS 等任何 UI 或 CSS 框架
- 不引入外部字体、CDN 资源、图标库（图标全部内联 SVG）
- 不做「忘记密码」、邮箱验证码、图形验证码、第三方登录、暗色模式、多语言
- 不改接口路径与返回结构，不动 JWT / Redis / 拦截器逻辑
- 不做首页（`HomeView`）、商品档案、规则库的视觉改造
- 不执行任何 DDL、不清库；不连接本项目之外的数据库或 Redis

## 7. 验收标准

**功能与联调**

1. §4.3 的 13 条用例全部跑过，§4.5 记录表填满
2. 注册 → 登录 → 进首页 → 刷新保持 → 登出，全链路无阻断
3. 密码错误时页面不跳转、不清空已填内容
4. 注册成功跳 `/login?registered=1`，显示成功条，邮箱已预填，焦点在密码框
5. 提交过程中重复点击不会发出第二次请求

**视觉**

6. 1440px 下与 §2.3 布局一致：左封面深墨、右内页纸底、两栏之间有 6 个装订孔
7. 页面所有颜色都能在 `tokens.css` 找到出处，`auth.css` 无裸 hex / rgb
8. 375 / 768 / 1024 / 1440 四个宽度无横向滚动、无截断、无重叠
9. ≥900px 展示左封面全部内容，<900px 只保留品牌条

**交互与可访问性**

10. 全流程可仅用键盘完成，焦点顺序符合 §2.11
11. 每个 input 有 `<label for>`；错误态有 `aria-invalid` 与 `aria-describedby`
12. 提交中按钮有 spinner 且宽度不跳动，输入框不可编辑
13. 开启系统「减少动态效果」后无入场动画

**工程**

14. `mvn clean verify` 全绿
15. `npm run build` 通过（含 `vue-tsc`）
16. 浏览器 Console 无报错、无警告

## 8. 遇到歧义时

1. **以本单为准**。本单没写的视觉细节，选「更克制」的那个：少装饰、少动效、保住信息层级
2. 令牌值若导致对比度不足（正文 < 4.5:1），优先保证可读性，允许微调并在交付说明中写明
3. 若现有 `api` / `store` 的实际字段与本单不一致，**以现有代码为准**，不改它们，在交付说明中指出差异
4. 若某个效果需要引入依赖才能实现，**不要引入**，降级实现并说明
5. 任何你认为更好但与本文冲突的改动，先不做，写进交付说明等确认

## 9. 交付说明要求

完成后按此格式汇报，不要只写「已完成」：

1. 改动文件清单（新增 / 修改 / 删除），标注属于阶段 A / B / C
2. 四张截图：1440、1024、768、375
3. §7 每一条验收标准的自检结果，未通过的单独列出
4. §4.5 联调记录表（填满）
5. 与本单的偏差及原因
6. 遗留问题
