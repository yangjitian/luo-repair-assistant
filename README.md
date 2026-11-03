# 罗小修 · 个人消费品保修识别与维修决策系统

## 1. 系统简介
个人消费品保修识别与维修决策系统。

## 2. 边界声明
本项目为纯确定性规则引擎系统，不接入大型语言模型（LLM）、不做发票/凭证 OCR 识别、不包含第三方维修商家入驻与比价交易撮合；业务范围外功能说明参见 `backend/RULES.md` §1。

## 3. 技术栈与版本
- **后端平台**：Java 21 / Spring Boot 3.4.x（兼容 Spring Boot 4.x 标准规范） / MyBatis-Plus 3.5.18
- **存储与缓存**：PostgreSQL 16 / Redis 7.2
- **前端技术栈**：Vue 3 (Composition API) / Vite / TypeScript / Pinia / Vue Router / 原生 CSS 变量设计系统规范

## 4. 目录结构
```text
luo-repair-assistant/
├── backend/                      # 后端工程，承载确定性六级保修规则引擎与核心领域业务服务
│   ├── sql/                      # 数据库初始化建库建表脚本与基础字典约束（PostgreSQL 16）
│   ├── src/main/java/            # 领域实体、控制器、服务层与确定性规则判定树核心逻辑
│   └── src/main/resources/       # 基础运行配置、日志配置与本地多环境模板
├── frontend/                     # 前端工程，提供消费品档案登记、三步保修核验与管理端控制台
│   ├── public/                   # 纯静态网站资源与专属矢量品牌印记 favicon.svg
│   ├── src/                      # 前端组件库、各业务视图、TypeScript 强类型契约与全局样式
│   └── index.html                # 单页面应用入口 HTML 宿主模板
└── docs/                         # 设计规范、验收报告、答辩指引与界面截图证据
    ├── demo-script.md            # 毕业答辩 8 步核心演示路径指引与架构设计技术亮点
    ├── screenshots/              # 全端多视口（1440/1024/768/375）无损界面证据与查重索引
    └── task/                     # 项目各阶段基线哈希与执行提示词规范
```

## 5. 环境要求
- **JDK**：OpenJDK 21 或 Oracle JDK 21
- **构建工具**：Apache Maven 3.9.6+
- **前端运行时**：Node.js 20.18+ / npm 10+
- **数据库与中间件**：可访问的 PostgreSQL 16 实例与 Redis 7.2 实例

## 6. 快速启动步骤
1. **数据库初始化**：
   登录 PostgreSQL 16，创建目标数据库（如 `luo_repair_db`），执行建表脚本：
   ```bash
   psql -U postgres -d luo_repair_db -f backend/sql/init.sql
   ```
2. **后端配置与启动**：
   复制配置模板并填写本地开发环境凭证：
   ```bash
   cp backend/src/main/resources/application-local.example.yml backend/src/main/resources/application-local.yml
   # 编辑 application-local.yml 填入数据库与 Redis 真实连接信息
   mvn clean spring-boot:run -Dspring-boot.run.profiles=local
   ```
3. **前端依赖安装与启动**：
   进入前端目录安装依赖并启动本地 Vite 开发服务器（确保端口与后端 CORS 白名单保持一致）：
   ```bash
   cd frontend
   npm install
   npm run dev
   ```

## 7. 配置说明
本地配置文件位于 `backend/src/main/resources/application-local.yml`，关键项如下（以下均为示例占位符）：

| 配置项键名 | 必填 | 说明 | 示例值（占位符） |
|---|---|---|---|
| `spring.datasource.url` | 是 | PostgreSQL JDBC 连接串 | `jdbc:postgresql://<DB_HOST>:<DB_PORT>/<DB_NAME>` |
| `spring.datasource.username` | 是 | 数据库连接用户 | `<DB_USERNAME>` |
| `spring.datasource.password` | 是 | 数据库连接密码 | `<DB_PASSWORD>` |
| `spring.data.redis.host` | 是 | Redis 主机网络地址 | `<REDIS_HOST>` |
| `spring.data.redis.port` | 是 | Redis 通信端口 | `6379` |
| `spring.data.redis.password` | 否 | Redis 鉴权口令（无密码留空） | `<REDIS_PASSWORD>` |
| `spring.data.redis.database` | 是 | Redis 逻辑数据库编号 | `0` |
| `spring.mail.host` | 是 | SMTP 邮件服务器主机名 | `<SMTP_HOST>` |
| `spring.mail.port` | 是 | SMTP 邮件服务器通信端口 | `587` |
| `spring.mail.username` | 是 | 验证码发信邮箱账号 | `<MAIL_USER_ACCOUNT>` |
| `spring.mail.password` | 是 | 邮箱服务商授权码（非登录明文密码） | `<MAIL_AUTH_CODE>` |
| `app.jwt.secret` | 是 | JWT 单会话令牌签名密钥（必须 >= 32 字节） | `<JWT_SECRET_32_BYTES_MIN>` |
| `app.mail.from` | 否 | 邮件发件人显示地址 | `<MAIL_FROM_ADDRESS>` |
| `app.safety.expected-database` | 是 | 校验目标数据库名，防止测试误操作目标库 | `<EXPECTED_DATABASE_NAME>` |

## 8. 账号说明
系统管理员账号（`ADMIN` 角色）不支持前台公开注册，必须由初始化脚本或数据库直接写入。`password_hash` 采用标准 BCrypt 单向加盐哈希算法存储。

管理员插入模板：
```sql
INSERT INTO sys_user (user_account, password_hash, role, display_name, status)
VALUES ('admin@example.com', '<BCrypt 哈希>', 'ADMIN', '系统管理员', 'ACTIVE');
```

