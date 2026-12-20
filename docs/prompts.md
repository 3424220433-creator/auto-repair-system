# AI 使用说明与核心 Prompt

## 1. 使用范围

- 使用工具：
  - 初期底座阶段（2026-11-30 ~ 2026-12-01）：TraeCode 开发代理。
  - 冲刺协作与视觉改版阶段（2026-12-09 ~ 2026-12-16）：Codex、Antigravity 等 AI 编程代理与图像生成工具（用于本地静态表单背景素材制作）。
- 使用范围：任务书分析、技术选型、后端与前端代码编写、自动化测试补充、REVLINE 界面改版与素材制作、Docker/DeepSeek 联调排查及文档整理。
- 验证方式：Maven 单元测试与集成测试（98/98 通过）、JaCoCo 覆盖率报告、GitHub Actions CI、Playwright 真实浏览器 E2E（27/27 通过）、Docker Compose 全栈容器与真实 DeepSeek API 联调、双人 GitHub PR Review。具体验证数据以根 `README.md` 为准。

本文只记录真实出现过的输入、任务依据与验证修正，不虚构未曾发生过的提示词或人工修改记录。

## 2. 项目总体与真实性约束 Prompt

用户原文：

> 阅读这个期末项目任务书，明确环境配置，明确任务要求，明确任务目标。先告诉我我们要做什么怎么做

用户原文：

> 先明确我的要求，做整个任务过程中，不准有任何不真实的数据和操作，自欺欺人，要严格遵循真实性

用户原文：

> 好的，按这个方案来

对应实现：整个 `backend/`、`frontend/`、数据库脚本、测试和项目文档。

## 3. 认证与 RBAC 核心 Prompt 来源

用户没有另外输入一条虚构的“请生成登录模块”提示词。实际输入是上传的《期末项目任务书》及以下真实项目要求。

任务书中作为输入的关键要求原文：

> 注册：用户名（或邮箱）唯一性校验；密码长度≥ 6 位且含字母和数字，由后端校验；新用户默认分配最低权限角色。

> 密码安全：数据库中密码必须用 BCrypt（或同等强度）加盐哈希存储，禁止明文或 MD5；任何接口都不得返回密码字段。

> 退出登录：必须在服务端使当前凭证失效（Session 销毁，或 JWT 加入黑名单/版本号失效）。仅前端删除 Token 不算完成：退出后用旧 Token 调用接口必须返回 401。

> 数据模型：至少包含用户、角色、权限、用户-角色、角色-权限 5 张表，支持一个用户多个角色。

> 后端强制校验：每个业务接口在后端校验权限（Spring Security @PreAuthorize、自定义注解 + 拦截器/AOP 等）。无权限返回 403。只在前端隐藏按钮不算完成，演示时会用 Postman/curl 直接调接口验证。

对应代码：

- `backend/src/main/java/com/autorepair/service/AuthService.java`
- `backend/src/main/java/com/autorepair/security/JwtService.java`
- `backend/src/main/java/com/autorepair/security/JwtAuthenticationFilter.java`
- `backend/src/main/java/com/autorepair/config/SecurityConfig.java`
- `backend/src/main/java/com/autorepair/service/UserService.java`
- `backend/src/main/java/com/autorepair/service/RoleService.java`
- `backend/src/main/resources/schema.sql`
- `backend/src/main/resources/data.sql`

基于实际验证做出的修正：第一次 HTTP 验证发现 `@PreAuthorize` 抛出的 `AccessDeniedException` 被通用异常处理返回为 500，随后在 `GlobalExceptionHandler` 增加 403 映射，并重新请求确认车主访问用户管理接口实际返回 403。旧 Token 退出后返回 401 也已通过真实 HTTP 请求验证。

截至本文生成时，用户未提供学生本人手工修改代码的记录，因此不声称存在人工代码修改。提交前应由真实成员审查、理解并如实补充自己的修改记录。

## 4. 核心维修业务 Prompt

用户原文：

> 我要做的是，汽车维修工单与配件管理系统，面向汽车维修门店，打通“车主预约/送修—服务顾问接车检测报价—客户确认—技师维修—配件领料—质检—结算交车”的全流程，解决纸质工单丢失、配件账实不符、维修进度不可追溯的问题。

用户对方案的确认原文：

> 好的，按这个方案来

对应代码：

