# P5-01 · 经济性红线 + 官方渠道查询 + 全阶段联调

你是本项目的 Coding Agent。P5 是**最后一个阶段**，也是 `AGENTS.md` §7 里定义的「联调」阶段：把经济性红线接进核验流程，补上消费者侧的官方渠道查询，然后把整条主流程从头到尾走通。

本单的验收硬指标只有一句：**恰好 65% 不触发，略高于 65% 触发**。

---

## 零、开工前：已由人类完成的清理（不要重复，也不要用回旧写法）

| # | 事项 | 现状 |
|---|---|---|
| 0.1 | `AdminOfficialChannelController` 的**双路由别名** `/api/v1/admin/channels` | 已移除，只保留 `/api/v1/admin/official-channels`（AGENTS §6 的唯一口径）。前端本来就调的是后者，别名属于历史残留 |
| 0.2 | `application.yml` 里 Redis 的 `timeout` / `connect-timeout` / `max-wait` 被改成 `8s` | 已恢复 `3s`。调大超时不会减少失败，只会让每个请求多阻塞几秒、更快耗尽 Tomcat 线程。若再出现 `RedisCommandTimeoutException`，**先抓堆栈再动配置**（RULES §9） |
| 0.3 | `GlobalExceptionHandler` 新增 `NoResourceFoundException → 404` | **保留**，这是正确的改进：未知路径不该降级成 500 |

以上三项已 `mvn test` 验证，66 个测试全绿。

### 0.4 仍然要你做的两件事

1. **`frontend/src/views/verify/__fixtures__.ts`**：目前没被任何生产代码 import，但文件还在 `src/` 下会被类型检查覆盖。交付前删除，或移到 `docs/demo/` 并改掉 `@/api/types` 的导入。
2. **`alert()` 还没清干净**。上一轮只改了 `ChannelListView.vue` 与 `RuleListView.vue`，其余仍在用原生弹窗：

   | 文件 | 行 | 用途 |
   |---|---|---|
   | `views/admin/RuleEditView.vue` | 395 / 398 / 426 | 保存成功、发布成功 |
   | `views/admin/ChannelEditView.vue` | 192 / 196 | 保存成功、创建成功 |
   | `views/asset/AssetDetailView.vue` | 102 / 114 / 140 / 152 / 164 | 部件、延保、删除失败 |

   做法：把现在散落在两个 admin 列表页里的 `admin-banner error` 抽成 `components/AppNotice.vue`（props：`type: 'error' | 'success'`、`message`、`closable`，`role="alert"` 给错误、`role="status"` 给成功），统一替换这 10 处 `alert()`。
   **原生 `confirm()` 保留**——那是二次确认，替换成本高于收益，不在本轮范围。

---

## 一、范围

### 做

- `engine/redline` 经济性红线引擎（纯函数）+ 单元测试
- `app.redline.repair-new-ratio` 配置项 + `@ConfigurationProperties`
- `GET /api/v1/official-channels/lookup`（消费者侧，AGENTS §6 已列出但前几阶段未实现）
- `evaluate` 增加可选 `servicePriceId`，第 4 级时计算红线并写入 `next_action.redline`
- 前端：结论卡的红线评估区、官方渠道真实信息、记录详情页的红线回显
- §零.4 的 `alert()` 清理
- **全阶段联调**：从注册 → 建档案 → 核验 → 看记录，跑完整条主流程

### 不做（越界即返工）

- **商家、询价单、报价、TOPSIS 多方案比选** —— `init.sql` 文件头明确写了「不含（后续再加）：商家与询价报价表、TOPSIS 快照」，`ErrorCode` 里那几个 `MERCHANT_*` / `INQUIRY_*` / `DECISION_OPTIONS_INSUFFICIENT` 是早期预留，**本轮不实现，也不要删**
- 维修方案的排序、推荐、比价列表
- 凭证 OCR、图片上传、定时提醒
- 修改 `RULES.md`、`AGENTS.md`、`init.sql`；任何 DDL
- 新增依赖（红线用 `BigDecimal`，不需要任何新库）
- 改动 P1–P4 已验收的接口契约（`evaluate` 只做**新增可选字段**，不改既有字段）

