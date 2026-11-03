# P4-03 · 核验前端（三步核验页 + 结论卡 + 记录页）

你是本项目的 Coding Agent。本单是 P4 的**第三段**：Phase A（引擎）与 Phase B（数据访问 / Service / 四个接口）均已验收，现在把核验能力做成消费者真正能用的页面。

**本单只做前端**（外加 §零 两处极小的后端清理）。

契约以本单 §一 的「接口实况」为准 —— 那是从 Phase B 的实际代码里读出来的，和 `P4-01` 的草案有几处差异（`recordId` vs `id`、`VerifyResultVO` 没有 `factAnswers`）。**不要照 P4-01 的草案写类型**。

---

## 零、开工前置：两处后端清理（先做完、跑绿，再碰前端）

### 0.1 `VerifyServiceImpl` 的引擎输入装配重复了两遍

`evaluate` 与 `listExclusions` 里各有一份几乎逐行相同的装配代码：

```java
List<RuleSnapshot> candidateRules = ruleCandidateLoader.loadCandidates(asset.getCategoryCode());

List<AssetComponent> assetComponents = assetComponentMapper.selectList(
        new LambdaQueryWrapper<AssetComponent>().eq(AssetComponent::getAssetId, asset.getId())
);
List<ComponentOverride> componentOverrides = assetComponents.stream().map(c -> {
    try {
        return new ComponentOverride(ComponentType.valueOf(c.getComponentType()),
                c.getWarrantyMonths(), c.getCustomExpiryDate());
    } catch (Exception e) {
        return null;
    }
}).filter(Objects::nonNull).toList();

Long extCount = assetExtendedWarrantyMapper.selectCount(...);
boolean hasExt = extCount != null && extCount > 0;

RuleTreeInput input = new RuleTreeInput(/* 13 个参数 */);
```

规则选取已经收口到 `resolveRule` 了，但**输入装配没有**。后果：`RuleTreeInput` 将来加一个字段，必须记得改两处；漏一处就会让「题目」和「结论」基于不同的输入，症状是"页面问了这个问题，但判定时没考虑它"，极难排查。

抽成一个私有方法：

```java
private RuleTreeInput buildEngineInput(
        ConsumerAsset asset,
        ComponentType faultComponent,
        LocalDate reportDate,
        Map<String, FactAnswer> factAnswers)
```

- 内部负责：查部件 → 转 `ComponentOverride` → 查延保条数 → 组装 `RuleTreeInput`
- `listExclusions` 调它时 `factAnswers` 传 `Map.of()`，`reportDate` 传 `LocalDate.now()`
- `evaluate` 调它时传真实答案与请求里的申报日
- **两个调用点都不许再出现 `new RuleTreeInput(`**

改完 `mvn clean verify` 必须仍全绿（当前 65 个测试）。

### 0.2 `listExclusions` 缺服务状态检查

`evaluate` 会拒绝 `SOLD` / `SCRAPPED` 的档案（400 `ASSET_STATUS_INVALID`），`listExclusions` 不会。结果是：用户在一台已报废的设备上进核验页，题目正常拉出来了、也能答，一点提交就 400。前端的拦截只是体验兜底，后端两个入口的口径要一致。

补上同样的检查，抛同样的错误码。

---

## 一、接口实况（从 Phase B 代码核对，照这个写）

四个接口都在 `/api/v1/verify`，都要登录，`user_id` 由后端从令牌取。响应体统一 `BaseResponse<T>{code,message,data}`。

### 1.1 `POST /evaluate`

请求：

```jsonc
{
  "assetId": 12,
  "faultComponent": "PANEL",            // 7 个 ComponentType 之一，大写
  "faultComponentName": "屏幕总成",      // 可空，≤64
  "faultDesc": "右侧竖向色带",           // 可空，≤2000
  "reportDate": "2026-10-30",           // 必填，不得晚于今天，不得早于 1900-01-01
  "factAnswers": { "LIQUID_DAMAGE": "FALSE", "IMPACT_DAMAGE": "UNKNOWN" }
}
```

`factAnswers` 的键必须匹配 `^[A-Z0-9_]{1,32}$`，值只能是 `TRUE` / `FALSE` / `UNKNOWN`。**不要传中文，不要传布尔**。

响应 `VerifyResultVO`：

