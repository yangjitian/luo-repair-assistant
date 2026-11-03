# P7-01 · 交付收尾与答辩准备

你是本项目的 Coding Agent。

---

## 〇、先读这一句

**MVP 范围内的功能已经 100% 完成，本单不新增任何功能。**

`RULES.md` §1 用白名单列了范围，用黑名单列了禁止项。白名单里的每一条都已实现并验收，黑名单里的每一条都没有碰。因此本单只做四件交付收尾的事：**建立版本基线、清理遗留物、补齐验收截图、写文档与演示脚本**。

任何"再加个 XX 功能"的想法，都要先由人类修改 `RULES.md` §1 的范围——那不是你的权限。

---

## 一、现状基线（不要重复做，也不要破坏）

| 模块 | 已实现 | 证据 |
|---|---|---|
| 认证 | 邮箱验证码注册、登录、登出、`/me`；JWT + Redis 单会话 | `AuthPipelineIT` |
| 商品档案 | 增删改查、分页、统计、逻辑删除、归属隔离 | `AssetCrudAndIsolationIT` |
| 部件 / 延保 | 子资源 CRUD，随商品访问 | `ConsumerAssetServiceTest` 15 条 |
| 规则库 | 版本化 CRUD、发布 / 撤回 / 派生 / 删草稿、乐观锁、发布三项校验 | `AdminWarrantyRuleServiceTest` 14 条 |
| 官方渠道 | 管理端 CRUD + 消费者侧 `lookup` | `OfficialChannelServiceTest` 3 条 |
| 六级核验 | `engine/ruletree` 纯函数引擎 + 4 个接口 + 记录只增不改 | `RuleTreeEngineTest` 18 条、`VerifyMainPipelineIT` |
| 经济性红线 | `engine/redline` + 65% 阈值 + `next_action.redline` | `RedlineEngineTest` 8 条、`RedlinePersistenceIT` |
| 测试 | **81 单元测试 + 8 集成测试，全绿** | `target/surefire-reports` |

接口共 **37 个**：Auth 5、档案 6、部件 4、延保 4、核验 4、渠道查询 1、管理端规则 8、管理端渠道 5。

**下面这些已经是对的，不要"顺手优化"**：`backend/.gitignore` 里刻意忽略 `application-local.yml` / `sql/` / `RULES.md` / `AGENTS.md`；`consumer_asset` 的逻辑删除；核验记录只增不改；红线阈值走配置。

---

## 二、A 段：建立版本基线

### 2.1 现状

`.git` 目录存在，但 `git rev-list --count HEAD` 报 `unknown revision`——**这个仓库从来没有过任何一次提交**，`git status` 里所有目录都是 `??`。

对一个要交的毕业设计来说这是硬伤：没有版本历史，误删无法恢复，导师要看"开发过程"时无据可查。

### 2.2 要做的事

**第 1 步：补根目录 `.gitignore`**

`backend/.gitignore` 与 `frontend/.gitignore` 各有一份，根目录没有。新建根 `.gitignore` 只补这两类，**不要把已有的规则搬上来**（`backend/.gitignore` 里那几条是本项目刻意加的）：

```gitignore
# 项目内部数据（记忆、技能），不进版本库
.workbuddy/

# 临时脚本与中间产物
scratch/
docs/tmp/
```

**第 2 步：处理 `scratch/`**

里面只有一个 `run_ui_tests.mjs`。先看它是什么：如果是可复用的测试脚本，移到 `docs/scripts/` 并写一句用法；如果是一次性调试残留，删掉。

**第 3 步：首次提交，按阶段分组**

不要一个 giant commit。按下面顺序分成 7 个，每个 message 用「类型(范围): 一句话」：

