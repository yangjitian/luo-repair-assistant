# P6-01 · 集成测试基础设施与关键链路用例

你是本项目的 Coding Agent。MVP 的五个功能阶段（P1–P5）已全部交付，`mvn test` 81 个单元测试全绿。本单补的是**唯一一个从项目第一天就被要求、但从未落地的缺口**：集成测试。

---

## 零、为什么现在必须补这块

三份文件里都写了它，但没有一份代码实现过：

1. `RULES.md` §8 用整整一段规定了集成测试怎么打标签、怎么跑、跑之前要校验什么：
   > 集成测试打 `integration` 标签，**默认不随 `mvn clean verify` 运行**；仅在人类明确通知后，用 `mvn verify -Pintegration` 执行。
   > 测试基类启动前必须校验：`current_database()` 等于 `app.safety.expected-database`，且测试使用的 Redis 键前缀等于业务配置的前缀；任一为空或不匹配即中止。
2. `AGENTS.md` §7 的 **P1 验收标准**第一句就是「集成测试检查表存在并通过」—— 这条从第一天起就没满足过。
3. `AGENTS.md` §8 的完成定义要求「已写好但未运行的集成测试要在汇报中明确说明」—— 五个阶段的汇报里都没有这一项，因为根本没有。

现状核实：

- `backend/pom.xml` 里**没有** surefire / failsafe 的 group 配置，也没有 `integration` profile
- `backend/src/test/` 下**没有**任何 `*IT.java`，没有 `@Tag("integration")`
- 但 `application-local.yml` 里 `app.safety.expected-database: luo_repair_db` **已经配好了**，`application-local.example.yml` 也有对应占位

所以本单不需要人类补任何配置，可以直接开工。

**为什么这比再写两个功能重要**：现在 81 个测试全是 mock 出来的单元测试。`JsonbMapTypeHandler` 到底能不能把 `Map<String,String>` 写进 `jsonb` 再读回来、`ck_verify_record_level_status` 会不会真的拒绝非法配对、`@TableLogic` 在真实 SQL 下的行为是否符合预期——这三类问题单元测试一个都覆盖不到，而它们恰恰是最容易在演示现场翻车的地方。

---

## 一、范围

### 做

- `pom.xml` 增加 surefire 的 group 排除配置 + `integration` profile（**不新增任何插件或依赖**，见 §二）
- `AbstractIntegrationTest` 测试基类：环境安全校验 + 公共工具
- 8 条关键链路集成用例（§四）
- 测试数据的 `it_` 前缀约定与显式清理
- 一份 README 说明怎么跑

### 不做

- 改动任何业务代码（如果集成测试暴露了业务 bug，**停下来汇报**，不要在本单里顺手改）
- 执行 DDL、改 `init.sql`
- 新增依赖、新增 profile 配置文件
- 前端测试
- 性能测试 / 压力测试

---

## 二、构建配置（关键：零新增插件）

不要引入 `maven-failsafe-plugin`。用 surefire 已有的 group 能力就够了，靠属性占位符切换：

```xml
<properties>
    <!-- 默认排除 integration 组；-Pintegration 时置空 -->
    <test.excluded.groups>integration</test.excluded.groups>
</properties>

<build>
    <plugins>
        <plugin>
            <groupId>org.apache.maven.plugins</groupId>
            <artifactId>maven-surefire-plugin</artifactId>
            <configuration>
                <excludedGroups>${test.excluded.groups}</excludedGroups>
            </configuration>
        </plugin>
    </plugins>
</build>

<profiles>
    <profile>
        <id>integration</id>
        <properties>
            <test.excluded.groups></test.excluded.groups>
        </properties>
    </profile>
</profiles>
```

验证方式（**不需要连数据库就能验**）：

- `mvn test` → 81 个单元测试照旧跑，集成测试被跳过（`Tests run` 里不含 IT）
- `mvn test -Dtest=AbstractIntegrationTest` → 能看到 integration 用例被选中（但因为没连库会失败，这一步不要求成功，只要证明"选中了"）