```jsonc
{
  "recordId": 88,
  "verdictLevel": 4,
  "verdictStatus": "PRELIM_INELIGIBLE",
  "ruleCode": "IT_PHONE_STD",
  "ruleVersionNo": 1,
  "matchedRuleId": 3,
  "calcStartDate": "2025-03-01",
  "calcExpDate": "2026-03-01",
  "appliedWarrantyMonths": 12,
  "warrantySource": "RULE",              // RULE / USER / null
  "reportDate": "2026-10-30",
  "assetBrandSnapshot": "测试品牌",
  "assetModelSnapshot": "IT-14 Pro",
  "evidencePackage": { /* 见 1.4 */ },
  "nextAction": { /* 见 1.5 */ },
  "createdAt": "2026-10-30 23:10:00"
}
```

**`VerifyResultVO` 没有 `factAnswers` 字段。** 结论页要展示"用户答了什么"，只能从 `evidencePackage.exclusions[].answer` 读。

### 1.2 `GET /exclusions?assetId=&faultComponent=`

响应 `ExclusionOptionVO[]`：

```jsonc
[ { "code": "LIQUID_DAMAGE", "label": "液体侵入", "description": null } ]
```

- `faultComponent` **必填**，取值同上
- 无适用规则、或同级规则冲突时返回 `[]`（这是正常结果，不是错误）
- `description` 当前恒为 `null`，前端不要依赖它渲染文案

### 1.3 `GET /records?assetId=&page=&size=` · `GET /records/{id}`

列表 `PageVO<VerifyRecordVO>`，注意主键叫 **`id`**（不是 `recordId`）：

```jsonc
{ "records": [ {
    "id": 88, "assetId": 12,
    "assetBrandSnapshot": "测试品牌", "assetModelSnapshot": "IT-14 Pro",
    "faultComponent": "PANEL", "faultComponentName": "屏幕总成",
    "reportDate": "2026-10-30",
    "verdictLevel": 4, "verdictStatus": "PRELIM_INELIGIBLE",
    "ruleCode": "IT_PHONE_STD", "ruleVersionNo": 1,
    "calcStartDate": "2025-03-01", "calcExpDate": "2026-03-01",
    "createdAt": "2026-10-30 23:10:00"
  } ], "total": 1, "page": 1, "size": 10 }
```

列表项**没有** `evidencePackage` / `nextAction` / `factAnswers` —— 详情才给。

详情 `VerifyRecordDetailVO` = 列表项全部字段 + `userId` + `faultDesc` + `factAnswers` + `matchedRuleId` + `appliedWarrantyMonths` + `warrantySource` + `evidencePackage` + `nextAction` + `updatedAt`。

### 1.4 `evidencePackage` 结构（后端实际产出）

```jsonc
{
  "ruleSelection": {
    "applicableDate": "2025-03-01",
    "applicableDateSource": "PURCHASE",       // PURCHASE / RECEIVE / INVOICE / null
    "prefilteredCount": 3,                    // 按品类初筛出的候选数
    "candidateCount": 1,                      // 再按品牌/型号/渠道/区间过滤后真正参与消解的条数
    "conflict": null,                          // 同级冲突时为 [{ruleCode,versionNo,start,end}]
    "hit": {                                   // 未命中时为 null
      "ruleCode": "IT_PHONE_STD", "versionNo": 1, "authorityLevel": 2,
      "effectiveStartDate": "2025-01-01", "effectiveEndDate": null,
      "sourceUrl": "https://example.com/policy"
    }
  },
  "startDate": { "value": "2025-03-01", "source": "INVOICE" },   // source 为 StartDateSource 名或 null
  "warranty": {
    "source": "RULE",                 // RULE / USER / null
    "componentType": "PANEL",
    "months": 12,                     // 用户指定到期日时为 null
    "expiryDate": "2026-03-01",
    "fallbackToWhole": false          // true 表示回退到了整机期限
  },
  "exclusions": [                     // 只含命中规则定义过的条件
    { "code": "LIQUID_DAMAGE", "label": "液体侵入", "answer": "FALSE", "triggered": false },
    { "code": "IMPACT_DAMAGE", "label": "外力碰撞", "answer": "UNKNOWN", "triggered": false }
  ],
  "excludedCodes": ["FOO_BAR"],       // 用户提交了但规则没定义的键，正常情况应为空
  "extendedWarranty": { "present": true, "count": 1 }
}
```

### 1.5 `nextAction` 结构

```jsonc
{ "type": "OFFICIAL_LINK", "hint": null }
// 有延保时
{ "type": "OFFICIAL_LINK", "hint": "该设备录有有效延保…", "extendedWarranty": { "present": true, "count": 1 } }
```