---

## 二、红线算法（RULES §5.6，逐字实现）

```
repairPrice = brand_service_price.reference_price
newPrice    = consumer_asset.current_ref_price
suggestReplace = repairPrice > newPrice × threshold     // 严格大于
```

四条硬要求：

1. **阈值不做魔法数字**。放 `application.yml` 的 `app.redline.repair-new-ratio`（非敏感业务配置，RULES §5.6 明令不许放 `application-local.yml`），用 `@ConfigurationProperties` 读
2. **金额一律 `BigDecimal`**，比较用 `compareTo`。禁止 `doubleValue()`、禁止 `a > b` 直接比 `BigDecimal`（那是引用比较的坑）
3. **恰好 65% 不触发**。`repairPrice.compareTo(newPrice.multiply(threshold)) > 0` 才触发
4. `newPrice` 为空或 `<= 0` → **不计算**，返回 `evaluated = false` / `reason = "MISSING_NEW_PRICE"`，不要抛异常（缺新品参考价是用户的正常状态，不是错误）

`ratio` 用 `repairPrice.divide(newPrice, 4, RoundingMode.HALF_UP)` 保留 4 位，展示时再转百分比 2 位。

### 2.1 引擎契约（`engine/redline`）

```java
public record RedlineInput(
        BigDecimal repairPrice,
        BigDecimal newPrice,
        BigDecimal threshold,        // 由 service 从配置传入，引擎不读配置
        String serviceItemName,
        String priceNote
) {}

public record RedlineResult(
        boolean evaluated,
        String reason,               // OK / MISSING_NEW_PRICE
        BigDecimal repairPrice,
        BigDecimal newPrice,
        BigDecimal ratio,            // evaluated=false 时为 null
        BigDecimal threshold,
        boolean suggestReplace,
        String serviceItemName,
        String priceNote
) {}

public class RedlineEngine {
    public RedlineResult evaluate(RedlineInput input) { ... }
}
```

纯净性同 `RuleTreeEngine`：不加 `@Service`、不 import Spring / MyBatis / IO、不调 `LocalDate.now()`、无静态可变状态。

### 2.2 单元测试（8 条，全部必须有）

| # | 输入 | 期望 |
|---|---|---|
| 1 | 维修 650.00 / 新品 1000.00 / 阈值 0.65 | `suggestReplace = false`（**恰好 65%**） |
| 2 | 维修 650.01 / 新品 1000.00 | `suggestReplace = true`（**略高于 65%**） |
| 3 | 维修 649.99 / 新品 1000.00 | `false` |
| 4 | 维修 600.00 / 新品 1000.00 | `false`，`ratio = 0.6` |
| 5 | 新品价 `null` | `evaluated = false`，`reason = MISSING_NEW_PRICE` |
| 6 | 新品价 `0` | 同上 |
| 7 | 维修 0.00 | `false`，`ratio = 0` |
| 8 | 阈值传 0.80，维修 700.00 / 新品 1000.00 | `false`（证明阈值真的是入参、没被硬编码成 0.65） |

第 1、2 条就是 `AGENTS.md` §7 的 P5 验收项，必须是单测而不只是"手动点了一下"。

---

## 三、官方渠道查询接口

`GET /api/v1/official-channels/lookup?brandName=&categoryCode=&componentType=`

权限：**登录用户**（不是 ADMIN）。放 `controller/OfficialChannelController`，不要放 `admin` 子包。

参数：

| 参数 | 必填 | 说明 |
|---|---|---|
| `brandName` | 是 | 档案品牌 |
| `categoryCode` | 是 | 档案品类 |
| `componentType` | 否 | 给了就返回「该部件 + 不限部件（`component_type IS NULL`）」两类价目 |

出参：

