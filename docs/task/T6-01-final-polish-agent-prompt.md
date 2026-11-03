# T6-01 · 前端收尾总单（死代码 / 一致性 / 证据 / 交付 / 首次提交）

你是本项目的 Coding Agent。**这是前端重构的最后一张卡，做完即交付，不会再发 T7。**

本单把四件事并成一轮：清掉旧体系最后的残骸、修掉跨页面的不一致与真实缺陷、补齐答辩要用的截图与文档、把仓库变成有历史的仓库。**范围大，但不许拆成多轮交付**——按 A→B→C→D→E 顺序做完，中间每段自检通过再进下一段。

依据：`DESIGN.md` §3.5 / §3.6 / §6.4 / §6.6 / §7.9 / §11 / §12；`backend/RULES.md` §1（功能白名单，本轮**不得新增任何功能**）；`docs/task/P7-01-delivery-agent-prompt.md`（本单 C/D/E 三段直接承接它未完成的部分，要求以本单为准）。

---

## 〇、完成标志（先看清楚再动手）

全部满足才算交付：

1. `src` 里没有一行旧 `admin.css` / `app.css` 的类名依赖，两个文件与 4 个死文件已删
2. 全站未定义设计令牌为 **0**（`--bar` / `--threshold` 两个内联动态变量除外）
3. `.tnum` 只在 `base.css` 定义一次；页面主标题字重全站 600
4. 「政策原文快照」能存能读（当前是坏的，见 B1）
5. `docs/screenshots/` 有 P4-01～P4-12、P5-01～P5-05，且全库无重复图
6. 根 `README.md`、`docs/demo-script.md`、`docs/screenshots/README.md` 三份文档存在
7. 浏览器标签页图标不再是脚手架的 Vite 默认图标（见 A7）
8. `git log --oneline` 至少 7 条，`git status` 干净

**这张单里没有新功能。任何「顺手加一个」都是越界。**

---

## 一、开工前必须读完

1. `DESIGN.md` §3.5（日期/金额只 `tabular-nums`，等宽只给编码与 JSON）、§3.6（卡片 1px 描边、无阴影）、§6.4（表格）、§11.2、§12
2. `docs/task/P7-01-delivery-agent-prompt.md` §二（git 基线）、§四（P4/P5 截图清单）、§五（README 与演示脚本）
3. 现状（已核过，不要重复排查）：

   | 事实 | 值 |
   |---|---|
   | `src` 文件数 | 83 |
   | 样式入口 | `main.ts` 依次引入 `tokens.css` / `base.css` / `app.css` / `admin.css` |
   | `app.css` | 1404 行，131 个选择器，其中约 100 个已无任何 `.vue` 使用 |
   | `admin.css` | 945 行，89 个选择器，`class="admin-` 全仓已为 0 |
   | `tokens.css` §13 | 20 个「过渡别名」，标注「T6 删除整段」，实测在有效组件中 **0 引用** |
   | 死文件 | `components/AppNotice.vue`、`components/ComponentDrawer.vue`、`components/WarrantyDrawer.vue`、`views/HomeView.vue` |
   | 仍在用的同名文件 | `components/asset/WarrantyDrawer.vue`（**别删**，`AssetDetailView` 在用） |
   | 未定义令牌 | `--color-primary`×3、`--duration-fast`×2、`--feedback-danger-border`×3、`--feedback-success-border`×1 |
   | `.tnum` 局部重定义 | 9 处（verify 5 + records 2 + admin 2） |
   | 页面主标题 700 | 3 处（verify 三页），其余页面 600 |
   | 禁用词 / emoji / 每页 h1 | 全站 0 / 0 / 每页恰好 1 |

4. 开工第一条命令：`src` 全量 SHA256 落 `docs/task/T6-01-baseline.sha256`（格式 `<hash>  src/...`，与 T5-02 一致）。收工落 `T6-01-final.sha256`，并逐条列出 ADD / DEL / MOD。

**第一轮只出计划，不写代码。** 不超过 20 行：A–E 各段改哪些文件、每段怎么验、预判哪里会卡。

---

## 二、A 段：清死代码与旧样式

按顺序做，**每一步做完立刻构建一次**，不要五步一起改完再构建。

