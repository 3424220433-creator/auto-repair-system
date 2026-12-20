# 汽车维修工单与配件管理系统（REVLINE / 驰修）

面向汽车维修门店的前后端分离课程项目，基于 **Vue 3 + Spring Boot 3.3.5 + SQLite + Redis + MinIO + WebSocket + DeepSeek AI** 构建，打通「车主预约/到店核销 → 服务顾问接车检测报价 → 客户确认/驳回 → 技师维修与领料 → 配件库发料/退料 → 质检（含返工）→ 结算收款 → 交车」全业务闭环。

---

## 1. 项目简介

传统小型汽修门店普遍存在纸质工单易丢失、配件账实不一致、报价与维修进度不透明、多角色交接难追溯等问题。本系统以**维修工单状态机**为主线，以**工单状态日志**、**配件库存流水**和**系统操作审计日志**为三条追溯链，覆盖门店 7 类核心角色：

- **系统管理员（ADMIN）**：用户、角色、权限、审计日志及全局数据管理
- **车主（OWNER）**：车辆档案、在线预约、核销码出示、报价确认/驳回、工单/质检/结算与维保履历查看
- **服务顾问（ADVISOR）**：预约受理/驳回/核销转工单、现场建单、接车、检测报价、指派技师、交车、运营看板
- **维修技师（TECHNICIAN）**：被分配工单维修记录、领料申请/取消、工单附件上传、提交质检
- **配件管理员（PARTS_MANAGER）**：配件档案、入库、发料、退料、库存流水与低库存预警
- **质检员（INSPECTOR）**：维修质量检查（通过或驳回返工）
- **结算员（CASHIER）**：按实际工时与净领料生成结算单、确认收款、运营看板

---

## 2. 团队与分工

本项目由 2 人协作完成，采用功能分支 + Pull Request + 互相 Review 模式开发（截至合并 PR #17 共 **97 次提交**、跨 **3 个自然周**、**16 个已合并 PR**，双方均有后端核心业务与单元测试提交）。

| 姓名 | 学号 | GitHub 账号 | 负责模块 | 主要文件 / 目录 | 贡献比例 |
|---|---|---|---|---|---|
| 陈子炫 | 24219111211 | `Chen-z-x9` | 安全增强（个人中心、Access/Refresh 双令牌轮换、登录失败锁定、`@RateLimit` 限流、Redis 图形验证码）、`@AuditLog` AOP 审计日志、VO 关联信息聚合与车辆维保履历、JWT 鉴权 WebSocket 实时推送、权限隔离 AI 故障预检与工单摘要、全站无障碍改造与 Playwright E2E、REVLINE 前端视觉改版与 24 场景分栏表单及后端/Docker/CI 收口修复 | `backend/.../aspect/`、`websocket/`、`ProfileController.java`、`AuditLog*.java`、`Captcha*.java`、`RefreshTokenService.java`、`LoginAttemptService.java`、`RateLimitService.java`、`ReferenceLookupService.java`、`AiAssistant*.java`、`frontend/src/site/`、`frontend/src/workspace/`、`frontend/src/components/formScenes.js`、`frontend/e2e/` 及对应后端单元/集成测试 | 50% |
| 苏培恒 | 24219111240 | `3424220433-creator`（提交名 `苏培恒` / `3424220433-creator`） | 系统初始底座（认证体系、RBAC 五表与管理接口、车辆/预约/工单/配件/领料/质检/结算核心业务与初始前后端/测试）、多角色数据隔离修复与种子权限保护、门店运营看板统计、Redis 缓存与发料/收款分布式锁、MinIO 工单附件存储、ZXing 预约核销二维码、SMTP 预约邮件提醒与通知台账、Docker Compose 与 GitHub Actions CI 初版搭建 | `Auth*.java`、`User*.java`、`Role*.java`、`Vehicle*.java`、`Appointment*.java`、`WorkOrder*.java`、`Part*.java`、`Requisition*.java`、`Quality*.java`、`Settlement*.java`、`Dashboard*.java`、`RedisLockService.java`、`FileStorageService.java`、`AttachmentController.java`、`WorkOrderAttachmentService.java`、`Verification*.java`、`MailNotificationService.java`、`schema.sql`、`data.sql`、`docker-compose.yml`、`.github/workflows/ci.yml` 及对应后端单元/集成测试 | 50% |

---

## 3. 技术栈

| 层次 | 技术及版本 | 说明 |
|---|---|---|
| 运行环境 | JDK 17（本地验证 JDK 17.0.20.1）、Node.js 22+ | 满足 Spring Boot 3.x 与 Vite 6 / Playwright 要求 |
| 后端框架 | Spring Boot 3.3.5、Spring Security 6.3、Spring AOP | 严格 MVC 分层 + 方法级权限控制与切面限流/审计 |
| 数据访问 | MyBatis-Plus 3.5.7、SQLite JDBC 3.45.3.0 | 文件型持久化关系数据库，支持建表与种子脚本一键初始化 |
| 认证安全 | JJWT 0.11.5、BCrypt、`token_version`、双令牌轮换 | Access/Refresh Token 轮换、服务端强制失效、图形验证码与登录锁定 |
| 缓存与锁 | Spring Data Redis + Redis 7（`redis:7-alpine`） | 图形验证码、看板热点缓存与写后淘汰、发料/收款分布式锁（无 Redis 自动降级） |
| 实时通信 | Spring WebSocket | `/ws/notifications` JWT 握手鉴权 + 业务流转实时推送 |
| 外部对接 | MinIO Java SDK 8.5.12、Google ZXing 3.5.3、Spring Mail | 工单图片/PDF 附件预签名上传预览、预约核销二维码、预约邮件提醒与台账 |
| AI 集成 | OpenAI 兼容 REST API（默认适配 DeepSeek `deepseek-chat`） | 后端发起调用并做权限隔离；未配置 Key 时自动规则预检降级 |
| 接口文档 | SpringDoc OpenAPI 2.6.0 | 自动暴露 Swagger UI 与 OpenAPI 3 JSON |
| 前端框架 | Vue 3.5.13、Vue Router 4.5.0、vue-i18n 11.5.0、GSAP 3.15.1、Vite 6.1.0 | REVLINE 深色工业美学、中英双语切换、24 场景独立配图分栏表单 |
| 测试与质量 | JUnit 5、MockMvc、Spring Security Test、JaCoCo 0.8.11、Playwright 1.66.0 | 后端 98 用例（行覆盖 88.12%）+ 真实浏览器 E2E 27 用例 |
| 容器与 CI | Docker Compose、Eclipse Temurin 17 JRE、Nginx、GitHub Actions | 一键编排 4 容器全栈启动，PR/Push 自动执行后端测试与前端构建 |