**本轮没有 `/api/v1/official-channels/lookup` 接口，不要自己造。** `type === 'OFFICIAL_LINK'` 时渲染成一个禁用态提示条：「官方售后渠道与保外参考价将在后续版本接入」。有 `hint` 就把 `hint` 显示出来。

---

## 二、范围

### 做

- `api/verify.ts`：四个接口的客户端函数
- `api/types.ts`：追加核验相关类型（**照 §一 的实况，不要照 P4-01 草案**）
- 三步核验页 `/verify/:assetId?`
- 结论卡组件（三种页面复用）
- 证据包面板组件
- 核验记录列表页 `/verify/records`
- 核验记录详情页 `/verify/records/:id`
- 侧栏两个占位项接线、档案详情页加「发起核验」入口
- `styles/verify.css`

### 不做（越界即返工）

- 任何后端判定逻辑改动（除了 §零 两处清理）
- 官方渠道 lookup、消费者端官方渠道页
- 经济性红线、维修换新建议、价格对比
- 核验记录的编辑 / 删除 / 导出 / 图表统计
- 批量核验、定时提醒
- 修改 `RULES.md`、`AGENTS.md`、`init.sql`
- 新增依赖（不引 UI 库、图标库、日期库、图表库）
- 改 P1 / P2 / P3 的既有页面结构与样式规范

---

## 三、交互状态机（C 段最容易写乱的地方，先想清楚再动手）

### 3.1 单页三步，不是三个路由

`VerifyView.vue` 内部一个 `step` 状态（`1 | 2 | 3`），**不要拆成三个路由**。理由：核验是一次性会话，中途步骤没有分享价值；拆路由反而要处理"直接访问 step 3 但没数据"的情况。

- 从 `/verify` 进入 → `step = 1`（选档案）
- 从 `/verify/12` 进入（带 `assetId`）→ 跳过 step 1，`step = 2`，step 1 收成顶部一行只读摘要（可点「更换档案」回到 step 1）
- 从档案详情页「发起核验」按钮进入 → `/verify/{id}`

### 3.2 步骤间的数据与回退

- 回退（step 3 → 2 不行，step 2 → 1 可以）时**保留已填内容**，不要清空
- 提交成功进入 step 3 后，**不允许通过回退再次提交**。只能点「再次核验」：清空故障表单与答案，`step` 回 2，`assetId` 保留
- 提交中按钮进入 loading、禁用重复点击

### 3.3 题目加载时机

进入 step 2 时（以及故障部件切换时）调 `/exclusions`：

- 切换故障部件 → 重新拉题，**已答的答案按 code 保留**（同一个 code 再出现就沿用旧答案，新出现的默认 `UNKNOWN`，消失的丢弃）
- 拉取失败 → 提示条 + 允许重试，但**不阻塞提交**（题目拉不到不代表不能核验，后端会按 `UNKNOWN` 判）
- 返回 `[]` → 显示提示：「当前品牌与品类暂无已发布的免责条件，可直接提交。若最终没有适用规则，结论会是「需人工核实」」

### 3.4 申报日

默认今天，`max` 属性设为今天。**前端不做"不能早于 1900 年"这类提示**，交给后端，避免两套文案。

---

## 四、结论卡（`VerifyResultCard.vue`）

核验结果页与记录详情页共用同一个组件，props 接收 §一 的 `VerifyResultVO` / `VerifyRecordDetailVO`（两者字段高度重合，用一个联合类型或两个可选字段都行，但**只写一个模板**）。

### 4.1 六级映射（`verdictLevel` 决定视觉，`verdictStatus` 只做校验）

| level | status | 主文案 | 正文案 | 语义色 |
|---|---|---|---|---|
| 1 | `MANUAL_VERIFY` | 需人工核实 | 未检索到适用的保修规则，建议联系品牌官方客服确认 | 中性（`--ink-3`） |
| 2 | `PRELIM_INELIGIBLE` | 初步不符合 | 命中免责条款，免费保修可能不适用 | `--danger` |
| 3 | `INSUFFICIENT_INFO` | 信息不足 | 缺少保修起算日，无法推算到期日 | `--accent` |
| 4 | `PRELIM_INELIGIBLE` | 初步不符合 | **分两种，见 4.2** | `--danger` |
| 5 | `MANUAL_VERIFY` | 需人工核实 | 存在未确认的免责项或规则冲突 | `--accent` |
| 6 | `PRELIM_ELIGIBLE` | 初步符合 | 该部件在保修期内，可申请免费保修 | `--success` |