### A1 删 4 个死文件

删除前逐个复核（`grep -rn "文件名" src` 必须为 0 或仅命中自身）：

| 文件 | 行数 | 复核结论 |
|---|---|---|
| `src/components/AppNotice.vue` | — | 全仓 0 引用（T5-02 已停用最后一处） |
| `src/components/ComponentDrawer.vue` | 199 | 全仓 0 引用 |
| `src/components/WarrantyDrawer.vue` | 203 | 全仓 0 引用（旧 `visible`/`close` API 那一版） |
| `src/views/HomeView.vue` | 172 | 全仓 0 引用，路由 `/` 已指向 Landing |

> ⚠️ `src/components/asset/WarrantyDrawer.vue`（339 行）**不是**死代码，`AssetDetailView.vue` 在用，不要动。

### A2 删两张旧样式表

1. `src/styles/admin.css`（945 行）——先跑一次 `grep -rn 'class="admin-' src` 确认为 0
2. `src/styles/app.css`（1404 行）——删除前必须做**归属核查**：逐个检查仍被 `.vue` 引用的类名，确认它们要么属于 A1 已删的死文件，要么在 `components/base/*` 里有同名 scoped 定义（`AppInput` / `AppSelect` / `AppTextarea` / `AppPagination` 都是自带 scoped 样式的）
3. `src/main.ts` 去掉最后两行 import

### A3 删 `tokens.css` §13 整段

`tokens.css` 第 134–154 行「13. 过渡别名：仅供尚未迁移的旧页面使用，T6 删除整段」，共 20 个令牌（`--ease` / `--ease-spring` / `--danger*` / `--success*` / `--accent-hover` / `--accent-light` / `--accent-glow` / `--on-aside-*` / `--aside-divider` / `--spinner-track` / `--shadow-*`）。**第 155 行是 `:root` 的收尾 `}`，不要删。**

删前逐个 `grep -rn "var(--别名"`；若仍有引用，**不要保留别名，去改调用点**用正式令牌（如 `--danger` → `--feedback-danger`）。删完把该段注释一起删掉。

### A4 令牌审计（必须做到 0）

跑下面这段（Windows Git Bash 可用）：

```bash
cd frontend
python - <<'PY'
import re, pathlib, collections
src = pathlib.Path('src')
defined = set()
for p in (src/'styles').glob('*.css'):
    defined |= set(re.findall(r'(--[a-zA-Z0-9-]+)\s*:', p.read_text(encoding='utf-8')))
usage = collections.defaultdict(list)
for p in list(src.rglob('*.vue')) + list(src.rglob('*.css')):
    t = p.read_text(encoding='utf-8')
    for m in re.finditer(r'var\((--[a-zA-Z0-9-]+)', t):
        usage[m.group(1)].append(str(p))
missing = {k: v for k, v in usage.items() if k not in defined}
for k, v in sorted(missing.items()):
    print(k, len(v), sorted(set(v)))
print('MISSING', len(missing))
PY
```

允许剩下的只有两个：`--bar`、`--threshold`——它们是 `RepairDecisionPanel.vue` 通过 `:style="{'--bar': …, '--threshold': …}"` 注入的运行时变量，**不是缺失令牌，不修**。其余全部按 §三 B3 / B4 修掉。

### A5 清 `api/types.ts` 的幽灵字段

后端 `vo/AdminRuleVO.java` 只有 15 个字段。前端 `AdminRuleVO`（`types.ts` 第 190–209 行）多声明了 4 个：

| 行 | 字段 | 处理 |
|---|---|---|
| 197 | `authorityLevelDesc` | 删 |
| 204 | `componentCount` | 删 |
| 205 | `exclusionCount` | 删 |
| 206 | `supersededByVersion` | 删 |

删完 `vue-tsc` 必须仍通过（说明确实没人读）。

### A6 删 `scratch/`

36 个条目，全是历史调试残留（`calc_*_final_hash.mjs`、`check_*.mjs`、`RedlinePanel_recovered.vue`、若干 Chrome 调试 profile 目录）。删前 `grep -rn "scratch" src docs backend/src` 确认为 0，然后整目录删除。

### A7 换掉浏览器标签页图标