> 声明：本项目未使用若依（RuoYi）、JeecgBoot、Pig 等现成全栈后台脚手架，认证、RBAC、业务状态机与前后端代码均为本项目独立设计与实现。

---

## 4. 系统架构

### 4.1 总体架构图

```mermaid
flowchart LR
    Browser[浏览器 / 移动端] -->|HTTP / WebSocket| Nginx[Vue 3 前端 / Nginx :8088]
    Nginx -->|/api & /ws 代理| Security[Spring Security + JWT 过滤器]
    Security --> AOP[AOP 切面: 限流 @RateLimit / 审计 @AuditLog]
    AOP --> Controller[Controller 接口层 18 个控制器]
    Controller --> Service[Service 业务层: 权限/归属/状态机/事务]
    Service --> Mapper[Mapper 数据访问层 MyBatis-Plus]
    Mapper --> SQLite[(SQLite 持久化数据库 21 表)]
    Service <--> Redis[(Redis 7: 验证码 / 看板缓存 / 分布式锁)]
    Service <--> MinIO[(MinIO 对象存储: 工单附件)]
    Service --> SMTP[SMTP 邮件服务 + 通知台账]
    Service <--> LLM[DeepSeek OpenAI 兼容 API]
    Service --> WS[WebSocket 实时通知处理器]
    WS -.->|JWT 握手鉴权推送| Browser
```

### 4.2 后端分层与包结构（`backend/src/main/java/com/autorepair`）

```text
com.autorepair/
├── aspect/      @AuditLog 操作审计切面、@RateLimit 接口限流切面
├── common/      统一响应 ApiResponse、全局异常 GlobalExceptionHandler、自定义异常与注解
├── config/      Security、MyBatis-Plus、OpenAPI、Redis、MinIO、Jackson 时区等配置
├── controller/  18 个 REST 控制器：参数接收、@Valid 校验、@PreAuthorize 权限拦截
├── dto/         请求参数对象与 Bean Validation 注解
├── entity/      数据库表实体（仅限服务端内部使用，不直接返回前端）
├── enums/       工单、预约、领料、质检、结算、库存流水等状态枚举
├── mapper/      MyBatis-Plus Mapper 与自定义条件更新 SQL
├── security/    JWT 生成与校验、JwtAuthenticationFilter、RefreshTokenService、CurrentUser
├── service/     核心业务逻辑、数据归属隔离、状态机校验、事务与缓存/锁协调
├── vo/          响应视图对象（屏蔽密码字段，聚合车主/车牌/技师/上传人姓名）
└── websocket/   WebSocketConfig、JwtHandshakeInterceptor、NotificationWebSocketHandler
```

### 4.3 登录认证、权限校验与审计请求时序图

```mermaid
sequenceDiagram
    participant B as 浏览器
    participant A as AuthController
    participant R as Redis
    participant F as JwtAuthenticationFilter
    participant AOP as RateLimit / AuditLog 切面
    participant C as 业务 Controller
    participant S as Service 层
    participant D as SQLite 数据库

    B->>A: GET /api/auth/captcha
    A->>R: 写入验证码（无 Redis 降级内存）
    A-->>B: 返回 captchaId + SVG 图像

    B->>A: POST /api/auth/login（用户名/密码/验证码）
    A->>R: 校验并销毁一次性验证码、检查失败锁定
    A->>D: 查询用户、BCrypt 校验密码、检查启禁状态
    A-->>B: 返回 Access Token + Refresh Token + 当前角色权限

    B->>F: 业务请求 + Authorization: Bearer <AccessToken>
    F->>D: 校验 JWT 签名/过期时间，并实时读取角色权限与 token_version
    F->>AOP: 通过认证，进入切面
    AOP->>C: 通过限流校验
    C->>C: @PreAuthorize 强制校验操作权限（无权限返回 403）
    C->>S: 校验数据归属（防水平越权）、状态机与事务
    S->>D: 持久化业务数据与工单日志
    S->>R: 事务 afterCommit 后主动淘汰看板缓存
    AOP->>D: 写入 sys_audit_log 操作审计日志
    S-->>B: 返回统一格式 {code, message, data}
```

---

## 5. RBAC 权限设计

### 5.1 数据模型与生效机制

- **RBAC 五表**：`sys_user`、`sys_role`、`sys_permission`、`sys_user_role`、`sys_role_permission`，完整支持**一用户多角色**与多角色权限并集。
- **种子保护（`sys_seed`）**：角色默认权限仅在首次建库时按独立 `seed_key`（`rbac-v1`、`dashboard-v1`、`attachment-v1`、`verification-v1`）写入，管理员在运行期调整角色权限后重启后端不会被 `data.sql` 覆盖。
- **后端强制校验与实时生效**：
  - 过滤器 `backend/src/main/java/com/autorepair/security/JwtAuthenticationFilter.java` 在每次请求时依据 `userId` 从数据库重新加载用户启禁状态、`token_version` 及最新角色/权限集合；
  - 控制器方法统一使用 `@PreAuthorize("hasAuthority('...')")` / `hasAnyAuthority(...)` 强校验，无权限由 `GlobalExceptionHandler` 返回 **HTTP 403**；
  - 管理员修改角色权限后，对应角色用户**无需重启后端、下一次请求即时按新权限生效**；
  - 退出登录、禁用用户、修改密码均递增 `sys_user.token_version`，旧 Token 立即在服务端失效并返回 **HTTP 401**。