`surefire` 版本由 `spring-boot-starter-parent` 管理，**不要指定版本号**。

---

## 三、测试基类

`backend/src/test/java/com/yudi/backend/integration/AbstractIntegrationTest.java`：

```java
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
@Tag("integration")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public abstract class AbstractIntegrationTest { ... }
```

### 3.1 启动前安全校验（RULES §8 硬要求）

在 `@BeforeAll`（配合 `PER_CLASS` 可以注入非静态字段）里做三项检查，**任一不过就 `fail()` 并给出中文提示，不要 `assumeTrue` 静默跳过**：

| 检查 | 不通过时的提示 |
|---|---|
| `SELECT current_database()` 等于 `app.safety.expected-database` | 「当前连接的库是 X，与 app.safety.expected-database 声明的 Y 不一致，已中止」 |
| `app.safety.expected-database` 非空 | 「未配置 app.safety.expected-database，拒绝执行集成测试」 |
| `app.redis.key-prefix` 非空，且所有测试键都以它为前缀 | 「Redis 键前缀为空或与业务配置不一致，已中止」 |

静默 `skip` 是错的：`mvn verify -Pintegration` 的语义是"我要真的跑"，跳过会让人以为跑过了。

### 3.2 表存在性检查

单独一条用例（§四 IT-1），不要塞进基类。查询 `information_schema.tables` 断言 10 张表都在；缺表时提示「请先在目标库执行 backend/sql/init.sql」。

### 3.3 公共工具

- `protected String loginAndGetToken(String account)`：走真实 `/api/v1/auth/login`，返回 `Bearer` 令牌（不要自己签 JWT，那样测不到拦截器的三层校验）
- `protected Long insertTestUser(String account)`：直接用 `SysUserMapper` 插入一条 `it_` 用户，密码用注入的 `PasswordEncoder` 编码（**不要写死 BCrypt 哈希**，不同次运行 salt 不同无所谓）
- `protected void deleteRows(String table, List<Long> ids)`：JDBC 按 id 删除，`WHERE id IN (...)`，**表名从白名单常量取，不要拼接外部输入**
- `protected void cleanRedisKeys(String suffixKeyword)`：只删带 `{keyPrefix}:` 前缀且含指定关键字的键

---

## 四、用例清单（8 条，逐条记录）

| # | 用例 | 断言要点 |
|---|---|---|
| IT-1 | 表存在性 | `information_schema.tables` 中 `public` 下 10 张表齐全；缺表 fail 并提示执行 `init.sql` |
| IT-2 | 注册之外的认证链路：插入 `it_` 用户 → 登录 → `GET /api/v1/auth/me` | 登录返回 token 与 `expiresIn`；`/me` 返回的 `userAccount` 与插入一致；Redis 中存在 `{prefix}:login:token:{userId}` |
| IT-3 | 档案 CRUD + 归属隔离 | A 建档案 → A 查得到 → B 查 404 `ASSET_NOT_FOUND`（**不是 403**）→ A 逻辑删除 → A 查 404，DB 中 `is_deleted = 1` |
| IT-4 | 核验主链路 | 插入 `it_` 规则（含部件月数与排除条件）→ `POST /evaluate` → 断言 `verdictLevel` 与 `verdictStatus` 配对正确、`assetBrandSnapshot` 有值、DB 里 `warranty_verify_record` 新增一行且 `fact_answers` / `evidence_package` 是 **合法的 `jsonb` object**（用 `jsonb_typeof(...) = 'object'` 查，不要只靠 Java 反序列化判断） |
| IT-5 | 档案删了记录还在 | 逻辑删除档案 → `GET /records?assetId=` **仍能查到历史**，`assetBrandSnapshot` 不为空；`GET /records/{id}` 详情正常 |
| IT-6 | 排除条件 → 第 2 级 | 规则定义 `LIQUID_DAMAGE` → 提交 `{"LIQUID_DAMAGE":"TRUE"}` → 第 2 级 `PRELIM_INELIGIBLE`。**这是 P3 字段名 bug 的回归用例**，当年那个 bug 让排除条件根本存不进去，这条用例能在真实链路上把它钉死 |
| IT-7 | 红线落库 | 档案 `current_ref_price = 1000.00`，价目 `650.00` → `evaluate` 带 `servicePriceId` → `next_action.redline.suggestReplace = false`（恰好 65%）；改成 `650.01` → `true`。断言读回来的是 **DB 里的 `next_action`**，不是 service 返回值 |
| IT-8 | 越权 | B 用 A 的 `recordId` 查详情 → 404 `VERIFY_SNAPSHOT_NOT_FOUND`；B 用 A 的 `assetId` 发起核验 → 404 `ASSET_NOT_FOUND` |