`public/favicon.ico` 是 32×32 / 32bpp / 4286 字节，正是 Vite 脚手架的默认图标；`index.html` 里 `<link rel="icon" href="/favicon.ico">` 直接引用它。答辩时标签页上会出现 Vite 的闪电标志，与 `BrandMark.vue` 的品牌图形不一致。

做法（**不引入任何位图工具，只加一个 SVG**）：

1. 新建 `public/favicon.svg`：`viewBox="0 0 32 32"`，底色 `#1b3a57`（`--brand`）、圆角 6，图形用 `BrandMark.vue` 里的同一组路径，缩放到 32×32 内居中，描边用 `#ffffff` 或 `--accent` 的 `#c18b4e`
2. `index.html` 改成：

   ```html
   <link rel="icon" type="image/svg+xml" href="/favicon.svg">
   ```

3. 删掉 `public/favicon.ico`

> 这是本单**唯一**允许新增的静态资产。不许换 logo 造型、不许改 `BrandMark.vue`。

### A8 A 段自检

- `vite build` 通过、`vue-tsc` 通过、两个 lint 通过
- `grep -rn 'class="admin-' src` = 0、`grep -rn "AppNotice" src` = 0
- A4 脚本输出 `MISSING 2`（只有 `--bar` / `--threshold`）
- `ls public` 只剩 `favicon.svg`；浏览器标签页图标与站点品牌图形一致
- **视觉回归**：删样式表前后，对 `/assets`、`/assets/:id`、`/verify/:id`、`/admin/rules` 各拍一张 1440 图，命名 `t6-before-*.png` / `t6-after-*.png`，逐张肉眼比对；有差异必须在汇报里写出差在哪、为什么可接受

---

## 三、B 段：修真实缺陷与跨页不一致

### B1 「政策原文快照」当前存不进也读不出（功能缺陷，最高优先）

字段名前后端不一致：

| 位置 | 现在的字段 |
|---|---|
| 后端保存请求 `AdminRuleSaveRequest` | `policySnapshotText` |
| 后端详情出参 `AdminRuleDetailVO` | `policySnapshotText` |
| 前端 `AdminRuleSavePayload`（`types.ts` 242 行） | `policySnapshot` ❌ |
| 前端 `AdminRuleDetailVO`（`types.ts` 215 行） | `policySnapshot` ❌ |

Jackson 忽略未知字段，所以保存时快照被静默丢弃；读取时永远是 `undefined`，文本框永远空白。**改法只动前端，两处字段名对齐后端**：

1. `types.ts` 第 215、242 行 → `policySnapshotText: string | null`
2. `RuleEditView.vue` 第 283 行 `res.policySnapshot` → `res.policySnapshotText`
3. `RuleEditView.vue` 第 425 行 payload 键 `policySnapshot:` → `policySnapshotText:`
4. 表单内部字段名 `form.policySnapshot` **保持不变**（那只是本地状态，不用跟着改）

改完手工验一遍：打开一条已有规则 → 文本框应出现原文 → 改两个字保存 → 刷新后改动还在。

> 不改后端。后端字段名是对的，错的是前端。

### B2 `.tnum` 统一回 `base.css`（9 处）

`base.css` 第 75 行已定义：

```css
.tnum { font-variant-numeric: tabular-nums; }
```

但以下 9 个文件在局部重定义并加了 `font-family: var(--font-mono)`：

`components/verify/AssetOptionList.vue:410`、`EvidencePanel.vue:354`、`RepairDecisionPanel.vue:636`、`VerifyResultPanel.vue:466`、`WarrantyTimeline.vue:143`、`views/verify/VerifyRecordDetailView.vue:390`、`VerifyRecordListView.vue:536`、`views/admin/RuleEditView.vue:1719`、`RuleListView.vue:749`

`DESIGN.md` §3.5 写明「日期、金额、比例统一 `tabular-nums`；**规则编码、接口字段、JSON** 使用 `--font-mono`」。把这 9 段局部 `.tnum` 整段删掉（日期与金额不要再等宽）。规则编码处若是单独类名（如 `.rule-code`）保留其 `--font-mono`。

### B3 4 处不存在的反馈边框令牌