- **数据归属校验（防水平越权）**：位于 `VehicleService`、`AppointmentService`、`WorkOrderService`、`RequisitionService`、`QualityService`、`SettlementService`、`AiAssistantService` 等服务中，车主仅能读写本人车辆/预约/工单及调用本人数据的 AI 摘要，技师仅能操作分配给自己的工单，且正确处理 `ADMIN` 兼任其他业务角色时的多角色权限范围。

### 5.2 角色与完整「角色 × 权限」矩阵（7 角色 × 56 权限）

以下矩阵与 `backend/src/main/resources/data.sql` 初始授权完全一致（`✔` 表示默认授予）：

| 模块 | 权限编码 | 权限名称 | ADMIN | OWNER | ADVISOR | TECHNICIAN | PARTS_MANAGER | INSPECTOR | CASHIER |
|---|---|---|:---:|:---:|:---:|:---:|:---:|:---:|:---:|
| 用户管理 | `user:read` | 查看用户 | ✔ | | ✔ | | | | |
| 用户管理 | `user:create` | 创建用户 | ✔ | | | | | | |
| 用户管理 | `user:update` | 修改用户 | ✔ | | | | | | |
| 用户管理 | `user:delete` | 删除用户 | ✔ | | | | | | |
| 用户管理 | `user:assign-role` | 分配角色 | ✔ | | | | | | |
| 用户管理 | `user:status` | 启禁用户 | ✔ | | | | | | |
| 角色管理 | `role:read` | 查看角色权限 | ✔ | | | | | | |
| 角色管理 | `role:create` | 创建角色 | ✔ | | | | | | |
| 角色管理 | `role:update` | 修改角色 | ✔ | | | | | | |
| 角色管理 | `role:delete` | 删除角色 | ✔ | | | | | | |
| 角色管理 | `role:assign-permission` | 分配权限 | ✔ | | | | | | |
| 车辆管理 | `vehicle:read` | 查看车辆 | ✔ | ✔ | ✔ | ✔ | ✔ | ✔ | ✔ |
| 车辆管理 | `vehicle:create` | 登记车辆 | ✔ | ✔ | ✔ | | | | |
| 车辆管理 | `vehicle:update` | 修改车辆 | ✔ | ✔ | ✔ | | | | |
| 车辆管理 | `vehicle:delete` | 删除车辆 | ✔ | ✔ | ✔ | | | | |
| 预约管理 | `appointment:read` | 查看预约 | ✔ | ✔ | ✔ | ✔ | | | |
| 预约管理 | `appointment:create` | 创建预约 | ✔ | ✔ | | | | | |
| 预约管理 | `appointment:update` | 修改预约 | ✔ | ✔ | | | | | |
| 预约管理 | `appointment:delete` | 删除预约 | ✔ | ✔ | | | | | |
| 预约管理 | `appointment:accept` | 受理预约 | ✔ | | ✔ | | | | |
| 预约管理 | `appointment:reject` | 驳回预约 | ✔ | | ✔ | | | | |
| 预约管理 | `appointment:convert` | 预约转工单 | ✔ | | ✔ | | | | |
| 到店核销 | `verification:issue` | 生成核销码 | ✔ | ✔ | ✔ | | | | |
| 到店核销 | `verification:consume` | 核销预约 | ✔ | | ✔ | | | | |
| 维修工单 | `work-order:read` | 查看工单 | ✔ | ✔ | ✔ | ✔ | ✔ | ✔ | ✔ |
| 维修工单 | `work-order:create` | 创建工单 | ✔ | | ✔ | | | | |
| 维修工单 | `work-order:update` | 修改工单 | ✔ | | ✔ | | | | |
| 维修工单 | `work-order:delete` | 删除工单 | ✔ | | ✔ | | | | |
| 维修工单 | `work-order:reception` | 确认接车 | ✔ | | ✔ | | | | |
| 维修工单 | `work-order:quote` | 提交报价 | ✔ | | ✔ | | | | |
| 维修工单 | `work-order:assign` | 指派技师 | ✔ | | ✔ | | | | |
| 维修工单 | `work-order:confirm-quote` | 确认报价 | ✔ | ✔ | | | | | |
| 维修工单 | `work-order:reject-quote` | 驳回报价 | ✔ | ✔ | | | | | |
| 维修工单 | `work-order:repair` | 执行维修 | ✔ | | | ✔ | | | |
| 维修工单 | `work-order:submit-quality` | 提交质检 | ✔ | | | ✔ | | | |
| 维修工单 | `work-order:deliver` | 确认交车 | ✔ | | ✔ | | | | |
| 维修工单 | `work-order:attachment` | 管理工单附件 | ✔ | | ✔ | ✔ | | | |
| 维修工单 | `work-order-log:read` | 查看流转记录 | ✔ | ✔ | ✔ | ✔ | ✔ | ✔ | ✔ |
| 配件库存 | `part:read` | 查看配件 | ✔ | | ✔ | ✔ | ✔ | | |
| 配件库存 | `part:create` | 创建配件 | ✔ | | | | ✔ | | |
| 配件库存 | `part:update` | 修改配件 | ✔ | | | | ✔ | | |
| 配件库存 | `part:delete` | 删除配件 | ✔ | | | | ✔ | | |
| 配件库存 | `part:stock-in` | 配件入库 | ✔ | | | | ✔ | | |
| 配件库存 | `inventory:read` | 查看库存流水 | ✔ | | | | ✔ | | |
| 领料退料 | `requisition:read` | 查看领料 | ✔ | ✔ | ✔ | ✔ | ✔ | ✔ | ✔ |
| 领料退料 | `requisition:create` | 申请领料 | ✔ | | | ✔ | | | |
| 领料退料 | `requisition:cancel` | 取消领料 | ✔ | | | ✔ | | | |
| 领料退料 | `requisition:issue` | 确认发料 | ✔ | | | | ✔ | | |
| 领料退料 | `requisition:return` | 配件退料 | ✔ | | | | ✔ | | |
| 质检管理 | `quality:read` | 查看质检 | ✔ | ✔ | ✔ | ✔ | | ✔ | ✔ |
| 质检管理 | `quality:create` | 执行质检 | ✔ | | | | | ✔ | |
| 结算收款 | `settlement:read` | 查看结算 | ✔ | ✔ | ✔ | | | | ✔ |
| 结算收款 | `settlement:create` | 生成结算 | ✔ | | | | | | ✔ |
| 结算收款 | `settlement:pay` | 确认收款 | ✔ | | | | | | ✔ |
| 运营看板 | `dashboard:read` | 查看运营看板 | ✔ | | ✔ | | ✔ | | ✔ |
| 系统审计 | `audit-log:read` | 查看审计日志 | ✔ | | | | | | |
| **合计** | **56 项权限** | | **56** | **16** | **26** | **12** | **13** | **6** | **9** |