IT-7 的 650.00 / 650.01 是 `AGENTS.md` §7 的 P5 验收项，在真实数据上再验一遍比只有单测更有说服力。

---

## 五、事务与数据清理

**不要用 `@Transactional` 让测试回滚。** 理由：

- 要验证的正是真实提交路径下的 DB CHECK 约束、`jsonb` 类型、`@TableLogic` 的实际 SQL 行为；回滚会让人怀疑"约束到底有没有生效"
- RULES §8 明确允许「仅测试代码可用 JDBC 物理删除自己创建并记录了 id 的行」，说明预期就是真提交、显式清理

清理规则：

- `@AfterEach` 里按**记录的 id** 删除，顺序必须是从子到父（`warranty_verify_record` → `asset_component` / `asset_extended_warranty` → `consumer_asset` → `warranty_rule_component` / `warranty_rule_exclusion` → `warranty_rule` → `brand_service_price` → `brand_service_channel` → `sys_user`）
- 所有 `DELETE` 必须带 `WHERE`，禁止无条件删除
- Redis 只删自己创建的键

---

## 六、绝对禁止

- 执行 DDL、`TRUNCATE`、无 `WHERE` 的 `DELETE`
- Redis `FLUSHALL` / `FLUSHDB` / `KEYS`（需要遍历用 `SCAN` + 前缀）
- 连接 `app.safety.expected-database` 以外的任何库
- **未经人类通知就真的跑 `mvn verify -Pintegration`**（本单可以写、可以编译，但跑之前必须问）
- 用 `assumeTrue` 把环境校验不通过变成"跳过"
- 测试数据不带 `it_` 前缀
- 在测试里改业务代码来"让测试通过"
- 新增 Maven 插件或依赖
- 把单元测试也打上 `integration` 标签（会拖慢默认构建）

---

## 七、验收标准

1. `mvn test` **仍然只跑单元测试**，81 个全绿，且输出里看不到 integration 用例
2. `mvn test -Dtest=AbstractIntegrationTest` 能证明 integration 组被正确选中
3. 8 条用例全部写出来，每条都有明确的断言
4. 基类三项安全校验齐全，且是 `fail` 而不是 `skip`
5. 所有测试数据 `it_` 前缀，所有清理带 `WHERE`
6. **交付时明确写「集成测试已写但未运行」**，并给出人类执行时该跑的命令
7. 不改任何业务代码；如果集成测试暴露了业务缺陷，列出来、附上复现步骤，等人类决定

---

## 八、交付汇报格式

1. 改动文件清单（`pom.xml` / 基类 / 8 个测试类）
2. `pom.xml` 的 diff 摘要，说明为什么不需要 failsafe 插件
3. 8 条用例清单（用例名 + 断言要点 + 状态：已写未运行）
4. 基类安全校验的实现（贴关键几行）
5. `mvn test` 输出摘要（证明单元测试未受影响、集成测试未被执行）
6. 人类执行集成测试时的命令与前置条件
7. 集成测试过程中发现的业务疑点（如果有）
8. 与本单的偏差及原因

---

## 九、跑完之后

人类批准后执行 `mvn verify -Pintegration`，把实际结果贴回来。如果 8 条全绿，P1 的验收标准「集成测试检查表存在并通过」才算真正满足——这是整个项目唯一一条悬了五个阶段没兑现的验收项。