```jsonc
{
  "channel": {
    "id": 1, "brandName": "测试品牌", "categoryCode": "PHONE",
    "officialHotline": "0000-00000000",
    "warrantyQueryUrl": null, "serviceMapUrl": null, "onlineRepairUrl": null,
    "mailRepairGuide": null
  },
  "prices": [
    { "id": 3, "serviceItemName": "更换屏幕总成", "componentType": "PANEL",
      "referencePrice": 599.00, "priceNote": "含工时费" }
  ]
}
```

- **查不到渠道返回 200 + `{ "channel": null, "prices": [] }`**，不要 404。查不到官方渠道是常态，不是错误
- 品牌匹配做归一化（去首尾空格、去内部空格、`toLowerCase`），与 `RuleTreeEngine.normalize` 同一套规则
- `prices[].id` 必须有——前端要靠它提交 `servicePriceId`。注意这与 `AdminChannelVO.prices`（不带 id，整表替换语义）不同，**不要复用那个 VO**

---

## 四、`evaluate` 的扩展

### 4.1 请求体新增可选字段

```jsonc
{ "assetId": 12, "faultComponent": "PANEL", "reportDate": "2026-10-30",
  "factAnswers": { }, "servicePriceId": 3 }     // ← 新增，可空
```

校验（`servicePriceId` 非空时，逐项）：

1. 价目存在 → 否则 400 `PARAMETER_INVALID`「所选维修项不存在」
2. 价目所属渠道的品牌 + 品类，与档案的品牌 + 品类归一化后一致 → 否则 400「所选维修项与设备品牌或品类不匹配」（防止拿别的品牌的价目算自己的红线）

### 4.2 计算时机

- **仅 `verdictLevel == 4` 时计算**。第 4 级有两种成因（过保、部件月数为 0 即不在保障范围），**两种都算**。理由：两种成因下用户都要自费，正是需要比价的场景；RULES §5.6 的「过保」按结果理解而非按成因理解。这一点写进汇报
- 非第 4 级时若传了 `servicePriceId`：**忽略并打 `info` 日志**，不写 `redline`，也不报错（前端可能带着旧选择重提）
- 不传 `servicePriceId`：不计算，`next_action` 里没有 `redline` 键

### 4.3 `next_action.redline` 结构

```jsonc
"redline": {
  "evaluated": true,
  "reason": "OK",
  "serviceItemName": "更换屏幕总成",
  "repairPrice": 599.00,
  "newPrice": 899.00,
  "ratio": 0.6663,
  "threshold": 0.65,
  "suggestReplace": true
}
```

- `evaluated = false` 时 `reason = "MISSING_NEW_PRICE"`，`ratio = null`，但 `repairPrice` / `newPrice` 照给（前端要能显示「维修 599 元，但缺少新品参考价」）
- **不要**在 `next_action` 里放"建议文案"，文案由前端根据 `suggestReplace` 与 `ratio` 拼——后端给数据和判断，前端给措辞

### 4.4 记录只增不改

红线结果随 `evaluate` 一起落库（`next_action` 是 `warranty_verify_record` 的一列）。**已经写入的记录不允许为了补红线去 `UPDATE`**（RULES §3.5：核验记录只增不改）。

所以前端"选维修项 → 算红线"的动作，实现方式是**带着 `servicePriceId` 重新提交一次 `evaluate`**，产生一条新记录。UI 必须明确告知用户这一点（见 §五.1）。

---

## 五、前端

### 5.1 结论卡的红线评估区（`components/RedlinePanel.vue`）

只在 `verdictLevel === 4` 时渲染，分三段：

1. **官方渠道信息**：调 `/official-channels/lookup`（品牌 + 品类 + 当前故障部件）
   - `channel` 有值时：显示热线（`<a href="tel:...">`）+ 三个入口链接（`target="_blank"` + `rel="noopener noreferrer"`）+ 寄修说明（折叠）
   - `channel` 为 `null` 时：「暂无该品牌品类的官方渠道信息」