---

## 6. 数据库设计

完整建表脚本与演示种子脚本位于 `backend/src/main/resources/schema.sql` 和 `backend/src/main/resources/data.sql`，共 **21 张表**（含 RBAC 5 张、种子与审计 2 张、核心业务 11 张、外部对接扩展 3 张）。金额统一以“分”（`INTEGER` / `Long`）存储避免浮点误差，业务表均包含 `created_at` / `updated_at` 并统一采用本地时间（`Asia/Shanghai`）。

### 6.1 ER 图

```mermaid
erDiagram
    SYS_USER ||--o{ SYS_USER_ROLE : has
    SYS_ROLE ||--o{ SYS_USER_ROLE : assigned
    SYS_ROLE ||--o{ SYS_ROLE_PERMISSION : grants
    SYS_PERMISSION ||--o{ SYS_ROLE_PERMISSION : includes
    SYS_USER ||--o{ VEHICLE : owns
    VEHICLE ||--o{ APPOINTMENT : booked
    APPOINTMENT ||--o{ VERIFICATION_CODE : issues
    APPOINTMENT ||--o| REPAIR_ORDER : converts
    VEHICLE ||--o{ REPAIR_ORDER : repaired
    REPAIR_ORDER ||--o{ REPAIR_ITEM : quotes
    REPAIR_ORDER ||--o{ MATERIAL_REQUISITION : requests
    MATERIAL_REQUISITION ||--o{ MATERIAL_REQUISITION_ITEM : contains
    PART ||--o{ MATERIAL_REQUISITION_ITEM : used
    PART ||--o{ INVENTORY_TRANSACTION : tracks
    REPAIR_ORDER ||--o{ QUALITY_INSPECTION : inspects
    REPAIR_ORDER ||--o| SETTLEMENT : settles
    REPAIR_ORDER ||--o{ WORK_ORDER_LOG : traces
    REPAIR_ORDER ||--o{ WORK_ORDER_ATTACHMENT : attaches
    SYS_USER ||--o{ SYS_AUDIT_LOG : triggers
```

### 6.2 数据表清单（共 21 张）

| 分类 | 表名 | 用途说明 |
|---|---|---|
| RBAC | `sys_user` | 用户账号、BCrypt 密码哈希、姓名、电话、启禁、`token_version`、软删除标记 |
| RBAC | `sys_role` | 角色编码、名称与描述 |
| RBAC | `sys_permission` | 细分到接口操作级别的权限编码与说明（56 项） |
| RBAC | `sys_user_role` | 用户与角色多对多关联表 |
| RBAC | `sys_role_permission` | 角色与权限多对多关联表 |
| 系统支撑 | `sys_seed` | 种子数据初始化标记，防止重启覆盖管理员对权限的在线修改 |
| 系统支撑 | `sys_audit_log` | AOP 切面自动记录的关键操作审计日志（操作人、模块、动作、URI、IP、耗时、成败） |
| 维保核心 | `vehicle` | 车主车辆档案（车牌、VIN、品牌车型、年份、里程） |
| 维保核心 | `appointment` | 车主预约单及受理/驳回/取消/转单状态 |
| 维保核心 | `repair_order` | 维修工单主表、状态机当前状态、检测结论、报价与实际金额、乐观锁版本 |
| 维保核心 | `repair_item` | 检测后确认的维修项目与工时报价明细 |
| 维保核心 | `work_order_log` | 工单每次状态跃迁与技师维修日志（不可跳过状态） |
| 配件库存 | `part` | 配件档案、售价、当前库存、安全库存阈值与乐观锁版本 |
| 配件库存 | `material_requisition` | 技师领料申请单（待发 / 已发 / 已取消） |
| 配件库存 | `material_requisition_item` | 领料单明细（申请数、实发数、退料数、锁价） |
| 配件库存 | `inventory_transaction` | 入库、发料、退料的前后库存变化不可变流水 |
| 质检结算 | `quality_inspection` | 质检结果（通过 / 驳回返工）与质检备注 |
| 质检结算 | `settlement` | 工时费、净配件费（实发减退料）、总金额、收款状态与支付方式 |
| 外部对接 | `work_order_attachment` | 关联 MinIO 对象键的工单故障/质检图片与 PDF 附件元数据 |
| 外部对接 | `verification_code` | 预约到店核销凭证（唯一核销码、有效期、核销人及核销时间） |
| 外部对接 | `notification_mail` | 预约待受理/已受理/已驳回邮件通知台账（记录发送状态与降级信息） |

---

## 7. 功能清单

- **认证与个人安全**：图形验证码、用户注册（唯一性 + 密码复杂度校验，默认分配最低权限 `OWNER`）、BCrypt 密码哈希、登录失败锁定、Access/Refresh 双令牌无感轮换、个人资料与密码修改、服务端退出强制失效（401）。
- **RBAC 与系统审计**：用户 CRUD / 启禁 / 分配多角色、角色 CRUD / 动态分配 56 项权限并即时生效、AOP 操作审计日志分页与多条件筛选、`@RateLimit` 关键接口限流。
- **车主**：车辆 CRUD 与维保履历追溯、在线预约（支持 AI 故障智能预检）、出示预约核销二维码、确认或驳回报价、查看本人名下工单/附件/质检/结算与实时通知。
- **服务顾问**：预约受理/驳回（触发邮件台账与 WebSocket 通知）、扫码或输码核销预约、预约转工单/现场建单、接车、提交检测与报价、指派技师、上传工单附件、交车、查看运营看板与 AI 工单摘要。
- **维修技师**：查看分配给自己的工单、登记维修日志、申请/取消领料、上传施工/质检前附件、提交质检。
- **配件管理员**：配件 CRUD、配件入库、领料单发料（分布式锁 + 事务防超卖与重复发料）、配件部分/全部退料、库存流水追溯与低库存预警看板。
- **质检员**：查看待质检工单、执行质检通过或驳回（驳回自动退回 `REPAIRING` 返工并实时推送）。
- **结算员**：按实际工时与净领料（发料减退料）自动汇总生成结算单（分布式锁防重复结算/收款）、确认收款、查看营收看板。
- **前端与体验**：REVLINE 风格官网 + 工作台、中英双语切换（默认英文）、24 个独立配图分栏表单、WebSocket 站内实时通知中心、键盘可访问与焦点管理。