- `backend/src/main/java/com/autorepair/service/AppointmentService.java`
- `backend/src/main/java/com/autorepair/service/WorkOrderService.java`
- `backend/src/main/java/com/autorepair/service/RequisitionService.java`
- `backend/src/main/java/com/autorepair/service/PartService.java`
- `backend/src/main/java/com/autorepair/service/QualityService.java`
- `backend/src/main/java/com/autorepair/service/SettlementService.java`

基于实际业务验证做出的设计落实：金额统一使用分；库存只能通过入库、发料和退料流水变化；重复发料返回冲突且不重复扣库存；报价驳回返回检测，质检驳回返回维修；结算使用实际发料减退料后的净配件金额。

## 5. 前端生成 Prompt

实际交给前端开发任务的 Prompt 核心内容节选如下（省略本地绝对路径和重复说明，不添加未出现过的指令）：

> 你负责在当前项目中实现 frontend/ 下的 Vue 3 + Vite 前端，只做前端，不修改 backend/、docs/ 或根 README，不执行任何 Git commit。项目是“汽车维修工单与配件管理系统”，后端已实现，实际端口8080，统一响应 {code,message,data}，JWT 放 Authorization: Bearer。请先阅读 Controller 和必要 DTO，以真实接口为准，不要臆造字段。用户最高要求是绝对真实：不得硬编码业务列表、伪造操作结果、伪造构建或测试。前端需完整支撑演示：登录/注册/退出、当前用户权限；车辆CRUD；预约创建/受理/驳回/取消/转工单；工单列表详情、接车、指派技师、提交检测与报价、车主确认/驳回报价、维修记录、提交质检、交车；配件CRUD和入库、库存流水；领料申请/取消/发料/退料；质检通过/驳回；结算生成/收款；管理员用户与角色权限管理。按角色显示可执行操作，但按钮控制只是体验，后端才是真正鉴权。技术：Vue3、Vue Router、Vite，JavaScript即可，不引入大型UI库；使用fetch封装API，Vite代理 /api 到8080，localStorage只保存实际登录返回的Token和用户信息。完成后实际运行 npm install 和 npm run build；若失败要修复并重跑，最终报告实际执行结果和未验证项。

对应代码：`frontend/src/`。前端任务报告依赖安装和生产构建成功后，主线程又实际执行 `npm run build`，Vite 6.4.6 转换 52 个模块并成功。随后通过真实浏览器验证管理员登录、工单列表空状态、车辆新增和删除、车主权限菜单及本人车辆、退出登录；成功接口响应和控制台无错误均已检查，测试车辆已删除。未声称完成全部角色的 UI 全流程验证。

## 6. 测试生成 Prompt

实际交给测试任务的 Prompt 核心内容节选如下：