生成 `<BCrypt 哈希>` 的推荐方式（使用 Spring Security 或 Python 工具生成）：
```bash
python -c "import bcrypt; print(bcrypt.hashpw(b'YourAdminPassword', bcrypt.gensalt()).decode())"
```

## 9. 测试命令
- **后端离线单元测试**（不连接外部数据库与缓存）：
  ```bash
  mvn test
  ```
- **后端完整集成测试**（连接真实数据库进行契约与数据流校验）：
  ```bash
  mvn verify -Pintegration
  ```
  > 注意：运行前请确保本地 PostgreSQL 数据库已初始化，且 `app.safety.expected-database` 与真实目标库对齐。
- **前端生产构建与类型检查**：
  ```bash
  npm --prefix frontend run build
  ```
- **前端代码规范与类型检查**：
  ```bash
  npm --prefix frontend run lint
  ```

## 10. 接口清单
系统开放的全部 33 项 RESTful API 契约清单如下（已严格对照后端控制器逐条核验）：

| HTTP 方法 | 请求路径 | 访问权限 | 接口业务说明 |
|---|---|---|---|
| POST | `/api/v1/auth/email-code` | 公开 | 发送注册邮箱验证码（Redis 限流） |
| POST | `/api/v1/auth/register` | 公开 | 邮箱验证码注册新消费者账号 |
| POST | `/api/v1/auth/login` | 公开 | 账号密码登录（发放 JWT 单会话令牌） |
| POST | `/api/v1/auth/logout` | 登录用户 | 登出并注销当前 JWT 会话 |
| GET | `/api/v1/auth/me` | 登录用户 | 获取当前登录用户信息与角色权限 |
| GET | `/api/v1/assets` | 消费者 | 分页多条件查询个人消费品档案列表 |
| GET | `/api/v1/assets/stats` | 消费者 | 统计个人各服务状态物品数量 |
| POST | `/api/v1/assets` | 消费者 | 新建消费品档案 |
| GET | `/api/v1/assets/{id}` | 消费者 | 查询消费品档案详情（含核心部件与延保） |
| PUT | `/api/v1/assets/{id}` | 消费者 | 编辑更新消费品档案基础信息 |
| DELETE | `/api/v1/assets/{id}` | 消费者 | 逻辑删除消费品档案 |
| GET | `/api/v1/assets/{assetId}/components` | 消费者 | 查询指定档案的核心部件列表 |
| POST | `/api/v1/assets/{assetId}/components` | 消费者 | 为消费品档案新增核心部件 |
| PUT | `/api/v1/assets/{assetId}/components/{componentId}` | 消费者 | 修改核心部件配置与期限 |
| DELETE | `/api/v1/assets/{assetId}/components/{componentId}` | 消费者 | 删除指定核心部件 |
| GET | `/api/v1/assets/{assetId}/extended-warranties` | 消费者 | 查询指定档案的商业延保列表 |
| POST | `/api/v1/assets/{assetId}/extended-warranties` | 消费者 | 为消费品档案登记延保权益 |
| PUT | `/api/v1/assets/{assetId}/extended-warranties/{warrantyId}` | 消费者 | 修改已登记延保记录 |
| DELETE | `/api/v1/assets/{assetId}/extended-warranties/{warrantyId}` | 消费者 | 删除指定延保记录 |
| POST | `/api/v1/verify/evaluate` | 消费者 | 提交故障与事实事实，执行六级确定性保修核验 |
| GET | `/api/v1/verify/exclusions` | 消费者 | 获取指定物品与故障部件的事实确认单题目 |
| GET | `/api/v1/verify/records` | 消费者 | 分页查询个人保修核验历史记录 |
| GET | `/api/v1/verify/records/{id}` | 消费者 | 查询单条核验记录详情与留档证据包 |
| GET | `/api/v1/official-channels/lookup` | 消费者 | 查询对应品牌品类的官方售后渠道与保外参考价 |
| GET | `/api/v1/admin/rules` | 管理员 | 分页查询保修规则库列表（支持状态与品类过滤） |
| GET | `/api/v1/admin/rules/{id}` | 管理员 | 查询规则库详情（含部件月数矩阵与排除项） |
| POST | `/api/v1/admin/rules` | 管理员 | 创建保修规则草稿 |
| PUT | `/api/v1/admin/rules/{id}` | 管理员 | 更新保修规则草稿（乐观锁并发控制） |
| POST | `/api/v1/admin/rules/{id}/publish` | 管理员 | 发布规则草稿（执行三项前置完整性校验） |
| POST | `/api/v1/admin/rules/{id}/withdraw` | 管理员 | 下架已发布规则 |
| POST | `/api/v1/admin/rules/{id}/new-version` | 管理员 | 基于已有版本派生递增新版本草稿 |
| DELETE | `/api/v1/admin/rules/{id}` | 管理员 | 删除未发布规则草稿（已发布规则物理锁死） |
| GET | `/api/v1/admin/official-channels` | 管理员 | 分页查询官方售后服务渠道列表 |
| GET | `/api/v1/admin/official-channels/{id}` | 管理员 | 查询官方渠道详情及完整保外价目表 |
| POST | `/api/v1/admin/official-channels` | 管理员 | 新建官方售后渠道及保外价目 |
| PUT | `/api/v1/admin/official-channels/{id}` | 管理员 | 编辑官方售后渠道信息与更新价目行 |
| DELETE | `/api/v1/admin/official-channels/{id}` | 管理员 | 删除官方售后渠道及其关联价目项 |
