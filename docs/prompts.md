# AI 使用说明与核心 Prompt

## 1. 使用范围

- 使用工具：TraeCode 编程助手（具体模型以工具界面显示为准）。
- 使用范围：任务书分析、技术选型、后端与前端代码生成、自动化测试、真实接口验证和文档整理。
- 验证方式：Maven 编译、JUnit/MockMvc、真实 SQLite 数据库、HTTP 接口调用和前端生产构建。具体通过情况以 README 的验证记录为准。

以下为实际使用过程中出现的输入和改动记录。

## 2. 项目总体与真实性约束 Prompt

用户原文：

> 阅读这个期末项目任务书，明确环境配置，明确任务要求，明确任务目标。先告诉我我们要做什么怎么做

用户原文：

> 先明确我的要求，做整个任务过程中，不准有任何不真实的数据和操作，自欺欺人，要严格遵循真实性

用户原文：

> 好的，按这个方案来

对应实现：整个 `backend/`、`frontend/`、数据库脚本、测试和项目文档。

## 3. 认证与 RBAC 核心 Prompt 来源

认证与 RBAC 部分的需求输入来自《期末项目任务书》，关键要求原文如下：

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

学生本人未直接手写业务代码；提交前需要完成代码走查，确保能解释自己负责的模块，并如实补充自己实际完成的修改。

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

对应代码：`frontend/src/`。前端任务完成后，实际执行了 `npm run build`，Vite 6.4.6 转换 52 个模块并成功。随后通过真实浏览器验证管理员登录、工单列表空状态、车辆新增和删除、车主权限菜单及本人车辆、退出登录；成功接口响应和控制台无错误均已检查，测试车辆已删除。未声称完成全部角色的 UI 全流程验证。

## 6. 测试生成 Prompt

实际交给测试任务的 Prompt 核心内容节选如下：

> 为 backend 编写并真实运行自动化测试，只修改 backend/src/test/**。至少20个有意义且有断言的测试，不得 assertTrue(true)、禁用测试或无验证调用凑数；至少3个Controller测试。必须真实覆盖：注册含重复用户名、登录成功/失败且失败提示统一、退出后旧Token失效、无权限403、数据归属越权拦截、至少一个完整业务状态流转。覆盖库存不足事务回滚、重复发料不重复扣库存、退料后结算净配件金额、质检驳回返工、未支付不能交车、分页筛选、参数校验，以及用户/角色管理和权限实时生效。执行 Maven 测试并生成JaCoCo报告，检查Service真实LINE覆盖率；不得伪造数字。

对应代码：`backend/src/test/`。最终实际执行 `mvn test`，Surefire 报告显示 34 个测试全部通过，失败、错误、跳过均为 0；JaCoCo XML 显示 Service 行覆盖 692/747（92.64%）。测试过程中真实发现删除被库存流水引用配件时返回 500，随后在 `GlobalExceptionHandler` 补充 SQLite 外键异常到 409 的映射，并重新运行全部测试通过。报告截图见 `docs/coverage.png`。

## 7. 2026-11-30 复核与修复 Prompt

用户原文：

> 补充完整功能，文件可以先不删除，我之后会在其他电脑运行这个项目。补充完功能后，修改过后的文件或者生成的新文件替换掉我发给你的文件夹内的旧文件，只保留一个文件夹就好

对应修改：

- `backend/src/main/java/com/autorepair/AutoRepairApplication.java`：启动时根据 `AUTO_REPAIR_DB_PATH` 自动创建数据库父目录，避免新环境因 `backend/data` 不存在而启动失败。
- `backend/pom.xml`：将 JaCoCo 覆盖率数据输出到系统临时目录，避免中文项目路径下生成乱码目录。
- `README.md`：修正 Git 状态、数据库目录说明和验证记录，删除未留存证据的具体数字与浏览器结论。
- `docs/prompts.md`：补充本次真实 Prompt 和修改范围。

本轮没有新增业务接口，也没有修改数据库结构。

## 8. 2026-12-01 Spring Boot 3.x 升级记录

用户原文：

> 好的，开始升级 Spring Boot 3.x

对应修改：

- `backend/pom.xml`：Spring Boot 2.7.18 → 3.3.5，Java 11 → 17；MyBatis-Plus 改为 `mybatis-plus-spring-boot3-starter`；SpringDoc 改为 2.6.0。
- 40 个 Java 文件：`javax.validation`、`javax.servlet`、`javax.annotation` 改为 `jakarta.*`。
- `SecurityConfig.java`：改为 Spring Security 6 的 `@EnableMethodSecurity`、`authorizeHttpRequests` 写法。
- `application.yml`：删除已废弃的 `spring.mvc.pathmatch` 配置。
- `README.md`、`docs/design.md`：同步版本号、验证记录和中文路径启动说明。

验证结果：34 个测试全部通过；Service 行覆盖 692/747（92.64%）；打包后的 jar 启动成功，`/v3/api-docs` 返回 200，`admin` 登录成功，`/api/auth/me` 返回 51 个权限，无 Token 访问 `/api/work-orders` 返回 401。