**颜色不能是唯一信息载体**：每张卡都必须同时显示 level 编号（如 `L4`）与文案，色盲用户要能读。

### 4.2 第 4 级有两种成因，文案必须区分

- `appliedWarrantyMonths === 0` → 「该部件不在本规则的保障范围内」（不要说"已过保"）
- 否则（`calcExpDate` 存在且早于 `reportDate`）→ 「已过保，超期 N 天」，`N` 用 `reportDate` 与 `calcExpDate` 的天数差算
- 两种都不是（数据异常）→ 兜底显示 level 4 的通用文案

同样的区分也适用于第 6 级：`fallbackToWhole === true` 时追加一行「按整机期限判定（该部件未单独设定保修期）」。

### 4.3 卡内结构

1. 头部：`L{n}` 徽标 + 主文案 + `ruleCode#v{versionNo}` 小字（无规则时不显示）
2. 三格日期：起算日（附来源：开票日 / 签收日 / 购买日）、到期日、申报日。任一为空显示 `—`，**不要显示 `Invalid Date` 或 `null`**
3. 期限来源：`warrantySource === 'USER'` → 「用户手填」；`'RULE'` → 「规则默认」；`null` → `—`
4. 事实确认单回执：遍历 `evidencePackage.exclusions`，每行 `label` + 三态徽标（已触发 / 未触发 / 不确定）。数组为空时整块隐藏，不要留空标题
5. 冲突提示：`evidencePackage.ruleSelection.conflict` 非空时，列出冲突规则的 `ruleCode#v{n}` 与区间，并说明「同级规则区间重叠，无法自动消解，请人工确认」
6. 下一步：按 §1.5 渲染禁用态提示条
7. 底部动作插槽（`<slot name="actions" />`），由各页面决定放什么

### 4.4 日期格式

后端 `LocalDate` 序列化为 `yyyy-MM-dd`，`LocalDateTime` 为 `yyyy-MM-dd HH:mm:ss`。**直接显示字符串，不要 `new Date()` 后再格式化** —— 在东八区之外的机器上会偏移一天，而这是本地开发最常见的"日期怎么少了一天"来源。

---

## 五、证据包面板（`EvidencePanel.vue`）

`<details>` 折叠，默认收起。内容按 §1.4 结构渲染成**可读摘要**（中文标签 + 值），不是原始 JSON：

- 规则选取：适用日及来源、初筛 / 匹配条数、命中规则（编码#版本、权威等级、生效区间、来源链接可点）
- 起算日：值 + 来源
- 期限：来源、部件、月数、到期日、是否回退整机
- 免责条件：逐条 `code` + 声明 + 用户答案 + 是否触发
- 未定义键：`excludedCodes` 非空时单独提示「以下提交项未被规则定义，已忽略」
- 延保：`present` / `count`

**末尾提供「查看原始 JSON」二次折叠**，`<pre>` 输出格式化后的 `evidencePackage`。这条是给答辩演示用的：摘要证明可读性，原始 JSON 证明数据结构化。

---

## 六、页面细则

### 6.1 核验页 `/verify/:assetId?`

顶部步骤条（三段，当前步高亮，已完成的步可点击回退）：

- `01 选择档案`：档案下拉（复用 `GET /api/v1/assets?size=50`）。选中后显示一行摘要卡片。`serviceStatus` 为 `SOLD` / `SCRAPPED` 时禁用「下一步」并说明「该设备状态为已转手 / 已报废，无法发起核验」
- `02 故障与事实确认`：
  - 故障部件：七项单选（`WHOLE` 整机 / `MAINBOARD` 主板 / `PANEL` 屏幕总成 / `BATTERY` 电池 / `ADAPTER` 电源适配器 / `CHARGING_CASE` 充电盒 / `EARBUD_UNIT` 耳机单元）—— 用 segmented control 或 radio 卡片，不要用 `<select>`（七项要一眼看全）
  - 故障名称（选填）、故障描述（选填多行）
  - 申报日（默认今天，`max` 今天）
  - 事实确认单：每题一个 `fieldset` + `legend`（用 `label`），三个 `radio`：`是 TRUE` / `否 FALSE` / `不确定 UNKNOWN`，默认 `UNKNOWN`。题目下方用小号等宽字体显示 `code`
  - 底部：`上一步` / `提交核验`