---

## 8. 接口文档

后端启动后自动暴露完整在线接口文档：

- **Swagger UI**：<http://localhost:8080/swagger-ui.html>（若通过 Docker 修改了 `BACKEND_PORT`，请替换为实际端口）
- **OpenAPI 3 JSON**：<http://localhost:8080/v3/api-docs>

全部 18 个 REST 控制器与 WebSocket 端点一览：

| 路由前缀 | 控制器 / 处理器 | 主要能力 |
|---|---|---|
| `/api/auth` | `AuthController` | 图形验证码、注册、登录、双令牌刷新、退出登录、当前用户与权限查询 |
| `/api/profile` | `ProfileController` | 当前用户个人资料查询/更新、校验旧密码修改密码 |
| `/api/users` | `UserController` | 用户分页检索、CRUD、启禁、分配多角色 |
| `/api/roles` | `RoleController` | 角色 CRUD、动态分配权限 |
| `/api/permissions` | `PermissionController` | 全量 56 项权限字典查询 |
| `/api/vehicles` | `VehicleController` | 车辆 CRUD 与单车历史维保履历追溯 |
| `/api/appointments` | `AppointmentController` | 预约创建/修改/取消、受理/驳回、预约转工单 |
| `/api/appointments/{id}/verification-code`、`/api/verifications/consume` | `VerificationController` | 生成预约到店核销二维码（Base64 PNG）、扫码/输码核销 |
| `/api/work-orders` | `WorkOrderController` | 工单分页筛选、现场建单、接车、检测报价、确认/驳回报价、指派技师、维修日志、提交质检、交车、状态流转日志 |
| `/api/work-orders/{orderId}/attachments` | `AttachmentController` | MinIO 工单附件上传、预签名预览 URL 获取、删除 |
| `/api/parts` | `PartController` | 配件 CRUD、配件入库 |
| `/api/inventory-transactions` | `InventoryController` | 配件入库/发料/退料库存流水查询 |
| `/api/requisitions` | `RequisitionController` | 领料单申请、取消、确认发料、部分/全部退料 |
| `/api/quality-inspections` | `QualityController` | 质检记录查询、质检通过/驳回返工 |
| `/api/settlements` | `SettlementController` | 结算单查询、按净配件+工时生成结算、确认收款 |
| `/api/dashboard` | `DashboardController` | 门店运营看板统计（状态分布、营收、低库存预警、技师工作量） |
| `/api/audit-logs` | `AuditLogController` | 系统操作审计日志分页筛选 |
| `/api/ai` | `AiAssistantController` | `POST /precheck` 故障智能预检、`GET /work-orders/{orderId}/summary` 工单智能摘要 |
| `/ws/notifications` | `WebSocketConfig` | 带 JWT 握手鉴权的 WebSocket 实时推送通道 |

---

## 9. 本地运行步骤（15 分钟内可复现）

### 方式一：Docker Compose 一键全栈启动（推荐，含前端 + 后端 + SQLite + Redis + MinIO）

适合一键体验全部功能与附加分模块（仅需本机安装 Docker / OrbStack）：

1. 在项目根目录复制环境变量模板并填写本地密码（切勿提交 `.env`）：

```bash
cp .env.example .env
```

编辑 `.env`，至少将以下三项替换为自定义本地值：
- `JWT_SECRET`（至少 32 字节随机字符串）
- `MINIO_ROOT_USER`、`MINIO_ROOT_PASSWORD`（至少 8 位）
- *(可选)* 如需启用真实大模型 AI 预检与摘要，设置 `AI_ENABLED=true` 并填入 `AI_API_KEY`（默认适配 DeepSeek `https://api.deepseek.com/v1` / `deepseek-chat`）；**不配置也会自动降级为内置规则引擎，不影响系统启动与演示**。
- *(可选)* 若部署到公网服务器而非本机演示，请将 `MINIO_PUBLIC_ENDPOINT` 改为浏览器可达的公网 MinIO 地址。

2. 一键构建并启动 4 个容器：

```bash
docker compose up -d --build
# 若 macOS 或代理环境下 BuildKit 报错，可改用：
# COMPOSE_BAKE=false docker compose up -d --build
```

3. 访问地址：
- **前端工作台**：<http://localhost:8088>
- **后端 Swagger UI**：<http://localhost:8080/swagger-ui.html>（若 `.env` 改了 `BACKEND_PORT` 请用对应端口）
- **MinIO 控制台**：<http://localhost:9001>

停止与清理数据卷：`docker compose down -v`。

---

### 方式二：本地源码直跑（无需 Docker、Redis 或 MinIO）

适合无容器环境快速启动评审（Redis / MinIO / SMTP / LLM 未开启时均自动降级，核心与测试不受影响）：

#### 环境要求
- JDK 17（`java -version`）
- Node.js 22+ 与 npm（`node -v`）
- 操作系统：macOS / Linux / Windows 均可

#### 1) 启动后端（端口 `8080`）

**macOS / Linux：**

```bash
cd backend
export JWT_SECRET="replace-with-a-local-random-secret-at-least-32-bytes"
./mvnw spring-boot:run
```

**Windows (PowerShell)：**

```powershell
cd backend
$env:JWT_SECRET = "replace-with-a-local-random-secret-at-least-32-bytes"
.\mvnw.cmd spring-boot:run
```

首次启动会自动创建 `backend/data/autorepair.db` 并执行 `schema.sql` 与 `data.sql` 初始化 21 张表和演示数据。

