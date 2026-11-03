# AGENTS.md — 给编码 Agent 的工作说明

## 0. 开工前必读（按顺序）
1. `RULES.md` —— 硬约束，优先级最高
2. 本文件
3. `backend/sql/init.sql` —— 数据模型的唯一事实来源，列注释里写了业务含义

## 1. 项目一句话
个人消费品保修识别与维修决策系统（MVP）：用户手动录入商品与购买信息 → 选择故障部件并回答事实确认单 → 系统用**确定性规则引擎**按六级优先级判定保修状态 → 过保时给出「维修还是换新」的经济性红线提示。

## 2. 技术栈
Java 21 · Spring Boot 4.1.x · Spring Security 7 · MyBatis-Plus（boot4 starter）· PostgreSQL 16 · Redis 7.2 · Hutool 5.8.47 · Maven 3.9.6。PostgreSQL 与 Redis 部署在云服务器；本项目不使用 Docker。前端在范围内：`frontend/` 为 Vue 3 + Vite + TS + Pinia + Vue Router，与后端独立运行、直连 `http://localhost:8081`；接口契约以 `AuthController` 等现有实现与仓库根 `docs/task/` 下的任务单为准。版本细节见 RULES.md §2。

## 3. 目录与包结构（阿里三层）
```
backend/
├── pom.xml
├── sql/init.sql                       # 唯一建库脚本
└── src/main/
    ├── java/{basePackage}/            # basePackage 以 pom.xml 的 groupId 为准
    │   ├── controller/                # Web 层：入参校验、调用 service、返回 BaseResponse<T>
    │   │   └── admin/                 # /api/v1/admin/** 管理端接口
    │   ├── service/                   # Service 层接口
    │   │   └── impl/                  # 实现类，事务与业务编排在此
    │   ├── mapper/                    # DAO 层：MyBatis-Plus Mapper 接口
    │   ├── entity/                    # 与表一一对应
    │   ├── dto/                       # 请求对象
    │   ├── vo/                        # 响应对象
    │   ├── enums/                     # 业务枚举，取值与 SQL CHECK 一致
    │   ├── config/                    # Security、Jackson、MyBatis-Plus（含自动填充）、Redis
    │   ├── common/                    # BaseResponse<T>、全局异常、常量
    │   ├── util/                      # 仅放 Hutool 没有的项目专用工具
    │   └── engine/                    # 纯算法层，被 service 调用，无 Spring Web / DB / IO 依赖（RULES.md §5.7）
    │       ├── ruletree/              # 六级判定、规则冲突消解、起算日与到期日计算
    │       └── redline/               # 经济性红线
    └── resources/
        ├── application.yml            # 非敏感配置，可提交 Git
        ├── application-local.yml      # 敏感配置（数据源等），不提交 Git
        ├── application-local.yml.example  # 仅含占位值的示例，可提交 Git
        └── mapper/                    # MyBatis XML（仅复杂查询用）
```

## 3.1 配置文件（只有两份，职责严格分开）
| 文件 | 放什么 | 是否提交 Git |
|---|---|---|
| `application.yml` | 非敏感配置：应用名、端口（8081）、MyBatis-Plus 行为（逻辑删除字段、驼峰映射）、Jackson、日志级别、CORS、JWT 过期时间、Redis 键前缀 `app.redis.key-prefix`、业务常量（如经济性红线阈值）等 | 提交 |
| `application-local.yml` | 敏感与环境相关配置：PostgreSQL 的 url / username / password、Redis 的 host / port / username（可选）/ password / database、JWT 密钥、测试防护用的 `app.safety.expected-database`（允许操作的库名）等 | **不提交**，已列入 `.gitignore` |

- 本地以 `local` profile 启动（见 §8 命令），`application-local.yml` 会覆盖/补充 `application.yml`。
- `application.yml` 里不得出现任何数据源地址、账号、密码、密钥，也不得写 `spring.profiles.active=local` 硬编码激活。
- 项目只有这两份配置文件，**不得新增** `application-test.yml` 等其他 profile 文件。
- 集成测试见 RULES.md §8：连接云服务器上本项目专用的库，默认不执行，需人类通知后才用 `mvn verify -Pintegration` 运行。
- 需要新增敏感配置项时，只改 `application-local.yml` 并告知人类；不要把示例值写进 `application.yml`，也不要自行填写、猜测其中的任何值。

## 4. 数据模型速览（10 张表，无外键，关联为逻辑关联）
```
sys_user ──< consumer_asset ──< asset_component
                   │      └───< asset_extended_warranty
                   └──────────< warranty_verify_record >── warranty_rule ──< warranty_rule_component
                                                                       └──< warranty_rule_exclusion
brand_service_channel ──< brand_service_price     （按 品牌+品类 与商品对应，无直接关联列）
```
删除策略：商品逻辑删除；核验记录只增不删；已发布规则永不物理删除。详见 RULES.md §3.5。
期限来源：`asset_component` 存用户意图（`warranty_months` 与 `custom_expiry_date` 二选一，CHECK 互斥），`warranty_verify_record` 存本次生效的月数、来源（RULE/USER）与品牌型号快照。详见 RULES.md §5.5。