`--feedback-danger-border` / `--feedback-success-border` 在 `tokens.css` 里**不存在**（§3.4 只定义了 `--feedback-danger` / `-bg` / `--feedback-success` / `-bg` 四个）。声明 `border: 1px solid var(--feedback-danger-border)` 会让整条声明失效，边框直接没有。

| 文件 | 行 |
|---|---|
| `views/LoginView.vue` | 228（danger）、234（success） |
| `views/RegisterView.vue` | 410（danger） |
| `views/asset/AssetFormView.vue` | 591（danger） |

改成 `border: 1px solid var(--line)`。**不要为了边框新增令牌**（§3.4 是封闭清单），也不要借 `--verdict-l2-border`（结论色不得用于表单反馈）。

### B4 5 处不存在的品牌/动效令牌（T5-02 引入）

| 文件 | 行 | 现在 | 改成 |
|---|---|---|---|
| `components/admin/ChannelEntryLinks.vue` | 75 | `color: var(--color-primary)` | `var(--brand)` |
| 同上 | 89 | `outline: 2px solid var(--color-primary)` | `var(--brand)`（**这条最重要：令牌不存在会让 `outline` 整条失效，外链失去键盘焦点轮廓**） |
| 同上 | 79–80 | `transition: … var(--duration-fast) …` | `var(--motion-fast)` |
| `views/admin/ChannelListView.vue` | 480 | `color: var(--color-primary)` | `var(--brand)` |

### B5 页面主标题字重统一 600（3 处）

| 文件 | 行 |
|---|---|
| `views/verify/VerifyRecordDetailView.vue` | 238 |
| `views/verify/VerifyRecordListView.vue` | 342 |
| `views/verify/VerifyWorkflowView.vue` | 454 |

三处都是 `.page-title { font-size: var(--text-h1); font-weight: 700 }`，改成 600，与资产页、管理端一致。

> Landing Hero（`LandingView.vue:108`）、404 的 `404` 数字（`NotFoundView.vue:123`）、规则编码 `.v-code`（`LandingRules.vue:237`）这三处 700 **保持不动**——它们不是页面标题。

### B6 价目表编辑器收尾（3 处小问题）

`components/admin/PriceRowsEditor.vue`：

1. 第 34 行声明了 `update:modelValue` 事件，全文件从未 emit → 删掉这条声明
2. `.price-table-wrapper` 有 `border` + `border-radius` + `overflow: hidden`，把表格包成了一张卡片。`DESIGN.md` §6.4 与 T5-01 的表格口径是「1px 分隔线、无卡片包裹、无圆角」→ 改为无边框无圆角，直接铺在分区里
3. 空态的 `border: 1px dashed` 保留（空态不是表格）

### B7 删掉一处「猜文案」

`views/admin/ChannelEditView.vue` 第 111 行：

```ts
} else if (err instanceof Error && (err.message.includes('404') || err.message.includes('不存在'))) {
```

`request.ts` 抛出的永远是 `ApiError`，上一分支已经判过 `code === 404`，这条是死代码，且属于卡片明令禁止的「按 message 猜」。删掉，只留：

```ts
if (err instanceof ApiError && err.code === 404) { … } else { … }
```

### B8 一条注释写错了数据库

`src/config/channel.ts` 第 4 行注释「与后端 MySQL 约束严格对齐」——本项目用 **PostgreSQL 16**（`init.sql` 是 `GENERATED BY DEFAULT AS IDENTITY` / `NUMERIC`）。改成「与后端建表约束严格对齐」，不要写具体数据库名。

### B9 Landing 里两处静态内联样式

`components/landing/LandingFeatures.vue` 第 115–116 行：

```html
<div class="threshold-fill" style="width: 32.5%;" />
<div class="threshold-mark" style="left: 65%;" />
```

这是固定数值的示意图，不该用内联样式。把两个百分比写进对应类的 CSS（`.threshold-fill { width: 32.5% }`、`.threshold-mark { left: 65% }`），删掉 `style` 属性。

> 允许保留的 `:style` 只有三处动态绑定：`AppDrawer.vue:68`（宽度像素）、`AppSkeleton.vue:37`（骨架高度）、`RepairDecisionPanel.vue:336`（`--bar` / `--threshold` 红线比例）。