> **中文路径提示（Windows）**：若项目位于含中文字符的路径下，`spring-boot:run` 在部分 Windows 环境可能触发 Spring Boot Maven 插件的类加载问题，可改用打包后直接运行 jar：
> ```powershell
> .\mvnw.cmd -DskipTests package
> java -jar target\auto-repair-backend-1.0.0.jar
> ```

#### 2) 启动前端（端口 `5173`）

另开终端，在项目根目录执行：

```bash
cd frontend
npm ci
npm run dev
```

打开 <http://localhost:5173>，Vite 已配置将 `/api` 与 `/ws` 代理到 `http://localhost:8080`。

---

## 10. 演示账号与推荐验证动线

以下均为 `data.sql` 中预置的课程演示账号（密码经 BCrypt 哈希存储，非生产数据）：

| 角色代码 | 角色名称 | 用户名 | 密码 |
|---|---|---|---|
| `ADMIN` | 系统管理员 | `admin` | `Admin123` |
| `OWNER` | 车主 | `owner` | `Owner123` |
| `ADVISOR` | 服务顾问 | `advisor` | `Advisor123` |
| `TECHNICIAN` | 维修技师 | `technician` | `Tech123` |
| `PARTS_MANAGER` | 配件管理员 | `parts` | `Parts123` |
| `INSPECTOR` | 质检员 | `inspector` | `Quality123` |
| `CASHIER` | 结算员 | `cashier` | `Cashier123` |

**推荐现场演示动线**：
1. **核心全流程**：车主预约（体验 AI 故障预检）→ 出示核销二维码 → 服务顾问受理并扫码核销转工单 → 接车 + 上传附件 + 报价 + 指派技师 → 车主确认报价（可演示驳回重报）→ 技师登记维修日志 + 申请领料 → 配件管理员发料（可演示部分退料）→ 技师提交质检 → 质检员通过（可演示驳回返工）→ 结算员按净配件生成结算并收款 → 服务顾问交车。
2. **安全与权限现场验证**：管理员在「角色管理」移除某角色权限立即生效；`curl` / Postman 直接用车主 Token 请求 `/api/users` 验证 **403**；退出登录后复用旧 Token 请求 `/api/auth/me` 验证 **401**；修改 ID 越权访问他人车辆/工单验证拦截；重复发料或非法跳过工单状态验证后端拒绝。

---

## 11. 测试与覆盖率说明

### 11.1 一条命令运行全部后端测试与覆盖率报告

```bash
# macOS / Linux
cd backend && ./mvnw test

# Windows (PowerShell)
cd backend; .\mvnw.cmd test
```

- **Surefire 报告**：`backend/target/surefire-reports/`
- **JaCoCo HTML 报告**：`backend/target/site/jacoco/index.html`（JaCoCo 执行文件写入系统临时目录，避免中文路径编码问题）

### 11.2 最新实测结果（2026-12-16，JDK 17 / Spring Boot 3.3.5）

- **后端测试总数**：**29 个测试类、98 个有效测试用例全部通过（失败 0、错误 0、跳过 0）**，全部包含明确断言，无空测或禁用测试。
- **JaCoCo 覆盖率统计**（共分析 105 个类）：

| 包名 | 行覆盖（Covered / Total） | 行覆盖率 | 指令覆盖率 | 分支覆盖率 |
|---|---:|---:|---:|---:|
| **`com.autorepair.service`** | **1,718 / 1,947** | **88.24%** | 88.73% | 67.11% |
| `com.autorepair.controller` | 81 / 91 | 89.01% | 90.43% | — |
| `com.autorepair.security` | 127 / 138 | 92.03% | 94.76% | 68.52% |
| `com.autorepair.aspect` | 79 / 83 | 95.18% | 93.52% | 70.00% |
| `com.autorepair.websocket` | 29 / 34 | 85.29% | 86.92% | 40.00% |
| `com.autorepair.config` | 50 / 61 | 81.97% | 89.63% | 0.00% |
| `com.autorepair.common` | 31 / 44 | 70.45% | 71.29% | — |
| `com.autorepair.vo` / `enums` | 87 / 87 | 100.00% | 100.00% | — |
| **项目总计（Total）** | **2,203 / 2,500** | **88.12%** | **89.19%** | **66.29%** |

> Service 层行覆盖率 **88.24%**，远超任务书要求的 **≥ 60%** 指标。

![JaCoCo 测试覆盖率报告](docs/coverage.png)

### 11.3 后端测试用例清单（29 类 / 98 例）