2. **维修项选择与计算**
   - `prices` 非空：下拉「选择官方保外维修项」（显示 `serviceItemName` + `referencePrice` 元 + `priceNote`），按钮「计算换新建议」
   - `prices` 为空：「暂无可用的保外参考价目」
   - 点击按钮：**带上 `servicePriceId` 重新提交 `evaluate`**（沿用当前故障部件与答案），按钮下方常驻一行小字「该操作会新增一条核验记录」。这是对"记录只增不改"的诚实交代，不能藏
3. **结果展示**（`nextAction.redline` 存在时）
   - 横向对比条：`维修价 599` vs `新品价 899`，在 65% 位置画一条刻度线（虚线 + 标注「换新阈值 65%」）
   - 文案：`suggestReplace === true` → 「维修价已达新品参考价的 66.6%，超过 65% 阈值，**建议考虑换新**」；`false` → 「维修价占新品参考价的 44.3%，在 65% 阈值以内，**可优先维修**」
   - `evaluated === false` → 「维修 599 元；该设备缺少新品参考价，无法判断是否值得换新」
   - **配色不要用红绿**。红绿在本项目里是「不符合 / 符合」的语义，这里表达的是"性价比"，用中性色 + 阈值线 + 明确文字。`suggestReplace` 时把阈值线右侧区域用 `--accent-light` 填一层即可

### 5.2 官方渠道信息替换占位

P4 阶段 `nextAction.type === 'OFFICIAL_LINK'` 渲染的是禁用提示条「官方售后渠道与保外参考价将在后续版本接入」。现在 lookup 有了：

- 查到渠道 → 换成真实信息（同 §5.1 第 1 段，复用同一段模板）
- 查不到 → 保留「暂无官方渠道信息」

### 5.3 记录详情页

`nextAction.redline` 存在时，在结论卡下方复用 `RedlinePanel` 的**结果段**（不要再查一次 lookup，也不要再给"计算"按钮——历史记录是只读快照）。

### 5.4 样式

- 新样式追加到 `src/styles/verify.css`，类名 `redline-` 前缀
- 只用 `tokens.css` 变量；对比条用 `--line` / `--accent` / `--accent-light`
- 四个宽度（375 / 768 / 1024 / 1440）下对比条不能溢出、阈值标注不能压字

---

## 六、执行顺序（每段结束停下，构建通过再继续）

| 段 | 内容 | 出口条件 |
|---|---|---|
| A | `engine/redline` + 配置项 + 8 条单测 | `mvn clean verify` 全绿；8 条逐条列名 |
| B | lookup 接口 + `evaluate` 扩展 + 后端测试 | `mvn clean verify` 全绿 |
| C | `AppNotice.vue` + 清理 10 处 `alert()` + 删除 `__fixtures__.ts` | `npm run build` / `lint` 通过 |
| D | `RedlinePanel` + 结论卡集成 + 官方渠道替换 + 记录详情 | `npm run build` 通过 |
| E | 全阶段联调 | 下面 16 条用例全部记录 |

---

## 七、联调用例（逐条记录，交付时填表）

前置：一条已发布规则（`IT_PHONE_STD#v1`，含排除条件），一台带 `current_ref_price` 的测试档案，一个官方渠道 + 价目（维修价 650.00）。

