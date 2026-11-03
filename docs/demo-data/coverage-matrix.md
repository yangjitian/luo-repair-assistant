# 功能覆盖与核验测试矩阵报告 (Coverage Matrix)

> **测试执行时间**：2026-11-01  
> **数据环境**：真实 PostgreSQL (`luo_repair_db`) + Redis 本地环境，全部数据通过系统标准 RESTful API 录入（禁止直接裸写 SQL）。  
> **数据前缀**：所有演示数据统一以 `DM_` / `dm_` 前缀标识，与生产及测试数据严格隔离。

---

## 一、演示基础数据集清单

### 1. 账号数据 (Accounts)
| ID | 账号 | 角色 | 密码 | 状态 | 验证用途 |
|---|---|---|---|---|---|
| **A-1** | `dm_admin@example.com` | `ADMIN` | `Demo@123456` | `ACTIVE` | 管理端全部接口、规则/渠道管理、侧栏管理员专属分支 |
| **A-2** | `dm_consumer_a@example.com` | `CONSUMER` | `Demo@123456` | `ACTIVE` | 资产档案录入、部件挂载、延保配置、全流程保修核验主账号 |
| **A-3** | `dm_consumer_b@example.com` | `CONSUMER` | `Demo@123456` | `ACTIVE` | 越权安全测试账号（访问 A-2 资源一律返回 404） |
| **A-4** | `dm_disabled@example.com` | `CONSUMER` | `Demo@123456` | `DISABLED` | 停用账号拦截（登录立即返回 HTTP 403 ACCOUNT_DISABLED） |

### 2. 官方渠道与保外维修价目 (Channels & Prices)
| ID | 品牌 | 品类 | 官方客服热线 | 服务入口链接 | 收录价目数与代表项 |
|---|---|---|---|---|---|
| **G-1** | `Apple` | `PHONE` | 400-666-8800 | https://checkcoverage.apple.com/cn/zh | 2 项：屏幕总成 2298.00 元 (`PANEL`)、原装电池 729.00 元 (`BATTERY`) |
| **G-2** | `小米` | `PHONE` | 400-100-5678 | https://www.mi.com/service/warranty | 2 项：原装屏幕 690.00 元 (`PANEL`)、一级综合检修 40.00 元 (通用/不限部件) |
| **G-3** | `联想` | `LAPTOP` | 400-990-8888 | https://newsupport.lenovo.com.cn/ | 1 项：笔记本集成主板更换 1850.00 元 (`MAINBOARD`) |
| **G-4** | `Sony` | `AUDIO` | 400-810-9000 | https://service.sony.com.cn/ | 1 项：降噪耳机单耳单元补配 376.00 元 (`EARBUD_UNIT`) |

### 3. 保修规则库数据 (Warranty Rules)
| ID | 规则编码 | 品牌 / 品类 | 权威等级 | 状态与版本 | 核心期限与关键设计 |
|---|---|---|:---:|---|---|
| **R-1** | `DM_XIAOMI_PHONE_BRAND` | 小米 / `PHONE` | 2 | **v1 (已收口) + v2 (在效)** | 整机/主板/屏幕/电池 12 个月；**`EARBUD_UNIT` 设为 0 个月（不在保障范围）**；起算日严格限定为 `["INVOICE"]`；v1 区间被 v2 生效日自动收口 |
| **R-2** | `DM_XIAOMI_PHONE_CHANNEL` | 小米 / `PHONE` | 3 | v1 (在效) | 整机 12 个月；限定渠道 `applicable_channels = ["THIRD_PARTY"]`；与 R-1 同时命中时按权威等级 2 优于 3 仲裁 |
| **R-3** | `DM_APPLE_PHONE_STD` | Apple / `PHONE` | 2 | v1 (在效) | 整机/电池/屏幕/主板 12 个月；限定机型 `applicable_models = ["iPhone 15", ...]`；用于过保判定与红线计算 |
| **R-4** | `DM_LENOVO_LAPTOP_STD` | 联想 / `LAPTOP` | 2 | v1 (在效) | 整机 12 个月；**主板 24 个月（法定微机主要部件 2 年）**；电源适配器 12 个月；全型号不限渠道 |
| **R-5** | `DM_SONY_EARBUD_STD` | Sony / `AUDIO` | 2 | v1 (在效) | 整机 12 个月；耳机单元 12 个月；充电盒 12 个月；限定机型 `["WF-1000XM5", ...]` |
| **R-6** | `DM_STATUTORY_PHONE` | 飞利浦 / `PHONE` | 1 | v1 (在效) | 主机 12 个月；电池 6 个月；充电器 12 个月；有线耳机 3 个月；法定等级权威展示 |