| 类型 | 测试类 | 用例数 | 核心覆盖场景 |
|---|---|---:|---|
| 集成测试 | `AuthAndSecurityIntegrationTest` | 10 | 注册（含重复用户名与密码强度）、登录成功/统一失败提示、退出后旧 Token 返回 401、403 无权限、400 非法 JSON、404 未知接口 |
| 集成测试 | `ProfileAndSecurityIntegrationTest` | 7 | 个人资料更新、修改密码后旧 Token 失效、Access/Refresh 双令牌轮换、登录失败锁定、接口限流 |
| 集成测试 | `UserAndRoleIntegrationTest` | 7 | 用户 CRUD/启禁/多角色分配、角色 CRUD/权限分配与不重启实时生效 |
| 集成测试 | `VehicleAndAppointmentIntegrationTest` | 6 | 车辆与预约 CRUD、分页搜索、车主水平越权拦截、预约受理/驳回/取消 |
| 集成测试 | `RepairBusinessWorkflowIntegrationTest` | 5 | 完整工单闭环、报价驳回重报、质检驳回返工、部分退料净配件结算、重复发料拦截与非法状态跳转拒绝 |
| 集成测试 | `WorkOrderManagementIntegrationTest` | 5 | 现场建单、更新、删除边界、状态校验与多角色数据范围 |
| 集成测试 | `VerificationIntegrationTest` | 5 | 预约核销二维码生成、扫码核销、重复/失效码拦截与越权检查 |
| 集成测试 | `PartAndInventoryIntegrationTest` | 4 | 配件 CRUD、入库流水、库存不足回滚、被引配件删除外键冲突 409 |
| 集成测试 | `AuditLogIntegrationTest` | 2 | `@AuditLog` 落库与按模块/操作人分页筛选、非管理员 403 |
| 集成测试 | `DashboardIntegrationTest` | 2 | 运营看板统计接口权限校验与数据聚合 |
| 集成测试 | `MailNotificationIntegrationTest` | 2 | 预约事件触发邮件台账写入与开关降级 |
| 集成测试 | `SeedDataPersistenceTest` | 2 | 重启保护已修改权限不被覆盖、种子本地时间戳校验 |
| 集成测试 | `RedisLockServiceTest` | 2 | 分布式锁加锁/互斥与无 Redis 降级行为 |
| 集成测试 | `AiAssistantIntegrationTest` | 1 | AI 预检与工单摘要接口鉴权及车主跨车越权拦截（403） |
| 集成测试 | `CaptchaIntegrationTest` | 1 | 登录图形验证码获取与一次性校验 |
| 集成测试 | `VehicleHistoryAndEnrichmentIntegrationTest` | 1 | 单车维保履历追溯与列表/详情 VO 姓名车牌聚合 |
| 集成测试 | `WebSocketIntegrationTest` | 1 | 无效 JWT 握手拒绝、有效 JWT 建连并接收业务流转推送 |
| 单元测试 | `WorkOrderAttachmentServiceTest` | 8 | 工单附件上传校验、预签名预览、删除权限与上传人姓名回填 |
| 单元测试 | `FileStorageServiceTest` | 4 | MinIO 桶初始化、上传、离线公网 Endpoint 预签名与关闭降级 |
| 单元测试 | `MailNotificationServiceTest` | 4 | 邮件发送成功、SMTP 异常捕获与 `MAIL_ENABLED=false` 降级 |
| 单元测试 | `AiAssistantServiceTest` | 3 | LLM 响应解析、超时/关闭降级为规则引擎与权限隔离 |
| 单元测试 | `AuditLogAspectTest` | 3 | 审计切面成功/异常捕获、耗时记录与客户端 IP 提取 |
| 单元测试 | `ReferenceLookupServiceTest` | 3 | 批量关联查询、空集合短路与附件上传人回填 |
| 单元测试 | `CaptchaServiceTest` | 2 | SVG 验证码生成与一次性核销防重放 |
| 单元测试 | `DashboardCacheServiceTest` | 2 | 看板缓存读写与事务提交后主动淘汰（`afterCommit`） |
| 单元测试 | `LoginAttemptServiceTest` | 2 | 登录失败计数、达到阈值锁定与成功后清零 |
| 单元测试 | `RefreshTokenServiceTest` | 2 | Refresh Token 签发、轮换与旧令牌吊销 |
| 单元测试 | `RateLimitServiceTest` | 1 | 时间窗口限流计数与超限拒绝 |
| 单元测试 | `RealtimeNotificationServiceTest` | 1 | 按目标用户分发 WebSocket 实时事件消息 |

### 11.4 前端构建与 Playwright E2E 端到端测试

```bash
cd frontend
npm run build        # 生产构建校验
npm run test:e2e     # 自动拉起隔离后端并运行全部 27 个 Playwright 真实浏览器 E2E 用例
```

6 个 E2E 套件（共 **27 个用例**，在最新代码上全部通过）：
- `repair-flow.spec.js`：7 角色完整登录 → 预约/核销 → 接车报价 → 领料发料 → 质检结算 → 交车 + WebSocket + AI 闭环
- `forms.spec.js`：24 个独立场景分栏表单素材加载、桌面/移动无溢出、减少动态偏好、文案与焦点行为回归
- `site.spec.js`：官网首屏、流程区动效、内联登录/注册与语言切换
- `workspace.spec.js`：工作台 7 角色看板、列表与操作权限可见性
- `navigation.spec.js`：键盘焦点、跳转主内容、无障碍属性与路由守卫
- `media.spec.js`：本地媒体资源加载完整性与尺寸校验

---

## 12. 附加分申请

本项目按任务书第六节要求，**实质性落地了以下 8 项附加分**（合计上限 +10 分；**未申报「架构升级 +2」**，保持清晰 MVC 分层，不虚报未做内容）：