## 5. 核心流程
1. 消费者建档（品牌、型号、购买渠道、购买/签收/开票日期、实付金额、新品参考价）并挂载部件；部件上可手填保修月数或到期日，优先于规则默认值。
2. 消费者提交核验：故障部件 + 申报日 + 事实确认单（每项 TRUE / FALSE / UNKNOWN）。
3. service 取候选规则 → 交给 `engine.ruletree` → 得到级别、结论、证据包、下一步引导。
4. 落库 `warranty_verify_record`（只增不改）。
5. 若第 4 级过保，且用户选了官方保外维修项，调用 `engine.redline`，结果写入 `next_action.redline`。

## 6. 接口草案（路径可调整，权限不可放宽）
| 方法与路径 | 说明 | 权限 |
|---|---|---|
| POST `/api/v1/auth/register` · `/auth/login` | 注册（强制 CONSUMER）· 登录 | 公开 |
| GET `/api/v1/auth/me` | 当前登录用户信息（用于验证令牌链路） | 登录用户 |
| `/api/v1/assets` 及 `/{id}/components`、`/{id}/extended-warranties` | 档案、部件、延保的增删改查 | CONSUMER，仅本人数据 |
| GET `/api/v1/official-channels/lookup` | 按品牌+品类查官方渠道与保外价 | 登录用户 |
| POST `/api/v1/verify/evaluate` | 执行六级核验 | CONSUMER |
| GET `/api/v1/verify/records?assetId=` | 查看核验记录 | CONSUMER，仅本人 |
| `/api/v1/admin/rules`（含发布、撤回） | 规则、部件月数、排除条件 | ADMIN |
| `/api/v1/admin/official-channels` | 官方渠道与保外价目 | ADMIN |

## 7. 开发阶段与验收
| 阶段 | 内容 | 验收 |
|---|---|---|
| P1 | 工程骨架、注册/登录（JWT）、`/admin/**` 鉴权 | 人类在云库手动执行 `init.sql` 后，集成测试检查表存在并通过；普通用户访问 admin 接口返回 403 |
| P2 | 商品档案（逻辑删除）、部件、延保 | 越权访问他人档案被拒绝；删除商品后核验记录仍可查 |
| P3 | 管理员规则库与官方渠道后台 | 已发布规则不可原地改，只能新增版本 |
| P4 | `engine.ruletree` + 核验接口 + 记录 | RULES.md §8 所列边界用例全部通过 |
| P5 | 经济性红线、联调 | 恰好 65% 不触发，略高于 65% 触发 |

按阶段顺序做，**一次只做一个阶段**，做完等人类确认再进入下一阶段。

## 8. 工作方式
- 每个任务先复述理解，列出要改的文件，再动手；小步修改，每步结束运行相关测试。
- 常用命令：
    - `mvn clean verify`：构建与不连外部服务的测试（默认不含集成测试）
    - `mvn verify -Pintegration`：集成测试，**仅在人类明确通知后**执行
    - `mvn spring-boot:run -Dspring-boot.run.profiles=local`：本地启动
- 完成定义：代码 + 测试 + `mvn clean verify` 全绿 + 汇报改动文件清单与测试输出；已写好但未运行的集成测试要在汇报中明确说明。

## 9. 禁止事项速查
- 改 `RULES.md`、`AGENTS.md`、`backend/sql/init.sql`；改 `warranty_verify_record` 的只增语义
- 在 SQL 里加外键、触发器、存储过程、自定义函数
- 引入 OCR / LLM / 商家 / TOPSIS / 定时提醒相关的任何代码或表
- 在 `engine` 包里使用 Spring Web、数据库访问、网络调用、`LocalDate.now()`
- 凭记忆编造品牌保修政策数据
- 在 controller 里写业务逻辑；把 Entity 直接返回前端；反向或跨层调用
- 把数据源密码、Redis 密码、JWT 密钥等敏感信息写进 `application.yml` 或任何会提交的文件；提交 `application-local.yml`；新增 `application-test.yml` 等其他 profile 文件
- 安装或配置 Docker、WSL；引入 Testcontainers 及任何容器依赖
- 未经人类通知，连接云服务器上的任何数据库或 Redis、运行集成测试；连接本项目库以外的任何数据库
- 对数据库执行 DDL、清库、`TRUNCATE`、无 `WHERE` 的 `DELETE`；对 Redis 执行 `FLUSHALL`、`FLUSHDB`、`KEYS`