> 为 backend 编写并真实运行自动化测试，只修改 backend/src/test/**。至少20个有意义且有断言的测试，不得 assertTrue(true)、禁用测试或无验证调用凑数；至少3个Controller测试。必须真实覆盖：注册含重复用户名、登录成功/失败且失败提示统一、退出后旧Token失效、无权限403、数据归属越权拦截、至少一个完整业务状态流转。覆盖库存不足事务回滚、重复发料不重复扣库存、退料后结算净配件金额、质检驳回返工、未支付不能交车、分页筛选、参数校验，以及用户/角色管理和权限实时生效。执行 Maven 测试并生成JaCoCo报告，检查Service真实LINE覆盖率；不得伪造数字。

对应代码：`backend/src/test/`。最终由主线程实际执行 `.\mvnw.cmd clean test`，Surefire XML 显示 34 个测试全部通过，失败、错误、跳过均为 0；JaCoCo XML 显示 Service 行覆盖 702/757（92.73%）。测试过程中真实发现删除被库存流水引用配件时返回 500，随后在 `GlobalExceptionHandler` 补充 SQLite 外键异常到 409 的映射，并重新运行全部测试通过。报告截图见 `docs/coverage.png`。

## 7. 2026-11-30 复核与修复 Prompt

用户原文：

> 补充完整功能，文件可以先不删除，我之后会在其他电脑运行这个项目。补充完功能后，修改过后的文件或者生成的新文件替换掉我发给你的文件夹内的旧文件，只保留一个文件夹就好

对应修改：

- `backend/src/main/java/com/autorepair/AutoRepairApplication.java`：启动时根据 `AUTO_REPAIR_DB_PATH` 自动创建数据库父目录，避免新环境因 `backend/data` 不存在而启动失败。
- `backend/pom.xml`：将 JaCoCo 覆盖率数据输出到系统临时目录，避免中文项目路径下生成乱码目录。
- `README.md`：修正 Git 状态、数据库目录说明和验证记录，删除未留存证据的具体数字与浏览器结论。
- `docs/prompts.md`：补充本次真实 Prompt 和修改范围。

本轮没有新增业务接口，也没有修改数据库结构。

---

## 8. 2026-12-09 ~ 2026-12-14 双人冲刺协作与附加分模块开发

本阶段由陈子炫与苏培恒依据团队确认的 [两周冲刺分工与任务认领书](division-plan.md) 拆分为独立功能分支推进（PR #1 至 PR #16），全部经过对方在 GitHub PR 页面的人工 Review 后合并，不事后补造未留存原文的对话提示词。主要模块与对应实现如下：

- **底座修复与运营看板 / Redis / 外部对接 / 容器 CI（苏培恒，PR #4–#9）**：
  - 多角色数据隔离修复与 `sys_seed` 权限防覆写保护（`RoleService.java`、`data.sql`、`SeedDataPersistenceTest.java`）
  - 运营看板统计与 Redis 缓存/分布式锁（`DashboardController.java`、`DashboardService.java`、`DashboardCacheService.java`、`RedisLockService.java`）
  - MinIO 工单附件（`AttachmentController.java`、`FileStorageService.java`、`WorkOrderAttachmentService.java`）
  - ZXing 预约核销二维码（`VerificationController.java`、`VerificationCodeService.java`）与 SMTP 邮件提醒台账（`MailNotificationService.java`）
  - Docker Compose、前后端 Dockerfile 与 `.github/workflows/ci.yml`
- **安全增强 / 审计 / VO 聚合 / WebSocket / AI / E2E 与无障碍（陈子炫，PR #1–#3、#11–#16）**：
  - 个人中心、Access/Refresh 双令牌轮换、`@RateLimit` 限流与登录失败锁定（`ProfileController.java`、`RefreshTokenService.java`、`RateLimitAspect.java`、`LoginAttemptService.java`）
  - `@AuditLog` AOP 操作审计日志与前端查询页（`AuditLogAspect.java`、`AuditLogController.java`、`AuditLogsView.vue`）
  - Redis SVG 图形验证码（`CaptchaService.java`、`AuthController.java`）
  - VO 关联名称批量聚合与单车维保履历（`ReferenceLookupService.java`、`VehicleController.java`）
  - JWT 鉴权 WebSocket 实时推送（`websocket/WebSocketConfig.java`、`JwtHandshakeInterceptor.java`、`RealtimeNotificationService.java`）
  - 权限隔离 AI 故障预检与工单摘要（`AiAssistantController.java`、`AiAssistantService.java`）
  - 全站无障碍改造与 Playwright 浏览器端到端测试（`frontend/e2e/`）

## 9. 2026-12-14 ~ 2026-12-16 REVLINE 前端改版、24 场景表单与全栈演练收口（PR #17）

本阶段先由 Codex 在本地特性分支 `feat/revline-ui` 完成 REVLINE 官网与工作台视觉整体改版及中英双语 i18n，再由陈子炫使用 Antigravity 完成首页动效微调、对照任务书的功能审计、Docker + DeepSeek 实机联调、24 场景独立配图分栏表单升级及细节修复，经苏培恒 Review 批准后通过合并提交 `443ed05` 合入 `main`。

### 9.1 真实用户输入的核心 Prompt 原文

1. **首页流程区进度条与线稿车体动效优化**：
   > 我截图的这一面，你会发现我已经拉到这一页中心了但是底部的进度条还在非常前面。图二这样我都划出去一部分了他才到最后的进度显示完整。我需要你给我调整一下。另外，我想要我从上一页划到这一页的时候我们的这个线稿图这个车也能够从右边进入画面，而不是一直是在那个位置固定的，缺少一些灵动感。
   > （二次微调反馈）：但是现在这个感觉停的有点早了。就是我还没完全进入这一页面这个车已经停了，而且下面的进度条也到了最后。我要你再做一些微调就行了。

2. **对照任务书客观功能审计**：
   > 你先对照着任务书先帮我测试一下我们这个项目的具体功能有没有达到任务书的要求……我希望你能够诚实的客观的进行测试，不要可以隐瞒什么。最终我的目的是能够有一个完整的项目可以放心的展示，所以查出问题没有关系的。

3. **修复演练前隐患并接入 DeepSeek 官方 API 实测**：
   > 那么接下来我决定跑一次完整的，就当我们最后展示前的一次演练……我打算接入DeepSeek官方的API……把非法 JSON 返回 500、Redis 看板缓存无主动淘汰、Docker Compose 未透传 AI 环境变量这些可以修的直接修好。默认还是英文就行。

4. **24 个不重复场景的分栏表单视觉升级与人工审美把关**：
   > 我发现在填表单的界面上还是差点意思。非常的普通。我觉得不够高级啊，太普通了。我在想你可以做一个有背景的填表的样子。然后背景的话每个表单也不要重复。风格的话和我们的项目整体的UI风格要相近。
   > （多轮出图后由学生本人筛选定稿）：对于线稿图，我还是喜欢第一版，细一些的看起来不那么抢眼。然后另外的话我不喜欢摄影版B的那种风格，摄影版A的感觉那个车是宝马，我还是想要保持咱们保时捷911 GT3 RS的。

5. **人工验收排查并移除刺眼红色焦框**：
   > 整体没有问题了。但是我发现你给我这有两处截图有红框，这是实际项目中就有的还是你标的？如果是实际显示的你帮我去掉，我不需要这个红框，太扎眼了。然后你可以把小细节也优化了。

### 9.2 对应代码文件与基于真实验证的修正

- **后端与容器修复**（提交 `ecaa501`、`9b740fe`）：
  - `GlobalExceptionHandler.java`：补充 400（非法 JSON/缺参/类型不匹配）、404（未知接口）、405、413 映射，屏蔽堆栈。
  - `DashboardCacheService.java` 及 `AppointmentService`/`VerificationCodeService`/`WorkOrderService`/`PartService`：接入事务提交后（`TransactionSynchronizationManager.afterCommit`）主动淘汰看板缓存。
  - `MinioConfig.java`、`FileStorageService.java`、`docker-compose.yml`：拆出离线 `public-endpoint` 预签名客户端，透传 `MINIO_PUBLIC_ENDPOINT` 与 `AI_*` 环境变量，并在实机完成 DeepSeek `LLM_API` 联调；统一 `frontend/Dockerfile` 与 `.github/workflows/ci.yml` 至 Node 22。
  - `MaterialRequisitionMapper.java`、`PartMapper.java`、`UserMapper.java`、`data.sql`：将 SQLite 默认 UTC `CURRENT_TIMESTAMP` 统一替换为本地时区时间（`Asia/Shanghai`），消除 8 小时偏移。
  - `ReferenceLookupService.java`、`WorkOrderAttachmentService.java`、`AttachmentResponse.java`：回填附件真实上传人姓名 `uploaderName`。
- **前端动效、表单与细节修复**（提交 `d51bc6a`、`30956e2`）：
  - `frontend/src/site/scenes.js`、`site.css`、`SiteView.vue`：实现流程区车体线稿右侧滑入与居中进度同步。
  - `frontend/src/components/formScenes.js`、`AppModal.vue`、`workspace/forms.css`、`frontend/public/media/forms/*.webp`（24 张本地独立 WebP 素材）及 `ProfileView.vue`：落地 24 场景分栏/横幅表单布局与注册页独立背景切换。
  - `frontend/src/styles.css`、`AppModal.vue`、`messages.json` 及相关视图：移除刺眼 `#ff7474` 红色焦框，改为克制银白键盘焦线；非文本类弹窗打开时聚焦容器自身；修复 4 处中英文括号混用、英文 `Booking` 拼写及车辆所属车主真实姓名显示。
  - `frontend/e2e/forms.spec.js`、`site.spec.js`：补充回归断言，27/27 Playwright E2E 全部通过。

## 10. 2026-12-16 最终文档与覆盖率核对

用户指令要求对照《期末项目任务书》盘点缺漏，补齐 `README.md` 全部 14 项必写章节、两位成员真实学号与分工、7 角色 × 56 权限完整矩阵、8 项已落地附加分证据，并在最新 `main` 上重跑 `mvn test`（98/98 通过，总行覆盖率 88.12%，Service 层行覆盖率 88.24%）替换 `docs/coverage.png` 与补全本文档。