### B10 B 段自检

- 构建 + 类型 + 两个 lint 全绿
- `grep -rn "policySnapshot\b" src` 只剩 `form.policySnapshot`（本地状态）与文案，不再有 `res.policySnapshot` / payload 键
- `grep -rn "^\.tnum" src` 只剩 `styles/base.css`
- `grep -rn "font-weight: 700" src/views/verify` = 0
- `grep -rn "includes('404')\|includes('不存在')" src` = 0
- A4 脚本输出仍为 `MISSING 2`

---

## 四、C 段：补截图证据

### C1 先补一张旧账

`docs/screenshots/verify-asset-blocked.png` 与 `verify-step1-1440.png` **字节完全相同**（T4-02 验收时就发现了）。重拍 `verify-asset-blocked.png`：选一台状态为「已转手 / 已报废」的档案，进入核验步骤一，截到「已转手，不能核验」的阻断提示与禁用态的下拉/主按钮。

### C2 补齐 P4（核验）12 组

命名 `P4-{序号}-{页面}-{宽度}.png`，落在 `docs/screenshots/`：

| 文件 | 内容 |
|---|---|
| `P4-01-verify-step1-1440` | 步骤一，选档案 |
| `P4-02-verify-step2-1440` | 步骤二，故障部件 + 事实确认单（能看见题目与「是/否/不确定」三态单选） |
| `P4-03-verify-result-L1-1440` | L1 需人工核实 |
| `P4-04-verify-result-L2-1440` | L2 命中免责条款 |
| `P4-05-verify-result-L3-1440` | L3 信息不足 |
| `P4-06-verify-result-L4-expired-1440` | L4「已过保 N 天」 |
| `P4-07-verify-result-L4-not-covered-1440` | L4「不在保障范围」（与上一条文案不同，两张都要） |
| `P4-08-verify-result-L5-1440` | L5 存在不确定项 |
| `P4-09-verify-result-L6-1440` | L6 在保 |
| `P4-10-verify-record-list-1440` | 记录列表 |
| `P4-11-verify-record-detail-1440` | 记录详情（证据包展开） |
| `P4-12-verify-step2-{375,768,1024}` | 步骤二四宽度（375 / 768 / 1024 各一张，共 3 张） |

**六级结论的最小构造法**（已按 `RuleTreeEngine.java` 的分支顺序核过，照这个造，不要瞎试）：

| 结论 | 触发条件（引擎里的判断顺序 1→2→3→4→5→6） | 怎么造 |
|---|---|---|
| L1 | 没有适用规则，或规则既无该故障部件行也无 `WHOLE` 行且用户未手填 | 建一条只配了「屏幕面板」的规则，拿一台同品牌品类档案，故障部件选「电池」 |
| L2 | 某条排除条件答「是」 | 同一条规则加排除条件 `WATER_DAMAGE`，核验时答「是」 |
| L3 | 起算日三日期全空（且未手填到期日） | 规则的「起算日优先级」只勾「开票日」，档案只填购买日 → 起算日取不到 |
| L4 过保 | 申报日晚于部件到期日 | 部件 12 个月，档案购买日写两年前 |
| L4 不在范围 | 规则里该部件 `warrantyMonths = 0` | 规则里把该部件月数填 0 |
| L5 | 存在 `UNKNOWN` 或未作答的排除条件；或同级规则冲突 | 同一条规则的两个排除条件，一个答「不确定」 |
| L6 | 其余情况 | 部件 24 个月，购买日写今年，答「否」 |

> 结论顺序很重要：过保（L4）优先于未答排除（L5）。所以造 L5 时设备必须在保。

**造数据只许走 UI**：规则、渠道、档案全部在管理端/消费者端页面录入，**不许直接 SQL、不许改后端、不许造 `__fixtures__`**。

### C3 补齐 P5（红线）5 组