| # | 场景 | 预期 |
|---|---|---|
| 1 | 维修 650.00 / 新品 1000.00 | `suggestReplace = false`，`ratio = 0.65`（**恰好 65% 不触发**） |
| 2 | 维修 650.01 / 新品 1000.00 | `suggestReplace = true`（**略高触发**） |
| 3 | 档案无 `current_ref_price` | `evaluated = false`、`reason = MISSING_NEW_PRICE`，页面提示缺新品参考价 |
| 4 | 档案 `current_ref_price = 0` | 同上 |
| 5 | 第 6 级结论带 `servicePriceId` | 不计算，`next_action` 无 `redline` 键 |
| 6 | 第 4 级（部件月数 0）带 `servicePriceId` | 计算（两种成因都算） |
| 7 | 传其他品牌的 `servicePriceId` | 400「所选维修项与设备品牌或品类不匹配」 |
| 8 | 传不存在的 `servicePriceId` | 400「所选维修项不存在」 |
| 9 | `lookup` 查无渠道 | 200 `{channel: null, prices: []}`，前端显示「暂无官方渠道信息」 |
| 10 | `lookup` 带 `componentType=PANEL` | 只返回 PANEL 与不限部件的价目 |
| 11 | 计算红线后看记录列表 | **新增一条**记录；旧记录内容不变 |
| 12 | 记录详情页 | 能看到红线结果，且没有「计算」按钮 |
| 13 | 恰好 65% 与 65.01% 的页面截图 | 两张结论文案不同（验收硬指标，必须截） |
| 14 | 主流程全跑：注册 → 登录 → 建档案 → 加部件 → 核验（L6）→ 核验（L4）→ 算红线 → 看记录 | 全程无报错 |
| 15 | 四宽度 375 / 768 / 1024 / 1440 | 无横向滚动；对比条与阈值标注不破版 |
| 16 | 浏览器 Console | 全程无报错、无 Vue warning |

---

## 八、验收标准

1. 8 条红线单测全绿，逐条列名；第 1、2 条对应 `AGENTS.md` §7 的 P5 验收项
2. 16 条联调用例全部通过，记录表填满
3. `grep -rn "0.65" backend/src` 只在 `application.yml` 与单测里出现，业务代码里没有硬编码阈值
4. `grep -rn "alert(" frontend/src` 结果为 0（`confirm(` 允许保留）
5. `engine/redline` 纯净性 grep 为 0（同 `engine/ruletree` 的检查命令）
6. `mvn clean verify` 全绿；`npm run build`（含 `vue-tsc`）与 `npm run lint` 通过
7. 恰好 65% 不触发、65.01% 触发，各有单测 + 页面截图
8. 记录只增不改：算红线不 `UPDATE` 任何已有记录
9. `__fixtures__.ts` 已删除或移出 `src/`
10. 四宽度截图齐全

---

## 九、绝对禁止

- 改 `RULES.md`、`AGENTS.md`、`init.sql`；执行 DDL、清库、`TRUNCATE`、无 `WHERE` 的 DELETE
- 实现商家 / 询价 / 报价 / TOPSIS 任何一部分；删除 `ErrorCode` 里预留的 `MERCHANT_*` / `INQUIRY_*` 码
- 把阈值 0.65 写进 Java 代码、SQL 或前端
- 用 `double` / `float` 做金额比较；用 `equals` 比 `BigDecimal`（必须 `compareTo`）
- 为了补红线去 `UPDATE` 已有的 `warranty_verify_record` 行
- 在红线里做方案排序、多方案推荐、评分模型
- 硬编码品牌 / 价目来"让用例跑通"——测试数据一律 `IT_` 前缀或明显虚构值（RULES §5.8）
- 新增依赖
- 把「构建通过」说成「联调通过」；未验证项必须在汇报里单列

---

## 十、交付汇报格式

1. 改动文件清单（新增 / 修改 / 删除），标注 A–E 段
2. `RedlineInput` / `RedlineResult` 定义（贴代码）+ 引擎是否加 `@Service` 及理由
3. 8 条红线单测清单（用例名 + 通过与否 + 断言要点）
4. `grep -rn "0.65" backend/src` 与 `grep -rn "alert(" frontend/src` 的原样输出
5. `mvn clean verify` 与 `npm run build` / `lint` 输出摘要
6. 16 条联调用例记录表（实际结果 + 通过与否 + 备注）
7. 恰好 65% 与 65.01% 的两张对比截图 + 四宽度截图
8. 「第 4 级两种成因都计算红线」这一决策的说明
9. 与本单的偏差及原因
10. 遗留问题与未验证项

P5 结束后本项目 MVP 阶段完成。不要自行扩展范围，等人类确认后再考虑后续。
