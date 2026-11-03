# RULES.md — 项目硬约束

> 本文件是**不可违反的规则**。与 AGENTS.md 或聊天指令冲突时，以本文件为准；
> 发现规则与现有代码/SQL 矛盾时，**停止并向人类报告**，不要自行取舍。
> 标注【待确认】的条目是尚未经人类拍板的默认假设，实现前先确认。

## 1. MVP 范围

**范围内**
- 消费者注册/登录；管理员登录（管理员只能由初始化 SQL 创建）
- 商品档案增删改查，含核心部件、延保记录（用户**手动录入**）
- 管理员后台，**仅限**维护：保修规则（含部件月数、排除条件）、品牌官方渠道与保外参考价
- 保修六级核验（确定性规则引擎）与核验记录查询
- 过保时的经济性红线判断（见 §5.6）

**范围外（禁止实现；也不要建对应的表、字段、空接口、占位类）**
OCR / LLM / Spring AI、凭证上传与对象存储、商家角色及入驻/询价/报价、TOPSIS、到期提醒与定时任务、问答助手、PDF/Excel 导出、序列号加密存储。
要扩大范围，先让人类确认。

## 2. 技术基线

| 项 | 约束 |
|---|---|
| JDK / 框架 | Java 21、Spring Boot 4.1.x、Spring Security 7 |
| 构建 | Maven 3.9.6，直接用 `mvn`，仓库不带 wrapper |
| 数据库 | PostgreSQL 16；建库脚本 `backend/sql/init.sql`；实例部署在云服务器 |
| 持久层 | MyBatis-Plus，**必须**用 `mybatis-plus-spring-boot4-starter`，禁止用 `-spring-boot3-starter` |
| JSONB | Spring Boot 4 默认 Jackson 3，JSONB 字段用 `Jackson3TypeHandler`；若启动报 mybatis-spring 版本过旧，显式声明 `org.mybatis:mybatis-spring:4.0.0` |
| 工具类 | Hutool 5.8.47，按模块引入（见 §4） |
| Redis | 7.2，部署在云服务器；**只存登录态**（token → userId/role），所有键统一带 `app.redis.key-prefix` 前缀。已发布规则**不做缓存**，每次核验直查数据库，避免「发布/撤回后旧规则仍命中」的一致性风险；数据库是唯一事实来源 |
| 依赖 | 不得擅自升降级版本；新增依赖须说明理由；有 Hutool 现成方法就不要再引入 commons-lang3、Guava 做同样的事 |
| 容器 | 本项目不使用 Docker，禁止引入 Testcontainers 及任何容器依赖 |

## 3. 数据库规则

**3.1 脚本与变更**
- 建库脚本只有一个：`backend/sql/init.sql`，文件头维护变更记录。
- 首次部署前允许直接修改该文件，但每次修改必须同时同步 Entity / Mapper，并在文件头追加一行变更记录。
- 毕设阶段不维护增量脚本：以 `init.sql` 为唯一事实来源，改表即重建库——由**人类手动**清空 schema 后重跑 `init.sql`；Agent 与测试代码不得执行任何 DDL。只有进入「必须保留真实数据」的阶段，才启用 `backend/sql/patch/YYYYMMDD_说明.sql` 并同步 `init.sql`。

**3.2 禁用项**
- **禁止触发器、存储过程、自定义函数**；一切逻辑在业务代码里实现。允许 `DEFAULT` 表达式与 `CHECK` 约束。
- **禁止外键与级联删除**：关联列只建索引，完整性由 Service 层保证（见 3.4）。

**3.3 类型与命名**
- 表名/列名 `snake_case`；主键 `BIGINT IDENTITY`，实体用 `IdType.AUTO`。
- 金额：`NUMERIC` ↔ `BigDecimal`，禁止 `double/float`。
- 日期 `DATE` ↔ `LocalDate`；时间 `TIMESTAMP` ↔ `LocalDateTime`（东八区墙钟时间）；JVM 与数据库时区固定 `Asia/Shanghai`；禁止在业务实体中使用 `java.util.Date`、`java.sql.Timestamp`。
- 枚举用 `VARCHAR + CHECK`；Java enum 与 CHECK 取值逐字一致。新增枚举值 = 同时改 CHECK 与 enum。
  - **例外**：参与数值比较的有序等级（`authority_level`、`verdict_level`）用 `SMALLINT + CHECK`，不按枚举处理。
  - **跨表编码域**：`component_type` 由 Java 枚举 `ComponentType`（`WHOLE` / `MAINBOARD` / `PANEL` / `BATTERY` / `ADAPTER` / `CHARGING_CASE` / `EARBUD_UNIT`）定义，`asset_component`、`warranty_rule_component`、`brand_service_price`、`warranty_verify_record` 四处**同时**有 CHECK；改枚举必须四处一起改。
  - `category_code` **不加** CHECK：它是管理员可扩展的运营维度，且填错只表现为「查不到规则」（第 1 级，可观测），不像 `component_type` 那样静默错判。