| # | 提交内容 | message 示例 |
|---|---|---|
| 1 | `backend/pom.xml`、`application.yml`、`application-local.example.yml`、启动类、`common/`、`config/`、`exception/`、`enums/` | `chore(backend): 初始化 Spring Boot 工程骨架与统一响应体` |
| 2 | P1 认证相关（`controller/AuthController`、`service/Auth*`、`util/JwtUtils`、`interceptor/`、`RegisterCode*`、`mapper/SysUserMapper`、`entity/SysUser`） | `feat(auth): 邮箱验证码注册与 JWT 单会话登录` |
| 3 | 档案 / 部件 / 延保 | `feat(asset): 消费品档案、部件与延保记录的增删改查` |
| 4 | 管理端规则库 + 官方渠道 | `feat(admin): 版本化保修规则库与官方售后渠道后台` |
| 5 | `engine/ruletree` + 核验接口 | `feat(verify): 六级保修核验确定性引擎与核验记录` |
| 6 | `engine/redline` + 渠道 lookup | `feat(redline): 经济性红线判定与官方保外价目查询` |
| 7 | 全部测试 + 前端 + `docs/` | `test: 补充单元测试与集成测试，补齐前端页面` |

第 7 个如果太大，可以拆成 `test:`、`feat(web):`、`docs:` 三个。

**第 4 步：提交前逐项确认**

```bash
git status --short
```

必须确认下列文件**没有**出现在待提交列表里：

- `backend/src/main/resources/application-local.yml`（含数据库口令、JWT 密钥、SMTP 授权码）
- `backend/sql/init.sql`
- `backend/RULES.md`、`backend/AGENTS.md`
- `frontend/node_modules/`

一旦发现在列表里，**立刻停下来汇报**，不要用 `git rm --cached` 自行处理——先确认是不是 `.gitignore` 被改坏了。

---

## 三、B 段：清理遗留物

1. **`frontend/src/views/HomeView.vue`**：全项目 `grep` 无任何引用，路由 `/` 直接 `redirect: '/assets'`。删。

2. **`docs/screenshots/` 里的重复图**：`new-login-*.png`（4 张）、`new-register-1440.png`、`test-login.png` 与 `P1-02-*` 系列重复，是迭代过程中的临时产物。删，只留规范的 `P{阶段}-{序号}-{页面}-{宽度}.png`。

3. **未被引用的组件**：动手前用 `grep -rn "组件名" frontend/src` 逐个确认，**不许凭猜测删**。已知的 10 个组件都在用，但建议复核 `AppNotice.vue` 是否真的替换完了所有 `alert()`（`grep -rn "alert(" frontend/src` 应为 0）。

4. **`backend/target/`** 下有一批 `.dumpstream` 文件，是 Maven 构建崩溃残留。`target/` 已被忽略，确认即可，不需要删（但可以在汇报里提一句它暗示过构建异常）。

---

## 四、C 段：补齐 P4 / P5 验收截图

`docs/screenshots/` 目前只到 `P3-01-*`，**P4 和 P5 一张都没有**。这是答辩 PPT 的主要素材来源，比代码更容易被评委看到。

### 4.1 命名规范

`P{阶段}-{序号}-{页面}-{宽度}.png`，例：`P4-01-verify-result-L4-1440.png`

### 4.2 清单

**P4（核验）**

| 文件 | 内容 |
|---|---|
| `P4-01-verify-step1-1440` | 步骤一，选档案 |
| `P4-02-verify-step2-1440` | 步骤二，故障部件 + 事实确认单（要能看见题目与三态单选） |
| `P4-03-verify-result-L1-1440` | 结论卡 L1 需人工核实 |
| `P4-04-verify-result-L2-1440` | L2 命中免责条款 |
| `P4-05-verify-result-L3-1440` | L3 信息不足 |
| `P4-06-verify-result-L4-expired-1440` | L4「已过保 N 天」 |
| `P4-07-verify-result-L4-not-covered-1440` | L4「不在保障范围」（与上一条文案不同，两张都要） |
| `P4-08-verify-result-L5-1440` | L5 存在不确定项 |
| `P4-09-verify-result-L6-1440` | L6 在保 |
| `P4-10-verify-record-list-1440` | 记录列表 |
| `P4-11-verify-record-detail-1440` | 记录详情（证据包展开） |
| `P4-12-verify-step2-{375,768,1024}` | 步骤二四宽度适配 |