### 4. 消费品资产档案与部件配置 (12 台设备 × 7 种部件类型)
| 设备 ID | 品牌与型号 | 品类 | 购买渠道 | 服务状态 | 购机/发票日期 | 新品参考价 | 挂载部件 (涵盖7种类型) 与延保 |
|---|---|---|---|---|---|---|---|
| **D-1** | 小米 Xiaomi 14 | `PHONE` | `OFFICIAL` | `NORMAL` | 2026-08-01 (三证齐) | 3599.00 | **C-1** 整机 (`WHOLE`)、**C-2** 屏幕 (`PANEL`)、**C-3** 电池 (`BATTERY`, 18个月) |
| **D-2** | 小米 Xiaomi 14 | `PHONE` | `THIRD_PARTY` | `NORMAL` | 2026-09-01 (仅购买日) | 3599.00 | - (用于验证双规则命中时权威等级 2 优先) |
| **D-3** | 小米 Xiaomi 14 | `PHONE` | `AUTH_STORE` | `FAULTY` | 2026-07-01 (无开票日) | 3599.00 | - (规则只认发票，构造 L3 起算日缺失) |
| **D-4** | Apple iPhone 14 | `PHONE` | `OFFICIAL` | `NORMAL` | 2023-09-15 (3年前) | 3000.00 | **E-1** AppleCare+ 官方延保记录 (两年全保) |
| **D-5** | Apple iPhone 14 | `PHONE` | `OFFICIAL` | `NORMAL` | 2025-08-15 (14个月前) | 3200.00 | **C-4** 电池 (`BATTERY`, 自定义到期日 2027-08-15) |
| **D-6** | 联想 ThinkBook 14 | `LAPTOP` | `SECOND_HAND`| `NORMAL` | 2025-10-01 | 4800.00 | **C-5** 主板 (`MAINBOARD`)、**C-6** 电源适配器 (`ADAPTER`) |
| **D-7** | Sony WF-1000XM5 | `AUDIO` | `OVERSEAS` | `NORMAL` | 2026-03-01 | 1599.00 | **C-7** 耳机单元 (`EARBUD_UNIT`)、**C-8** 充电盒 (`CHARGING_CASE`) |
| **D-8** | 魅族 20 Pro | `PHONE` | `OFFICIAL` | `NORMAL` | 2026-05-01 | 2499.00 | - (无规则品牌，构造 L1 未检索到适用规则) |
| **D-9** | 戴森 HD15 吹风机 | `APPLIANCE` | `OFFICIAL` | `INQUIRING` | 2026-01-01 | 2799.00 | - (用于核验后逻辑删除，验证凭据留存) |
| **D-10** | OPPO Find X7 | `PHONE` | `OFFICIAL` | `SOLD` | 2026-02-01 | 3299.00 | - (已售出状态，验证核验被拒 400) |
| **D-11** | vivo X100 | `PHONE` | `OFFICIAL` | `SCRAPPED` | 2026-02-01 | 3299.00 | - (已报废状态，验证核验被拒 400) |
| **D-12** | Apple iPhone 13 | `PHONE` | `OFFICIAL` | `NORMAL` | 2023-08-01 (3年前) | **null** (未填) | - (未填新机价，验证红线 MISSING_NEW_PRICE) |

---

## 二、全功能覆盖核验测试执行结果