- 乐观锁：`warranty_rule` 用 `row_version`（`@Version`），与业务版本号 `version_no` 是两件事，禁止混用或复用一个字段。
- `created_at/updated_at` 由 MyBatis-Plus `MetaObjectHandler` 填充；`updated_at` 必须在更新时由代码写入。
- JSONB 字段映射为 record/POJO，禁止用字符串手拼 JSON。
- 禁止 `SELECT *`；列表接口必须分页。

**3.4 无外键后的完整性规则**
- 所有按用户归属的查询必须带 `user_id` 条件，防止越权。
- 删除主表记录前，必须在**同一事务**内先处理子表。
- 写入前必须校验的关联（逐项，不得省略）：

| 写入对象 | 同一事务内必须先校验 |
|---|---|
| `consumer_asset` | `user_id` 对应用户存在且 `status = 'ACTIVE'` |
| `asset_component`、`asset_extended_warranty` | `asset_id` 存在、归属当前用户、`is_deleted = 0` |
| `warranty_verify_record` | `asset_id` 存在、归属当前用户、`is_deleted = 0`（已删商品不得发起新核验） |
| `warranty_rule_component`、`warranty_rule_exclusion` | `rule_id` 存在且 `published_at IS NULL`（只有草稿可改子表） |
| `brand_service_price` | `channel_id` 存在 |
| 删除 `brand_service_channel` | 同事务先删该渠道下全部 `brand_service_price` |
| 删除 `warranty_rule` 草稿 | 同事务先删两张子表 |
| 逻辑删除 `consumer_asset` | 子表与 `warranty_verify_record` 都不动，`is_deleted` 置 1 即可 |

- **逻辑删除与历史查询**：`consumer_asset` 有 `@TableLogic`，MyBatis-Plus 会给所有查询自动追加 `is_deleted = 0`。查历次核验记录**不得**依赖这个默认过滤：品牌/型号读记录内的快照列；确实需要联查档案详情时，必须手写 SQL 显式不过滤 `is_deleted`。

**3.5 删除策略**

| 表 | 策略 |
|---|---|
| `consumer_asset` | **逻辑删除**（`is_deleted`，`@TableLogic`，未删 0 / 已删 1）；手写 SQL 必须自己加 `is_deleted = 0` |
| `asset_component`、`asset_extended_warranty` | 物理删除；商品被逻辑删除时子表保留，只能经商品访问 |
| `sys_user` | 不删除，停用用 `status = 'DISABLED'`（仅测试代码可按 §8 的例外清理自己创建的行） |
| `warranty_verify_record` | **只增不改不删** |
| `warranty_rule` 及 `_component`、`_exclusion` | 已发布过（`published_at` 非空）的**永不物理删除、不原地改业务字段**：改政策 = 新增 `version_no + 1` 的新行，并把旧版 `effective_end_date` 收口；撤回发布置 `is_published = false`。仅 `published_at` 为空的草稿可物理删除 |
| `brand_service_channel`、`brand_service_price` | 物理删除；删渠道时同一事务先删其价目 |

**意图与快照分离**：`asset_component.warranty_months` / `custom_expiry_date` 是**用户意图**（两者互斥，由 `ck_asset_component_warranty` 保证）；`warranty_verify_record.applied_warranty_months` / `warranty_source` / `asset_*_snapshot` 是**本次生效快照**。修改或逻辑删除档案时，历史记录一律不回填。

## 4. Hutool 使用规则

原则：有现成的 Hutool 方法，就用 Hutool，不手写工具类。