- `03 结论`：`VerifyResultCard` + `EvidencePanel`，动作插槽放 `查看历史记录`（跳 `/verify/records?assetId={id}`）、`再次核验`

**不要**在任何步骤显示「在保 N 天」「建议维修」这类推算结果 —— 只有第 3 步的结论卡能说话。

### 6.2 记录列表 `/verify/records`

- 标题「核验记录」+ 副标题「每次核验都会留档，结论按当时的规则版本计算」
- 工具条：档案筛选（下拉，可选「全部档案」）
- 表格（`<table>`）：结论徽标 · 品牌型号快照 · 故障部件 · 申报日 · 规则版本 · 核验时间 · 操作（`查看`）
- 档案已被删除的记录**照常显示**（品牌型号来自快照列），不要因为查不到档案就显示空白
- 结论徽标复用 §4.1 的色映射，抽成一个 `VerifyVerdictBadge.vue` 小组件
- 分页器；空态「还没有核验记录」

### 6.3 记录详情 `/verify/records/:id`

- 顶部：返回列表 + 品牌型号 + 核验时间
- 主体：`VerifyResultCard`（同上）+ `EvidencePanel`
- 补充块：故障描述、申报日、**原始作答**（`factAnswers`，逐条 `code` → 答案，中文映射 `TRUE 是 / FALSE 否 / UNKNOWN 不确定`）
- 404（记录不存在或非本人）→ 整页空态「该核验记录不存在或无权查看」+ 返回列表按钮，**不要显示成网络错误**

### 6.4 外壳接线

- `AppLayout.vue`：消费者分支里两个 `disabled` 占位项改成真实 `RouterLink`（`/verify`、`/verify/records`），去掉 `app-nav-tag` 的「P4开放」
- **管理员分支不要加这两项**（管理员侧栏保持 P3 状态）
- 品牌徽标 `P3` → `P4`
- `router/index.ts` 新增三条路由，全部 `requiresAuth: true` + `meta.title`
- `AssetDetailView.vue` 头部动作区加一个「发起核验」按钮（主按钮或次按钮自定，但不要挤掉「编辑档案」的层级），跳 `/verify/{id}`；`serviceStatus` 为 `SOLD` / `SCRAPPED` 时按钮禁用 + `title` 说明原因

---

## 七、样式

- 新样式写 `src/styles/verify.css`，类名 `verify-` 前缀；能复用 `app-` 类的直接复用，不要重造按钮 / 卡片 / 空态
- 只允许用 `tokens.css` 变量取色。§4.1 的六个级别只用 `--danger` / `--danger-bg` / `--accent` / `--accent-light` / `--success` / `--success-bg` / `--ink-3` / `--surface-subtle`
- 图标内联 SVG，1.5px 线宽，不引图标库
- 三态单选必须是真的 `radio`（`fieldset` + `legend`），方向键可切换
- `:focus-visible` 用 `--accent` 2px 外环；结论卡不用颜色作为唯一信息载体
- 375 / 768 / 1024 / 1440 四宽度无页面级横向滚动、无元素重叠；表格在窄屏允许容器内横向滚动（`overflow-x: auto` 加在容器，不加 `body`）

---

## 八、执行顺序（每段结束停下，构建通过再继续）

| 段 | 内容 | 出口条件 |
|---|---|---|
| A | §零 两处后端清理 | `mvn clean verify` 全绿（65 个测试不减少） |
| B | `api/verify.ts` + 类型 + `VerifyVerdictBadge` + `VerifyResultCard` + `EvidencePanel`，用**硬编码假数据**静态渲染六个级别 | `npm run build` 通过；六个级别各截一张图 |
| C | 三步核验页 | `npm run build` 通过；手动走通一次完整流程 |
| D | 记录列表 + 详情 + 侧栏 + 档案详情入口 + `verify.css` | `npm run build` 通过；四宽度截图 |

B 段刻意用假数据先做结论卡，是因为结论卡是这个模块的视觉核心，六个级别、两种第 4 级、回退整机这些分支如果等接口通了再调，会被数据问题干扰。假数据文件放 `src/views/verify/__fixtures__.ts`，D 段结束后**删除或标注仅供演示**，不要留在生产代码里被 import。

---

## 九、浏览器自测清单（逐条记录，交付时填表）

前置：已有一条已发布规则（`IT_PHONE_STD#v1`，含 `LIQUID_DAMAGE`），以及你自己或人类录入的测试档案。