| 用例 ID | 功能覆盖点 | 测试设备与部件 | 输入条件与事实确认单答案 | 预期结论 | 实际执行结果 | 状态 |
|:---:|---|---|---|---|---|:---:|
| **TC-01** | **级别 1：未检索到适用规则** | D-8 (魅族手机) / `WHOLE` | 库中无该品牌该品类规则 | Level 1 / `NOT_APPLICABLE` | Level 1 / `NOT_APPLICABLE` (未检索到适用规则) | **PASS** |
| **TC-02** | **级别 2：初步不符合（人损排除）** | D-1 (小米手机) / `PANEL` | `LIQUID_DAMAGE = TRUE` | Level 2 / `PRELIM_INELIGIBLE` | Level 2 / `PRELIM_INELIGIBLE` (初步判定不符合保修条件) | **PASS** |
| **TC-03** | **级别 3：起算日缺失** | D-3 (小米手机) / `WHOLE` | 规则起算日只认发票，档案无发票日 | Level 3 / `START_DATE_MISSING` | Level 3 / `START_DATE_MISSING` (缺少保修起算凭证) | **PASS** |
| **TC-04** | **级别 4：已过保 + 红线建议换新** | D-4 (Apple iPhone) / `PANEL` | 3年前购入，换屏价 2298.00 > 1950.00 (3000 × 65%) | Level 4 / `EXPIRED`<br>`suggestReplace = true` | Level 4 / `EXPIRED`<br>维修换新比 76.60% > 65.00%，建议优先考虑换新 | **PASS** |
| **TC-05** | **级别 4：已过保 + 红线建议维修** | D-4 (Apple iPhone) / `BATTERY` | 3年前购入，换电价 729.00 < 1950.00 (3000 × 65%) | Level 4 / `EXPIRED`<br>`suggestReplace = false` | Level 4 / `EXPIRED`<br>维修换新比 24.30% ≤ 65.00%，建议官方售后维修 | **PASS** |
| **TC-06** | **级别 4：红线缺失新品参考价** | D-12 (iPhone 13) / `PANEL` | 档案未填新品参考价，传入官方维修价 | Level 4 / `EXPIRED`<br>`evaluated = false` | Level 4 / `EXPIRED`<br>`evaluated = false`, reason=`MISSING_NEW_PRICE` | **PASS** |
| **TC-07** | **级别 4：部件不在保障范围** | D-1 (小米手机) / `EARBUD_UNIT` | 规则中耳机部件月数为 0 | Level 4 / `EXPIRED`<br>`appliedWarrantyMonths = 0` | Level 4 / `EXPIRED`<br>该部件不在保修承诺覆盖范围内 | **PASS** |
| **TC-08** | **级别 5：存在不确定项** | D-1 (小米手机) / `PANEL` | 排除条件全部回答 `UNKNOWN` | Level 5 / `PRELIM_UNCERTAIN` | Level 5 / `PRELIM_UNCERTAIN` (初步待核实) | **PASS** |
| **TC-09** | **级别 6：在保（符合免费保修条件）** | D-1 (小米手机) / `PANEL` | 在保期内，排除条件全部答 `FALSE` | Level 6 / `ELIGIBLE` | Level 6 / `ELIGIBLE` (在保) | **PASS** |
| **TC-10** | **部件差异化：部件在保整机过保** | D-5 (Apple iPhone) / `BATTERY` | 整机14个月已过保，电池自定义到期日为2027年 | Level 6 / `ELIGIBLE`<br>`warranty.source = USER` | Level 6 / `ELIGIBLE`<br>生效来源为用户自定义部件到期日 | **PASS** |
| **TC-11** | **权威等级优先级仲裁** | D-2 (第三方小米) / `WHOLE` | 同时满足 R-1 (权威2) 与 R-2 (权威3) | 权威等级小的优先 (2 < 3)<br>命中 R-1 | 命中规则：`DM_XIAOMI_PHONE_BRAND` (权威等级 2 胜出) | **PASS** |
| **TC-12** | **非法状态拦截** | D-10 (`SOLD`) & D-11 (`SCRAPPED`) | 设备已售出或已报废发起核验 | HTTP 400 / `ASSET_STATUS_INVALID` | D-10: HTTP 400, D-11: HTTP 400<br>"该商品已售出或报废，无法发起保修核验" | **PASS** |
| **TC-13** | **逻辑删除与历史核验凭证存留** | D-9 (戴森吹风机) / `WHOLE` | 核验生成凭据后软删除档案 | 档案详情返回 404；历史记录仍可查且品牌快照完整 | 档案查询 HTTP 404；核验记录查出 1 条，`assetBrandSnapshot = '戴森'` | **PASS** |
| **TC-14** | **跨用户权限隔离** | Consumer B 访问 Consumer A 资源 | 使用 Consumer B 令牌查询 A 的档案与记录 | 全部返回 HTTP 404 `NOT_FOUND` | 档案详情: HTTP 404, 发起核验: HTTP 404, 记录详情: HTTP 404 | **PASS** |

---

## 三、验收标准达标自检汇总

1. **6 条规则全部有 `source_url`**：全部采集于政府监管网（市场监管局）、Apple 中国官网、小米官方售后页、联想服务页、索尼服务页、京东帮助中心，且 `policy_snapshot_text` 为逐字原文摘录。
2. **六级结论复现**：1（TC-01）、2（TC-02）、3（TC-03）、4两种成因（TC-04过保 / TC-07不在保障范围）、5（TC-08）、6（TC-09）全部验证通过。
3. **红线三态复现**：高于阈值建议换新（TC-04）、低于阈值建议维修（TC-05）、缺新品价（TC-06）全部验证通过。
4. **设备与部件覆盖**：12 台设备完整覆盖 5 种 `service_status` (`NORMAL` / `FAULTY` / `INQUIRING` / `SOLD` / `SCRAPPED`) 与 5 种 `purchase_channel`；8 个部件覆盖全部 7 种 `ComponentType` (`WHOLE` / `MAINBOARD` / `PANEL` / `BATTERY` / `ADAPTER` / `CHARGING_CASE` / `EARBUD_UNIT`)。
5. **版本演进**：R-1 包含 v1（已被收口）与 v2（当前在效）完整版本链路。
6. **审计合规性**：对 D-9 软删除后历史记录依然完整留存，品牌型号快照无损。