- **推荐用**：`StrUtil`、`CollUtil`、`MapUtil`、`ObjectUtil`、`NumberUtil`、`IdUtil`、`BeanUtil`（Entity ↔ DTO/VO 拷贝）、`Assert`/`Validator`、`DesensitizedUtil`（手机号、序列号掩码）、`LocalDateTimeUtil`（日期格式化与解析）。
- **边界（以下不用 Hutool）**
  - 到期日与在保判断一律用 `java.time`：`LocalDate.plusMonths()` 与 `isAfter()`；禁止用 `DateUtil.offsetMonth` 等基于 `Date` 的方法。
  - 密码哈希用 Spring Security 的 `BCryptPasswordEncoder`，不用 Hutool 的 BCrypt。
  - JSON 统一 Jackson 3，不用 `JSONUtil` 做 JSONB 映射或接口序列化。
  - 红线的金额比较用 `BigDecimal.compareTo`，不经过 `NumberUtil` 的浮点包装。
- `engine` 包内只可用 Hutool 的纯内存工具（字符串、集合、数值）；禁止用 `HttpUtil`、`FileUtil`、`ThreadUtil` 等带 IO 的类。

## 5. 保修核验业务红线

**5.1 起算日**：按 `warranty_rule.start_date_priority` 的顺序取第一个非空值（`INVOICE→invoice_date`，`RECEIVE→receive_date`，`PURCHASE→purchase_date`）。

**5.2 到期日**：`expDate = startDate.plusMonths(months)`。禁止 `天数 ÷ 30`、`月数 × 30`。用户直接指定到期日时（`custom_expiry_date`）直接用该日期，不调用 `plusMonths`（见 §5.5）。

**5.3 在保口径**：`!reportDate.isAfter(expDate)` 为在保，**到期当天仍算在保**。

**5.4 六级判定顺序**（编号即评估顺序，**禁止调整**；第 2 级必须先于第 3、4 级——用户勾选了进水，即使发票丢了也直接判不符合）：

| 级 | 条件 | verdict_status |
|---|---|---|
| 1 | 未检索到适用规则 | MANUAL_VERIFY |
| 2 | 任一排除条件为 TRUE | PRELIM_INELIGIBLE |
| 3 | 起算日缺失 | INSUFFICIENT_INFO |
| 4 | `reportDate` 晚于 `expDate`（已过保），或该部件月数为 0（不在规则保障范围内） | PRELIM_INELIGIBLE |
| 5 | 存在 UNKNOWN 的排除条件，或同级规则冲突无法消解 | MANUAL_VERIFY |
| 6 | 以上均未命中（在保且无排除项） | PRELIM_ELIGIBLE |

级别与状态的对应关系同时由数据库 CHECK `ck_verify_record_level_status` 约束，代码与 SQL 必须一致。

**5.5 规则选取、期限来源与发布校验**

**规则选取**
- 候选：`is_published = true` 且品牌/品类匹配（品牌归一化在匹配阶段做），且适用日落在 `[effective_start_date, effective_end_date]`（`end` 为空表示长期有效）。
- 适用日固定取 `purchase_date`，缺失依次取 `receive_date`、`invoice_date`。**口径独立于 §5.1 的起算日**：政策版本回答"购买时点属于哪一版政策"，起算日回答"从哪天开始算保修"，两件事不许共用一套优先级。
- `applicable_models`、`applicable_channels` 为空数组表示不限；非空时必须包含档案值。档案 `purchase_channel` 为 `NULL` 时视为**不参与渠道过滤**（匹配所有渠道规则），不得因此把规则判掉。
- 冲突消解：`authority_level` 数值小者优先；同级仍有多条 → 第 5 级。

**期限来源（优先级从高到低，取第一个命中）**
1. `asset_component.custom_expiry_date` 非空 → 该日期直接作为到期日，`warranty_source = 'USER'`，`applied_warranty_months = NULL`。
2. `asset_component.warranty_months` 非空 → `startDate.plusMonths(n)`，`warranty_source = 'USER'`，`applied_warranty_months = n`。
3. `warranty_rule_component` 中故障部件行 → `plusMonths`，`warranty_source = 'RULE'`。
4. 无部件行则回退该规则的 `WHOLE` 行 → `plusMonths`，`warranty_source = 'RULE'`。
5. 部件行与 `WHOLE` 行都没有 → 按第 1 级处理。