**P5（红线）**

| 文件 | 内容 |
|---|---|
| `P5-01-redline-below-threshold-1440` | 维修价低于 65%，结论「可优先维修」 |
| `P5-02-redline-above-threshold-1440` | 维修价高于 65%，结论「建议考虑换新」 |
| `P5-03-redline-missing-new-price-1440` | 缺新品参考价时的提示 |
| `P5-04-official-channel-panel-1440` | 官方渠道信息（热线 + 三个入口链接） |
| `P5-05-redline-{375,768,1024}` | 对比条四宽度，重点看阈值标注不压字 |

### 4.3 要求

- **必须是真实数据跑出来的**，不许用 `__fixtures__.ts` 那种假数据（该文件已删除，别再造）
- 截图前确保浏览器缩放 100%、无滚动条遮挡、无 Toast 残留
- 窄屏截图必须用真正的视口宽度（`Emulation.setDeviceMetricsOverride`），不要截一张宽图再裁
- 每张图配一行说明写在 `docs/screenshots/README.md` 里，按文件名列出「这张图证明了什么」

---

## 五、D 段：README 与演示脚本

### 5.1 根目录 `README.md`（新建）

必须包含，顺序如下：

1. **一句话简介**：个人消费品保修识别与维修决策系统。
2. **明确的边界声明**（这段答辩加分）：本项目为确定性规则引擎，不接 LLM、不做 OCR、不含商家与比价；范围外功能见 `RULES.md` §1。
3. **技术栈与版本**：Java 21 / Spring Boot 4.1.x / MyBatis-Plus 3.5.18 / PostgreSQL 16 / Redis 7.2 / Vue 3 + Vite + TS。
4. **目录结构**：三层目录树，每个目录一句话说明。
5. **环境要求**：JDK 21、Maven 3.9.6、Node 20+、可访问的 PostgreSQL 16 与 Redis 7.2。
6. **启动步骤**（三步，按顺序）：
   - 建库：在目标库执行 `backend/sql/init.sql`
   - 后端：复制 `application-local.example.yml` → `application-local.yml` 并填写，`mvn spring-boot:run -Dspring-boot.run.profiles=local`
   - 前端：`npm install && npm run dev`（默认 5171，需与后端 CORS 白名单一致）
7. **配置说明**：用一个表列出 `application-local.yml` 必填的键名与含义，**值用占位符**。绝不要写任何真实口令、密钥、SMTP 授权码。
8. **账号说明**：管理员只能由 SQL 创建。给一段 INSERT 模板，`password_hash` 用 `'<BCrypt 哈希>'` 占位，并说明用 `BCryptPasswordEncoder` 生成。
9. **测试命令**：
   - `mvn test`：81 个单元测试，不连外部服务
   - `mvn verify -Pintegration`：8 个集成测试，**需要连库，且会真的写数据**，跑前确认目标库
   - `npm run build` / `npm run lint`
10. **接口清单**：37 个接口的表格（方法 / 路径 / 权限 / 说明），从现有控制器逐个核对，不要凭记忆写。

### 5.2 `docs/demo-script.md`（新建，一页）

一段答辩演示路径，8 步，每步写「点什么 / 屏幕上会出现什么 / 一句话怎么讲」：

1. 注册（说明为什么用邮箱验证码而不是手机号）
2. 登录后进设备档案
3. 新建一台设备（说明为什么"购买/签收/开票"三个日期都要留，且起算日优先级可配）
4. 给设备加一个部件（说明"整机过保但主板在保"怎么判）
5. 进核验，故意答「不确定」→ 得到 L5（说明引擎不猜，宁可让人工核实）
6. 重答「是」进水 → 得到 L2（说明第 2 级优先于过保判断）
7. 换一台过保设备 → 得到 L4 → 选官方保外维修项 → 算出红线（说明 65% 是严格大于）
8. 打开核验记录 → 详情里展开证据包（说明每条结论可回溯到当时的规则版本）