| 文件 | 内容 |
|---|---|
| `P5-01-redline-below-threshold-1440` | 维修价低于 65%，结论「在阈值以内，可优先维修」 |
| `P5-02-redline-above-threshold-1440` | 高于 65%，结论「超过阈值，建议考虑换新」 |
| `P5-03-redline-missing-new-price-1440` | 缺新品参考价时的提示 |
| `P5-04-official-channel-panel-1440` | 官方渠道信息（热线 + 三个入口链接 + 寄修指引） |
| `P5-05-redline-{375,768,1024}` | 对比条四宽度，重点看阈值标注不压字（3 张） |

红线数据来自渠道价目表：先给渠道录两条维修价目（一条便宜、一条贵），核验时分别选中即可触发三种结论。

### C4 截图索引与查重

1. 新建 `docs/screenshots/README.md`：按文件名排序，每张一行「这张图证明了什么」，格式：

   ```
   | 文件 | 证明 |
   |---|---|
   | P4-03-verify-result-L1-1440.png | L1 未命中适用规则时给出「需人工核实」，并列出证据包 |
   ```

2. 删掉 8 张迭代残留：
   - P7 点名的 6 张：`new-login-1024.png`、`new-login-1440.png`、`new-login-375.png`、`new-login-768.png`、`new-register-1440.png`、`test-login.png`（与 `P1-02-*` 重复）
   - 带 `-v2` 后缀的 2 张：`landing-1440-v2.png`、`landing-768-v2.png`（同一页面同一宽度留两张，且命名破坏了 `{页面}-{宽度}` 规则；保留 `landing-1440.png` / `landing-768.png`，删 `-v2`）
3. **全库查重必须为空**：

   ```bash
   cd docs/screenshots && sha256sum *.png | sort | uniq -w64 -D
   ```

4. 截图要求：浏览器缩放 100%、无 Toast 残留、无滚动条遮挡；窄屏用真实视口宽度，不许截宽图再裁

---

## 五、D 段：交付文档

### D1 根目录 `README.md`（新建）

按这个顺序写，缺一节即返工：

1. **一句话简介**：个人消费品保修识别与维修决策系统。
2. **边界声明**：确定性规则引擎，不接 LLM、不做 OCR、不含商家与比价；范围外功能见 `backend/RULES.md` §1。
3. **技术栈与版本**：Java 21 / Spring Boot 4.x / MyBatis-Plus 3.5.18 / PostgreSQL 16 / Redis 7.2 / Vue 3 + Vite + TypeScript。
4. **目录结构**：三层树，每个目录一句说明。
5. **环境要求**：JDK 21、Maven 3.9.6、Node 20+、可访问的 PostgreSQL 16 与 Redis 7.2。
6. **启动步骤**三步：建库执行 `backend/sql/init.sql` → 复制 `application-local.example.yml` 为 `application-local.yml` 填值后启动后端 → `npm install && npm run dev`（端口与 CORS 白名单一致）。
7. **配置说明**：一张表列 `application-local.yml` 必填键与含义，**值全部用占位符**，不写任何真实口令/密钥/邮箱授权码。
8. **账号说明**：管理员只能由 SQL 创建，给 `INSERT` 模板，`password_hash` 用 `<BCrypt 哈希>` 占位并说明生成方式。
9. **测试命令**：`mvn test`（不连外部服务）；`mvn verify -Pintegration`（**连库且真的写数据**，跑前确认目标库）；前端 `npm run build` / `npm run lint`。
10. **接口清单**：一张表，列「方法 / 路径 / 权限 / 说明」，**逐个控制器核对**，不要凭记忆写；数量以实际扫描为准。

### D2 `docs/demo-script.md`（新建，一页）

8 步答辩演示路径，每步三行：「点什么 / 屏幕上出现什么 / 一句话怎么讲」：

1. 注册（为什么用邮箱验证码而不是手机号）
2. 登录后进设备档案
3. 新建一台设备（为什么购买/签收/开票三个日期都留，起算日优先级可配）
4. 给设备加一个部件（「整机过保但主板在保」怎么判）
5. 核验时故意答「不确定」→ L5（引擎不猜，宁可让人工核实）
6. 重答「是」→ L2（第 2 级优先于过保判断）
7. 换一台过保设备 → L4 → 选官方保外维修项 → 算出红线（65% 是严格大于）
8. 打开核验记录 → 展开证据包（每条结论可回溯到当时的规则版本）