（1、2 互斥由 `ck_asset_component_warranty` 保证。`warranty_months = 0` 表示该部件不在本规则保障范围内，**直接按第 4 级处理**，不进入 §5.2 推算——否则申报日恰好等于起算日会算出"在保 0 天"。）

**延保**：`asset_extended_warranty` 只写入 `evidence_package` 与 `next_action`，**不参与六级结论**，不修改 `calc_exp_date`（延保的履约主体是服务商，不是原厂）。

**排除条件**：只有 `warranty_rule_exclusion` 中定义过的编码才参与排除判断，`fact_answers` 里多余的键忽略。

**发布前置校验**（三项全过才允许 `is_published = true`，任一项不过抛业务异常）
1. `source_url` 非空（DB 侧 `ck_warranty_rule_published_source` 兜底）。
2. 同一 `rule_code`：新版本 `effective_start_date` 必须晚于上一版，且上一版 `effective_end_date` 已收口。
3. 同 `brand_name + category_code + authority_level` 的已发布规则，生效区间**不得重叠**。等价于"任意购买日最多命中一条同级规则"；区间重叠无 DB 约束，必须由 Service 保证。

**5.6 经济性红线**（仅第 4 级过保时计算）：用户选定一个 `brand_service_price` 维修项，`repairPrice = reference_price`，`newPrice = consumer_asset.current_ref_price`。当 `repairPrice > newPrice × 0.65`（严格大于，恰好 65% 不触发）时建议换新；`newPrice` 为空则不计算并返回「缺少新品参考价」。阈值 0.65 放 `application.yml`（非敏感业务配置），通过 `@ConfigurationProperties` 读取，禁止散落魔法数字，也不要放进 `application-local.yml`。结果写入 `warranty_verify_record.next_action.redline`。

**5.7 引擎纯净**：`engine` 包不得依赖 Spring Web、MyBatis、任何 IO、LLM 或外部 HTTP；输入输出为不可变 `record`；同输入必得同输出；引擎内禁止调用 `LocalDate.now()`，申报日由调用方传入。

**5.8 政策数据真实性**：没有 `source_url` 的规则禁止发布。未经核实的条款必须在 `policy_snapshot_text` 标注【待验证】。**Agent 禁止凭记忆编造品牌保修期或政策条款。**

## 6. 安全

- 密码只存 BCrypt 哈希；日志中不得出现密码、token。
- 密码规则：8–64 位，且同时包含字母与数字。后端由 `RegisterRequest.password` 的 `@Pattern` 强制，前端注册表单用同一口径做实时提示，两处文案必须一致。
- 注册接口强制 `role = CONSUMER`，忽略请求体里的 role；`/admin/**` 仅 `ADMIN` 可访问。
- 登录账号（`sys_user.user_account`）统一转小写后再入库与查询（DB 侧 `ck_sys_user_account_lower` 强制），避免 `Admin@x.com` / `admin@x.com` 并存造成仿冒。MVP 仅支持邮箱注册，`ck_sys_user_account_email` 兜底邮箱格式。
- 序列号只存掩码（`consumer_asset.serial_no_mask`）；MVP 不存序列号明文。
- 手机号存**真实值**（`sys_user.phone`，可空、不唯一）。脱敏只发生在出参层：VO 转换时调用 Hutool `DesensitizedUtil.mobilePhone()`，前端拿到的永远是 `138****8000`。**禁止**把完整手机号写进响应体、日志或异常信息；**禁止**把脱敏交给前端做——接口里仍是明文，F12 一看就是完整号码，等于没脱敏。
- 配置文件**只有两份**，职责严格分开，禁止新增 `application-test.yml` 等其他 profile 文件：
  - `application.yml`：只放非敏感配置（应用名、端口、MyBatis-Plus 行为、Jackson、日志级别、CORS、JWT 过期时间、Redis 键前缀 `app.redis.key-prefix`、业务阈值等），可提交 Git。
  - `application-local.yml`：只放敏感与环境相关配置（PostgreSQL / Redis 的地址与账号口令、JWT 密钥、测试防护用的 `app.safety.expected-database` 等），**不入 git**，必须列入 `.gitignore`。
  - `application.yml` 中不得出现任何数据源地址、账号、密码、密钥，也不得硬编码 `spring.profiles.active=local`；本地通过 `local` profile 启动加载后者。
  - 集成测试的数据源与防护要求见 §8。
- 错误响应不得泄露堆栈与 SQL。

