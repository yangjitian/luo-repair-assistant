# 集成测试执行指南

本目录包含系统的集成测试套件（IT-1 ~ IT-8），继承自 `AbstractIntegrationTest`，打上了 `@Tag("integration")` 标签。

---

## 一、运行约束与安全防护（RULES.md §8）

1. **默认构建隔离**：默认执行 `mvn test` 或 `mvn clean verify` 时，Maven Surefire 自动排除 `integration` 标签组，**仅运行纯内存单元测试（81/81）**，不触发任何外部中间件连接。
2. **三项启动安全校验**：测试基类在 `@BeforeAll` 强制校验以下三项，任一不符立即 `fail` 中止：
   - 目标库名：`SELECT current_database()` 必须完全等于 `app.safety.expected-database`（`luo_repair_db`）。
   - 配置非空：`app.safety.expected-database` 必须非空配置。
   - Redis 键前缀：`app.redis.key-prefix` 必须非空且一致（`luo-repair`）。
3. **真实事务与显式清理**：不使用 `@Transactional` 回滚，以真实验证 PostgreSQL `jsonb` 函数、CHECK 约束与 MyBatis-Plus `@TableLogic` 物理行为。所有测试数据均带 `it_` 前缀，并在 `@AfterEach` 中按子到父顺序显式物理删除。

---

## 二、测试用例清单

| 用例类 | 说明 | 断言要点 |
|---|---|---|
| `TableExistenceIT` | IT-1 表存在性 | `public` schema 下 10 张核心业务表完整存在 |
| `AuthPipelineIT` | IT-2 认证链路 | 插入用户 -> 登录获取 Token -> GET /me 校验账号 -> Redis 登录态落库 |
| `AssetCrudAndIsolationIT` | IT-3 档案 CRUD 与归属隔离 | 用户 A 创建 -> 用户 B 查返回 404 -> 逻辑删除 -> A 查 404 且 DB `is_deleted = 1` |
| `VerifyMainPipelineIT` | IT-4 保修核验主链路 | 规则发布 -> 档案挂载部件 -> 提交核验 -> L6 状态与 DB `jsonb_typeof = 'object'` |
| `VerifyRecordRetentionIT` | IT-5 档案删除后记录留存 | 逻辑删除档案 -> 历史记录仍可查且品牌型号快照完整 -> 详情接口正常 |
| `ExclusionLevelTwoIT` | IT-6 排除条件回归防护 | 排除条件 `LIQUID_DAMAGE` -> 提交 `TRUE` -> 命中第 2 级 `PRELIM_INELIGIBLE` 且落库 |
| `RedlinePersistenceIT` | IT-7 经济性红线落库 | 650.00 恰好 65% 不建议换新，650.01 略高 65% 触发换新（直接读取 DB `next_action`） |
| `VerifyPermissionIsolationIT` | IT-8 越权隔离 | 用户 B 查用户 A 记录详情返回 404，用户 B 用用户 A 档案发起核验返回 404 |

---

## 三、前置条件

1. 云服务器 PostgreSQL 16 数据库与 Redis 7.2 实例正常运行。
2. 数据库已执行过 `backend/sql/init.sql`（包含 10 张基础表结构）。
3. `application-local.yml` 中已配置 `app.safety.expected-database: luo_repair_db` 与正确的中间件连接凭据。

---

## 四、执行命令

### 1. 默认构建（只跑单元测试，不跑集成测试）
```bash
mvn test
# 或
mvn clean verify
```

### 2. 跑全部集成测试（人类确认并通知后执行）
```bash
mvn verify -Pintegration
# 或
mvn test -Pintegration
```

### 3. 跑单个集成测试类（人类确认并通知后执行）
```bash
# 例如单独验证表存在性：
mvn test -Pintegration -Dtest=TableExistenceIT

# 例如单独验证红线真实落库：
mvn test -Pintegration -Dtest=RedlinePersistenceIT
```