结尾附「技术亮点」清单：确定性引擎可单测、规则版本化不可篡改、记录只增不改、JSONB 证据包、乐观锁防并发覆盖。

### D3 `frontend/README.md`

现在是 Vite 默认模板。**删掉**（根 README 已覆盖启动说明），或改写成三行「前端子项目说明 + 命令」。二选一，不要留默认模板。

### D4 文档里不许出现的东西

真实密码、密钥、邮箱授权码、内网 IP、个人手机号；`P5 阶段`、`本轮`、`T6`、`MVP` 这类内部阶段词（`RULES.md` 的引用除外）。

---

## 六、E 段：把仓库变成有历史的仓库

### E1 根 `.gitignore`（新建）

```gitignore
# 项目内部数据（记忆、技能），不进版本库
.workbuddy/

# 临时脚本与中间产物
scratch/
docs/tmp/
```

**只补这三条**，不要把 `backend/.gitignore`、`frontend/.gitignore` 里已有的规则搬上来。

### E2 提交前逐项确认

```bash
git status --short          # 应只剩预期文件
git check-ignore -v .workbuddy scratch   # 两条都应命中
git status --short | grep -E "node_modules|/target/|dist/"   # 必须为空
```

### E3 分组提交（7 条，按顺序）

| # | 内容 | message |
|---|---|---|
| 1 | 后端骨架（`pom.xml`、`application*.yml`、启动类、`common/`、`config/`、`exception/`、`enums/`） | `chore(backend): 初始化 Spring Boot 工程骨架与统一响应体` |
| 2 | 认证（`AuthController`、`Auth*Service`、`JwtUtils`、`interceptor/`、`RegisterCode*`、`SysUser*`） | `feat(auth): 邮箱验证码注册与 JWT 单会话登录` |
| 3 | 档案 / 部件 / 延保 | `feat(asset): 消费品档案、部件与延保记录的增删改查` |
| 4 | 管理端规则库 + 官方渠道 | `feat(admin): 版本化保修规则库与官方售后渠道后台` |
| 5 | 规则引擎 + 核验 | `feat(verify): 六级保修核验确定性引擎与核验记录` |
| 6 | 红线 + 渠道 lookup | `feat(redline): 经济性红线判定与官方保外价目查询` |
| 7 | 测试 + 前端 + 文档 | `feat(web): 完成前端设计系统重构与全部页面`（若过大可拆 `test:` / `docs:`） |

**不要一个 giant commit。** 每个提交后 `git status` 必须能解释剩下的未提交文件属于后面哪一条。

### E4 E 段验收

- `git log --oneline | wc -l` ≥ 7
- `git status --short` 为空
- `git show --stat HEAD` 里没有 `node_modules`、`target`、`dist`、`.workbuddy`

---

## 七、全站验收

### 7.1 构建与静态检查（逐条给结果，不许只写「通过」）

| # | 检查 | 期望 |
|---|---|---|
| 1 | `node node_modules/vite/bin/vite.js build` | 通过 |
| 2 | `node node_modules/vue-tsc/bin/vue-tsc.js --build` | exit 0 |
| 3 | `node node_modules/oxlint/bin/oxlint .` | 0 warning 0 error |
| 4 | `node node_modules/eslint/bin/eslint.js .` | exit 0 |
| 5 | `grep -rn "confirm(\|alert(" src` | 0 |
| 6 | `grep -rn 'style="' src --include=*.vue` | 命中 0（若只剩 `:style` 动态绑定，说明 B9 已修完） |
| 7 | `grep -rn "<svg" src --include=*.vue` | 只剩 2 处：`components/base/AppIcon.vue`、`components/base/BrandMark.vue`（图标系统与品牌标记本身） |
| 8 | `grep -rnE '#[0-9a-fA-F]{3,8}' src --include=*.vue` | 0 |
| 9 | `grep -rn "console\." src` | 0 |
| 10 | `grep -rn "class=\"admin-" src` | 0 |
| 11 | `grep -rn "AppNotice\|HomeView\|ComponentDrawer" src` | 0 |
| 12 | A4 令牌审计 | `MISSING 2`（`--bar` / `--threshold`） |
| 13 | `grep -rn "^\.tnum" src` | 仅 `styles/base.css` 一处 |
| 14 | `grep -rn "font-weight: 700" src/views` | 只剩 2 处：`LandingView.vue`（Hero 标题）、`NotFoundView.vue`（404 数字），verify 三页必须为 0 |
| 15 | 禁用词全表扫描 | 0 |
| 16 | emoji 扫描 | 0 |
| 17 | 每页 `<h1>` 数量 | 每页恰好 1 |
| 18 | 截图查重 | 无输出 |
| 19 | `docs/screenshots` 里 P4-* ≥ 12、P5-* ≥ 5 | 满足 |
| 20 | `ls public` | 只剩 `favicon.svg`；`index.html` 里 icon 指向它 |