## 7. 代码规范（阿里三层）

- 依赖方向只能是 `controller → service → mapper`，禁止反向与跨层：controller 不写业务、不直接调 mapper；不设 Manager 层。
- Entity 对应表结构；请求用 `dto`，响应用 `vo`，Entity 不直接返回前端。
- 统一返回体 `BaseResponse<T>`（`common` 包已有该 record，禁止再建 `Result`）；全局异常处理；参数校验用 `jakarta.validation`。
- 事务注解放 service 实现类；接口前缀 `/api/v1`；日志用 slf4j，禁止 `System.out`。

## 8. 测试

**单元测试**：引擎单元测试**必须**覆盖：到期当天在保、过保 1 天、整机过保但部件在保、进水且无发票（应为第 2 级）、起算日缺失（第 3 级）、部件月数为 0（应为第 4 级）、用户手填到期日与手填月数各一例（`warranty_source = USER`）、UNKNOWN 排除项（第 5 级）、无适用规则（第 1 级）、月末 `plusMonths`（如 2024-01-31 加 1 个月）、红线恰好 65% 不触发与略高于 65% 触发。单元测试不连任何外部服务，默认运行。

**集成测试**：连接云服务器上**本项目专用**的 PostgreSQL 与 Redis，以 `local` profile 运行，口令与「允许操作的库名」（`app.safety.expected-database`）来自 `application-local.yml`，Redis 键前缀（`app.redis.key-prefix`）来自 `application.yml`。项目只有 `application.yml` 与 `application-local.yml` 两份配置。约束如下：
- 集成测试打 `integration` 标签，**默认不随 `mvn clean verify` 运行**；仅在人类明确通知后，用 `mvn verify -Pintegration` 执行。
- **禁止对数据库执行任何 DDL**，禁止清库、禁止 `TRUNCATE`、禁止无 `WHERE` 的 `DELETE`；表结构由人类手动执行 `init.sql`，测试只检查表存在，不存在即中止并提示。
- 测试基类启动前必须校验：`current_database()` 等于 `app.safety.expected-database`，且测试使用的 Redis 键前缀等于业务配置的前缀；任一为空或不匹配即中止。
- 测试数据带 `it_` 前缀；**例外**：仅测试代码可用 JDBC 物理删除自己创建并记录了 id 的行，业务代码仍遵守 §3.5。
- Redis 键必须使用配置的前缀，禁止 `FLUSHALL`、`FLUSHDB`、`KEYS`；需要遍历时只用带前缀的 `SCAN`。
- 绝不连接除本项目库与本项目 Redis 键空间以外的任何数据库。

提交前 `mvn clean verify`（默认只含不连外部服务的测试）必须全绿；涉及集成测试的改动，待人类确认配置就绪并通知后，再运行 `mvn verify -Pintegration`。

## 9. Agent 行为约束

- 不确定就问，不要猜；不擅自扩大范围；不修改本文件。
- 每个任务先复述理解并列出将改动的文件，再动手。
- 完成后运行测试并如实汇报命令与结果；失败就说失败，不得报告成功。
- 未经人类明确通知，不得连接云服务器上的任何数据库或 Redis（包括 psql、redis-cli 以及任何会触发连接的命令）；绝不连接本项目库以外的任何数据库。
- 不得安装或配置 Docker、WSL；不得自行填写、猜测 `application-local.yml` 中的任何值。

## 10. 决策记录

> 按时间倒序追加。与正文冲突时，以本表较新的条目为准，并回来修正文。
> 每条都必须回答「选了什么、放弃了什么、为什么」。

**2026-10-28 · 用户表字段 R1**

| # | 决策 | 取舍与理由 |
|---|---|---|
| D14 | 登录账号列由 `username` 改名为 `user_account`（`VARCHAR(254)`，只存邮箱），`display_name` 保留承担"昵称/显示名"语义；新增 `ck_sys_user_account_email` 兜底邮箱格式 | 选 `user_account` 而非更直白的 `email`：保留"账号"这层抽象，将来换登录方式不必改列名；代价是列名本身不体现"邮箱"，改由 CHECK 正则兜底。放弃「新增 `userAccount` 列、让 `username` 去存昵称」：`username` 在通用技术语境里就是登录标识（Spring Security `getUsername()`），拿去存昵称会误导所有后续读者 |
| D15 | 手机号存**真实值** `sys_user.phone`（可空、不唯一、CHECK 限大陆 11 位），脱敏改在 VO 出参层用 `DesensitizedUtil.mobilePhone()` | 放弃「只存 `phone_mask`」：掩码是派生视图且不可逆，既不能联系用户、不能做验证码/改绑，也无法判重与格式校验；合规上照样"收集了"，却换不到任何功能。改存真实值后，"给不给用户看全号"退化为展示层问题，可随时调整。放弃「AES 加密列 + HMAC 检索列」：需密钥管理与自定义 TypeHandler，MVP 成本不抵收益，留作后续工作 |