最后附一句可讲的"技术亮点"清单：确定性引擎可单测、规则版本化不可篡改、记录只增不改、JSONB 证据包、乐观锁防并发覆盖。

---

## 六、E 段：演示数据（人填，你只给清单）

现在库里只有 `IT_PHONE_STD` 这类测试数据，演示时屏幕上显示「测试品牌」，评委一眼能看出是假数据。

**但 RULES §5.8 明确禁止 Agent 编造品牌保修月数、免责条款、官方热线和价格。** 所以这一段你只做一件事：出一份清单模板，交给人去填。

清单形式（写进 `docs/demo-data-checklist.md`）：

| 对象 | 字段 | 谁来填 | 备注 |
|---|---|---|---|
| 规则 | 品牌 / 品类 / 权威等级 / 生效起止 | 人 | |
| 规则 | 部件保修月数（整机、主板、屏幕、电池…） | **人**，须来自品牌官网政策页 | 抄不到就留空，不要猜 |
| 规则 | 免责条件编码与文案 | **人** | 编码用 `LIQUID_DAMAGE` 这类英文常量 |
| 规则 | `source_url` / `policy_snapshot_text` | **人** | 拿不准的条款在快照里标【待验证】 |
| 渠道 | 热线 / 保修查询 / 网点 / 在线报修 | **人** | |
| 价目 | 维修项名称 / 对应部件 / 参考价 | **人** | 同一品牌同一品类 |
| 档案 | 三台演示设备（在保 / 过保 / 部件不在保障范围） | 人 | 用它自己或家人的真实设备信息 |

并在清单里写清：演示需要的三种结论至少各有一台设备能稳定复现（L6、L2、L4-过保 + 红线）。

---

## 七、验收标准

1. `git log --oneline` 至少 7 条提交，每条 message 符合 §2.2 的格式
2. `git ls-files | grep -E "application-local|RULES.md|AGENTS.md|init.sql|node_modules"` **输出为空**
3. `frontend/src` 下无 `HomeView.vue`，`npm run build` 仍通过
4. `grep -rn "alert(" frontend/src` 为 0
5. `docs/screenshots` 含 P4 系列 12 组、P5 系列 5 组，命名符合规范，`README.md` 逐张有说明
6. 根目录 `README.md` 齐全十个部分，**不含任何真实口令或密钥**
7. `docs/demo-script.md` 8 步写完
8. `docs/demo-data-checklist.md` 交给人类填写，你**没有**代填任何政策数值
9. `mvn test` 81 个全绿；`npm run build` 与 `npm run lint` 通过

---

## 八、绝对禁止

- 新增任何功能、接口、页面、表、字段
- 修改 `RULES.md`、`AGENTS.md`、`init.sql`
- 编造品牌保修期、免责条款、官方热线、参考价（RULES §5.8）。数据不懂就留空，让人类填
- 把 `application-local.yml`、JWT 密钥、SMTP 授权码、任何真实口令写进 `README.md`、`.md` 文档或提交
- `git add .` 之后不检查就 `git commit`——必须先 `git status --short` 逐项看过
- `git push --force`、`git reset --hard`、删除 `.git`
- 为了让截图好看去改样式或造假数据
- 把「截图截了」说成「功能验证过」——截图只是素材，验证结论以测试为准

---

## 九、交付汇报格式

1. 改动文件清单（新增 / 修改 / 删除）
2. `git log --oneline` 完整输出
3. `git ls-files | grep -E "application-local|RULES.md|AGENTS.md|init.sql|node_modules"` 的原样输出（应为空）
4. `scratch/run_ui_tests.mjs` 的处置结论（移走还是删除，为什么）
5. P4 / P5 截图清单，逐张一行说明
6. `README.md` 的目录结构（贴标题层级即可，不要贴全文）
7. 演示数据清单已交付给人，**明确写出哪些字段等待人类填写**
8. `mvn test` 与 `npm run build` 的输出摘要
9. 与本单的偏差及原因
10. 遗留问题

本单结束后项目进入答辩准备，不再有新的开发阶段。