### 7.2 八条关键链路手点（每条给一句结论）

1. 未登录访问 `/admin/rules` → 去登录页并带 `redirect`
2. 消费者账号访问 `/admin/channels` → 回 `/assets`
3. 新建档案 → 保存 → 刷新 → 数据在
4. 核验走完三步 → 出结论 → 记录列表能看到
5. 规则：新建草稿 → 发布（三项校验）→ 详情只读 → 派生新版本
6. 渠道：新建 → 改价目 → 删除（弹窗写明品牌与价目数）
7. 政策原文快照：填写 → 保存 → 刷新后仍在（**B1 的验证点**）
8. 未知路径 → 404 页（不静默回 `/assets`）

### 7.3 四宽度

1440 / 1024 / 768 / 375 各过一遍 8 个页面，记录：横向滚动是否只出现在表格、首列是否吸附、按钮是否折行、Dialog 是否超宽。

### 7.4 键盘与读屏

Tab 走一遍首页 → 登录 → 档案 → 核验：焦点顺序合理、焦点环可见（**B4 那条 `outline` 失效就是在这里暴露的**）、Esc 能关 Dialog/Drawer、Enter 能提交表单。

### 7.5 Console

全程 0 报错、0 Vue warning。

---

## 八、绝对禁止

- 新增任何功能、接口、字段、页面、依赖（`RULES.md` §1 白名单已封闭）
- 改后端代码、执行 DDL/DML、直接 SQL 造演示数据
- 改 `DESIGN.md` / `RULES.md` / `AGENTS.md` / 本单
- 为「让样式对」而新增设计令牌；`--feedback-*` 只有 4 个，不许扩
- 用结论色（`--verdict-*`）表达表单错误，或用生命周期色表达规则/渠道状态
- 把 `verify-asset-blocked.png` 用另一张图复制过去充数
- 虚构截图路径、虚构测试结果、把「没跑」写成「通过」
- 一个 commit 塞进全部改动

---

## 九、交付汇报格式

```
T6-01 交付

A 清死代码
  删除：<4 个文件 + 2 张样式表 + tokens §13 + scratch/ 逐条>
  令牌审计：MISSING <n>，清单 <...>
  图标：<favicon.svg 是否已替换、ico 是否已删>
  视觉回归：<4 组 before/after 的比对结论>

B 缺陷修复
  B1 政策原文快照：<改前现象 + 改后验证步骤与结果>
  B2 .tnum：<删了几处、规则编码是否仍等宽>
  B3/B4 令牌：<逐条 文件:行 → 改法>
  B5 标题字重：<3 处>
  B6/B7/B8/B9：<逐条>

C 证据
  补拍：verify-asset-blocked <是/否，说明>
  P4：<12 组路径>；P5：<5 组路径>
  六级构造：<每条用了哪台设备/哪条规则>
  查重：<命令输出，必须为空>
  索引：docs/screenshots/README.md <张数>

D 文档
  README：<10 节是否齐全，接口表条数>
  demo-script：<8 步>
  frontend/README：<删除/改写>

E 仓库
  .gitignore：<3 条>
  提交：<7 条 message + 每条的文件数>
  git status：<为空>

验收
  构建/lint：<4 条结果>
  静态检查：<19 条结果表>
  八条链路：<逐条 通过/失败 + 一句现象>
  四宽度：<发现问题列表>
  键盘：<结论>
  Console：<结论>

与 DESIGN.md 的偏差：<逐条，没有写「无」>
遗留问题：<逐条；确实没有写「无」>
```