**2026-10-28 · 测试环境 R1**

| # | 决策 | 取舍与理由 |
|---|---|---|
| D13 | 中间件全部在云服务器；集成测试默认不运行，由人类通知后用 `-Pintegration` 执行；测试不做 DDL、不清库，只操作带前缀的自有数据，并以库名与键前缀校验兜底；配置仍只有两份，防护参数并入既有文件，不新增 `application-test.yml` | 放弃「测试自带建库/清库」和「容器隔离」：云库不能被清空，且项目不使用 Docker；代价是需人工执行 `init.sql`，换来绝不波及其他数据库 |

**2026-10-28 · 配置文件拆分 R1**

| # | 决策 | 取舍与理由 |
|---|---|---|
| D12 | 配置拆为 `application.yml`（非敏感，入 git）与 `application-local.yml`（敏感，不入 git），本地以 `local` profile 加载 | 放弃「单文件 + 环境变量占位」：毕设阶段单人开发，两份文件最直观，也方便把 `application.yml` 完整提交供答辩展示；敏感信息靠 `.gitignore` 隔离 |

**2026-10-28 · 数据库设计定稿 R1**

| # | 决策 | 取舍与理由 |
|---|---|---|
| D1 | 用户手填保修期有**两种形式**：`warranty_months`（月数）与 `custom_expiry_date`（到期日），CHECK 保证互斥 | 保修卡常直接印到期日，强逼用户换算月数会引入误差；两者都留但互斥，避免"既填月数又填日期"的优先级歧义 |
| D2 | 生效月数与来源只存**核验记录**（`applied_warranty_months` / `warranty_source ∈ {RULE, USER}`），`asset_component` 不存来源列 | 档案存"用户意图"，记录存"本次生效快照"。档案侧来源恒为 USER，是死列 |
| D3 | `component_type` 加 CHECK 固定枚举（`ComponentType`），四处同步；`category_code` 不加 | 前者是判定连接键，拼错会静默回退 `WHOLE` 导致错判；后者填错只表现为查不到规则（第 1 级，可观测），保留运营扩展性 |
| D4 | 核验记录加 `asset_brand_snapshot` / `asset_model_snapshot` | 档案逻辑删除或改名后历史记录必须自包含，否则 `@TableLogic` 会把历史页打成空白 |
| D5 | 延保**不参与**六级结论，只进 `evidence_package` 与 `next_action` | 延保是第三方合同，履约主体是服务商；原厂保修结论不应被它翻转 |
| D6 | 规则区间不重叠由 **Service** 校验，不加 DB 排他约束 | 排他约束需 `btree_gist` 扩展，且会把"允许多版草稿并存"一起拦住，与发布工作流冲突 |
| D7 | `warranty_rule` 加 `row_version` 乐观锁；业务版本号继续用 `version_no` | 并发编辑保护 ≠ 政策版本，混用会让历史回溯失真 |
| D8 | `verdict_status` 保留冗余，由 `ck_verify_record_level_status` 绑定 `verdict_level` | 查询与展示不必回推映射；DB 层保证两者永不脱节 |
| D9 | 不用 `DATERANGE` + `EXCLUDE USING gist`（规划书原方案），改起止 `DATE` 两列 + 应用层判断 | 需装扩展 + 写类型转换器；且"草稿不参与匹配"用排他约束表达不了。收益不抵成本，答辩时按此口径解释 |
| D10 | Redis 只存登录态，已发布规则不缓存 | 规则变更频率低，缓存收益小；发布/撤回的缓存失效是额外故障源 |
| D11 | 毕设阶段不做增量脚本，以 `init.sql` 重建库（由人类手动执行） | 单人开发、无真实数据，维护两套脚本只会互相不一致 |