| 编号 | 附加项 | 做了什么 | 核心代码位置 | 如何验证 |
|---|---|---|---|---|
| 1 | **WebSocket 实时更新（+2）** | 实现 `/ws/notifications` 通道，握手阶段通过 JWT 拦截器强鉴权；预约受理/驳回、提交报价、确认/驳回报价、发料、质检结果与交车等节点实时向目标角色用户推送通知，前端消息中心即时弹窗并自动刷新列表/看板 | `backend/src/main/java/com/autorepair/websocket/`、`service/RealtimeNotificationService.java`、`frontend/src/utils/realtime.js` | 双浏览器分别登录顾问与车主账号，顾问提交报价后车主无需刷新即收到推送；运行 `WebSocketIntegrationTest` |
| 2 | **对接外部系统或设备（+0.5~+1.5）** | ① **MinIO 对象存储**：工单故障/质检图片与 PDF 上传、独立离线预签名 URL 预览与删除；<br>② **ZXing 二维码核销**：为预约生成唯一核销码与 Base64 二维码，顾问扫码/输码到店核销；<br>③ **SMTP 邮件提醒**：预约待受理/已受理/已驳回自动发信并落库 `notification_mail` 台账，支持开关降级 | `config/MinioConfig.java`、`service/FileStorageService.java`、`controller/AttachmentController.java`、`service/VerificationCodeService.java`、`controller/VerificationController.java`、`service/MailNotificationService.java` | Docker 启动后在工单详情上传图片并预览；车主端展示预约二维码，顾问端输入核销码核销；运行 `FileStorageServiceTest`、`VerificationIntegrationTest`、`MailNotificationIntegrationTest` |
| 3 | **自动化测试进阶（+0.5~+1）** | ① **Playwright 真实浏览器 E2E**：6 个套件共 27 个用例覆盖 7 角色完整业务流、WebSocket、AI、24 场景表单与无障碍；<br>② **GitHub Actions CI**：PR 与推送 `main` 自动执行 JDK 17 后端测试（98 例）与 Node 22 前端构建 | `frontend/e2e/`、`frontend/playwright.config.mjs`、`.github/workflows/ci.yml` | 本地执行 `cd frontend && npm run test:e2e`；查看 GitHub Actions 绿灯运行记录 |
| 4 | **AI 集成（+0.5~+1）** | 接入 OpenAI 兼容大模型 API（已实测 DeepSeek `deepseek-chat`），实现「故障智能预检与检测项目推荐」与「工单维修及费用智能摘要」；**全部由后端发起调用**，摘要接口严格复用工单归属权限（车主请求他人车/工单返回 403），无 API Key 或超时自动降级规则引擎 | `controller/AiAssistantController.java`、`service/AiAssistantService.java`、`frontend/src/views/AppointmentsView.vue`、`WorkOrderDetailView.vue` | 配置 `AI_ENABLED=true` 与 `AI_API_KEY` 后在预约页点击 AI 预检、在工单详情生成摘要；运行 `AiAssistantIntegrationTest` 与 `AiAssistantServiceTest` |
| 5 | **安全增强（+0.5~+1）** | 落地 5 项进阶安全机制：Redis 一次性 SVG 图形验证码、连续登录失败账号锁定、`@RateLimit` 注解式 AOP 接口限流、Access/Refresh 双令牌轮换吊销、`@AuditLog` AOP 操作审计日志与后台筛选查询页 | `aspect/AuditLogAspect.java`、`aspect/RateLimitAspect.java`、`security/RefreshTokenService.java`、`service/CaptchaService.java`、`service/LoginAttemptService.java`、`controller/AuditLogController.java` | 登录页体验验证码、连续输错密码触发锁定、管理员查看「审计日志」页；运行 `ProfileAndSecurityIntegrationTest`、`AuditLogIntegrationTest`、`CaptchaIntegrationTest` |
| 6 | **无障碍访问（+0.5）** | 提供“跳至主内容”链接、全站键盘 Tab/Enter/Esc 导航与弹窗焦点陷阱、克制可见键盘焦线、语义化 `<label>` / `aria-*` / 图片 `alt`、高对比度深色配色与 `prefers-reduced-motion` 动效降级 | `frontend/src/App.vue`、`components/AppModal.vue`、`styles.css`、`workspace/forms.css`、`frontend/e2e/navigation.spec.js`、`forms.spec.js` | 仅用键盘 Tab/Enter/Esc 完成登录、打开弹窗与核心操作；运行 `navigation.spec.js` 与 `forms.spec.js` |
| 7 | **一键容器化部署（+0.5）** | 提供多阶段构建前后端 Dockerfile 与根级 `docker-compose.yml`，一条命令拉起 Nginx 前端、JRE 17 后端、SQLite 持久化卷、Redis 7 与 MinIO 对象存储（带健康检查与本地时区） | `docker-compose.yml`、`backend/Dockerfile`、`frontend/Dockerfile`、`frontend/nginx.conf`、`.env.example` | 复制 `.env.example` 为 `.env` 后执行 `docker compose up -d --build`，访问 `http://localhost:8088` 验证全链路 |
| 8 | **高级中间件实质使用（+0.5）** | Redis 实质性承担 3 类核心场景：① 图形验证码存储与一次性销毁；② 运营看板热点数据缓存（TTL + 业务事务 `afterCommit` 写后主动淘汰）；③ 发料与结算收款分布式锁防并发重入；且内置无 Redis 自动降级 | `config/RedisConfig.java`、`service/DashboardCacheService.java`、`service/RedisLockService.java`、`service/CaptchaService.java` | Docker 环境开启 Redis 后观察发料/预约变更即时刷新看板；运行 `DashboardCacheServiceTest` 与 `RedisLockServiceTest` |

---

## 13. 第三方代码与开源依赖声明

- **后端开源依赖**：Spring Boot、Spring Security、Spring WebSocket、Spring AOP、Spring Data Redis、Spring Mail、MyBatis-Plus、SQLite JDBC、JJWT、SpringDoc OpenAPI、MinIO Java SDK、Google ZXing、Lombok、JUnit 5、JaCoCo、Apache Maven Wrapper（脚本由官方插件生成）。
- **前端开源依赖与字体许可**：Vue 3、Vue Router、vue-i18n、GSAP、Vite、Playwright；本地字体许可文件存放于 `frontend/public/fonts/Nunito-OFL.txt`、`frontend/public/licenses/barlow-condensed.txt`、`frontend/public/licenses/manrope.txt`。
- 未复制或基于任何现成全栈后台脚手架进行二次修改，所有业务实体、RBAC 规则、状态机及界面代码均为本组项目独立编写。

---

## 14. AI 使用说明与核心 Prompt

开发全过程使用了 AI 编程助手（包括 TraeCode、Codex、Antigravity）辅助进行方案设计、代码编写、测试用例补充、UI 视觉改版及排查联调；所有核心代码均经过两位成员的真实 Pull Request Review、后端 98 个自动化测试、27 个 Playwright E2E 测试及 Docker 全栈实测验证。

完整时间线、核心 Prompt 原文、对应代码文件及实际验证修正记录详见 **[docs/prompts.md](docs/prompts.md)**。

---

## 15. 已知边界与运行说明

1. **外部服务降级边界**：未配置 `AI_API_KEY` 时 AI 预检与摘要自动降级为内置规则引擎；未配置 `MAIL_ENABLED=true` 时邮件仅落库通知台账；本地源码直跑未启动 Redis / MinIO 时核心业务与 98 个后端测试均正常运行。
2. **服务器公网部署注意**：`docker-compose.yml` 中 `MINIO_PUBLIC_ENDPOINT` 默认面向本地演示（`http://localhost:9000`），且 MinIO 容器当前以 `user: "0:0"` 运行以兼容本地空卷权限；若迁移至公网生产服务器，需显式配置公网 Endpoint 并将 MinIO 数据卷初始化为非 root 权限运行。
3. **CI 提示说明**：GitHub Actions 当前引用的 `actions/checkout@v4`、`actions/setup-java@v4`、`actions/setup-node@v4` 在 runner 上有 3 条上游版本弃用提示，不影响构建与测试全绿通过。