| # | 场景 | 预期 |
|---|---|---|
| 1 | `/verify` 不带 assetId 进入 | 停在 step 1，档案下拉有数据 |
| 2 | 从档案详情点「发起核验」 | 直接进 step 2，step 1 是只读摘要 |
| 3 | 切换故障部件 | 重新拉题；已答答案按 code 保留 |
| 4 | 规则无排除条件时 | 显示「暂无免责条件」提示，仍可提交 |
| 5 | 提交在保设备（无免责触发） | step 3 显示 L6 绿色卡，三个日期正确 |
| 6 | 勾选 `LIQUID_DAMAGE = 是` | L2 红色卡，回执里该项标「已触发」 |
| 7 | 全部答「不确定」 | L5 琥珀卡，回执里有「不确定」项 |
| 8 | 申报日选历史日期，使设备过保 | L4 红色卡，文案是「已过保 N 天」 |
| 9 | 部件不在规则保障范围（月数 0） | L4 红色卡，文案是「不在保障范围」，**不是**「已过保」 |
| 10 | 设备无任何适用规则 | L1 灰色卡，不显示 `ruleCode` |
| 11 | 申报日选明天 | 前端 `max` 拦住；强行改 DOM 提交则后端 400，错误显示在提示条 |
| 12 | 提交后点「再次核验」 | 表单清空，`step` 回 2，`assetId` 保留 |
| 13 | 结论卡展开证据包 | 摘要正确；「查看原始 JSON」能展开格式化 JSON |
| 14 | 记录列表 | 刚才的记录在最上面，结论徽标与详情一致 |
| 15 | 逻辑删除该档案后再看记录 | 记录**仍可见**，品牌型号不空白 |
| 16 | 用另一个账号访问该记录详情 URL | 显示「不存在或无权查看」空态，不是网络错误 |
| 17 | 侧栏 | 消费者能看到两个新入口；管理员看不到 |
| 18 | 四宽度（375 / 768 / 1024 / 1440） | 无横向滚动、无重叠、结论卡不破版 |
| 19 | 键盘走完 step 2 | Tab 顺序合理，三态单选可用方向键切换，`:focus-visible` 可见 |
| 20 | Console | 全程无报错、无 Vue warning |

---

## 十、验收标准

1. §零 两处清理完成，`mvn clean verify` 全绿且测试数不少于 65
2. 20 条自测全部通过，记录表填满
3. 六个级别都有真实数据跑出来的截图（不是只有假数据）
4. 第 4 级的两种成因（过保 / 不在保障范围）文案确实不同
5. 结论卡在核验结果页与记录详情页是**同一个组件**，不是复制两份
6. `npm run build` 通过（含 `vue-tsc`），`npm run lint` 无 error
7. 四宽度截图齐全
8. 假数据 fixture 已删除或明确标注，不被生产代码引用
9. 前端没有自己造 `/official-channels/lookup` 或任何 P5 的接口

---

## 十一、绝对禁止

- 改 `RULES.md`、`AGENTS.md`、`init.sql`；执行 DDL、清库
- 在前端写六级判定逻辑（颜色映射是展示，不是判定）
- 用 `new Date()` 解析后端日期字符串后再格式化
- 自己造官方渠道 / 价格 / 红线接口；在任何页面写「建议换新 / 建议维修」
- 拆成三个路由，或用 `sessionStorage` 传递核验结果
- 把 `evidencePackage` 直接 `JSON.stringify` 当主要内容展示（摘要才是主体，原始 JSON 是附带）
- 展示「在保剩余天数」这类推算值（第 3 步之外）
- 引入任何新依赖
- 把「构建通过」说成「流程跑通」；未验证项必须在汇报里单列

---

## 十二、交付汇报格式

1. 改动文件清单（新增 / 修改），标注 A / B / C / D 段
2. §零 两处清理的具体 diff 摘要 + `mvn clean verify` 输出
3. `VerifyResultVO` / `VerifyRecordVO` 对应的 TS 类型定义（贴代码），并说明与 P4-01 草案的差异
4. 20 条自测记录表（实际结果 + 通过与否 + 备注）
5. 六个级别的结论卡截图（至少 L1 / L2 / L4-过保 / L4-不在范围 / L5 / L6）
6. 四宽度截图
7. 与本单的偏差及原因
8. 遗留问题与未验证项

本单结束后 P4 阶段完成，不要自行开始 P5（经济性红线），等确认。
