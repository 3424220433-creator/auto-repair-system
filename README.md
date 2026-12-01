# 汽车维修工单与配件管理系统

面向汽车维修门店的前后端分离课程项目，打通车主预约/送修、服务顾问接车检测报价、客户确认、技师维修、配件领料、质检、结算和交车流程。

## 1. 项目简介

门店目前用纸质工单记录维修过程，常见问题是工单丢失后查不到维修历史、配件领用和库存对不上、车主无法确认报价和进度。本项目把预约、接车、报价、维修、领料、质检、结算放在同一条工单上，并为每次状态变化和库存变化保留日志。系统按 7 个角色划分操作权限：系统管理员、车主、服务顾问、维修技师、配件管理员、质检员、结算员。

## 2. 团队与分工

本项目为 2 人组。下表是后续完善阶段的计划分工，最终贡献比例按 Git 提交统计校准，提交前必须与提交记录一致。

| 姓名 | 学号 | 负责模块 | 主要文件/目录 | 贡献比例 |
|---|---|---|---|---|
| 苏培恒 | 待补 | 认证与 RBAC、工单状态机、结算与交车、测试与文档 | `backend/src/main/java/com/autorepair/service/AuthService.java`、`WorkOrderService.java`、`SettlementService.java`、`backend/src/test/`、`README.md`、`docs/` | 55%（目标） |
| 搭档（姓名待补） | 待补 | 车辆与预约、配件与库存、质检、前端联调 | `backend/src/main/java/com/autorepair/service/VehicleService.java`、`AppointmentService.java`、`PartService.java`、`RequisitionService.java`、`QualityService.java`、`frontend/src/views/` | 45%（目标） |

搭档需要实际完成后端业务代码和单元测试提交；只做前端或文档不满足任务书对 2 人组的要求。最终贡献比例以 `git shortlog -sn` 和 PR 记录为准。

## 3. 技术栈

| 层次 | 技术及版本 |
|---|---|
| JDK | 17（Spring Boot 3.x 最低要求）；本次真实验证使用 JDK 17.0.21 |
| 后端 | Spring Boot 3.3.5、Spring Security 6.3.x |
| 数据访问 | MyBatis-Plus 3.5.7 |
| 数据库 | SQLite，SQLite JDBC 3.45.3.0，运行时使用文件持久化 |
| 认证 | JWT（JJWT 0.11.5）+ BCrypt + token_version |
| 接口文档 | SpringDoc OpenAPI 2.6.0 |
| 前端 | Vue 3 + Vue Router + Vite，准确依赖版本见 `frontend/package.json` |
| Node.js | 本次真实验证使用 Node.js 26.13.1、npm 11.20.0 |
| 构建 | Maven 3.9.16（本次验证）；项目内提供 Maven Wrapper 3.9.9 |
| 测试 | JUnit 5、MockMvc、Spring Security Test、JaCoCo 0.8.11 |

未使用若依、JeecgBoot、Pig 等全栈后台脚手架。

## 4. 系统架构

```mermaid
flowchart LR
    Browser[浏览器] --> Vue[Vue 3 前端]
    Vue -->|JSON + Bearer JWT| Filter[JWT 认证过滤器]
    Filter --> Controller[Controller 接口层]
    Controller --> Service[Service 业务层]
    Service --> Mapper[Mapper 数据访问层]
    Mapper --> SQLite[(SQLite 文件数据库)]
    Filter --> RBAC[(用户/角色/权限)]
    Service --> Log[工单状态日志]
    Service --> Inventory[库存流水]
```

后端包结构：

```text
controller/  参数接收、权限注解、统一响应
service/     认证、归属校验、状态流转、事务和库存一致性
mapper/      SQL 与数据库访问
entity/      数据库实体，仅用于服务端内部
dto/         请求对象与 Bean Validation
vo/          响应对象，不包含密码
security/    JWT、当前用户、权限加载
config/      Security、MyBatis-Plus、OpenAPI、审计字段配置
```

认证与权限请求时序：

```mermaid
sequenceDiagram
    participant B as 浏览器
    participant A as AuthController
    participant S as AuthService
    participant F as JwtAuthenticationFilter
    participant D as 数据库
    participant C as 业务Controller
    B->>A: POST /api/auth/login
    A->>S: 用户名和密码
    S->>D: 查询用户、角色、权限
    S->>S: BCrypt 校验
    S-->>B: 有过期时间的 JWT + 当前用户权限
    B->>F: 业务请求 + Bearer Token
    F->>D: 重新读取用户、角色、权限、token_version
    F->>C: 已认证请求
    C->>C: @PreAuthorize 操作权限校验
    C->>S: 数据归属、状态机和事务校验
    S-->>B: 统一 {code,message,data} 响应
```

## 5. RBAC 设计

RBAC 五表为 `sys_user`、`sys_role`、`sys_permission`、`sys_user_role`、`sys_role_permission`。一个用户可拥有多个角色，权限编码细分到接口操作，例如 `work-order:quote`、`requisition:issue`。

| 角色 | 权限数 | 关键权限编码 |
|---|---:|---|
| ADMIN | 51 | 全部权限 |
| OWNER | 15 | `vehicle:read/create/update/delete`、`appointment:read/create/update/delete`、`work-order:read/confirm-quote/reject-quote`、`requisition:read`、`quality:read`、`settlement:read`、`work-order-log:read` |
| ADVISOR | 22 | `user:read`、`vehicle:read/create/update/delete`、`appointment:read/accept/reject/convert`、`work-order:read/create/update/delete/reception/quote/assign/deliver`、`part:read`、`requisition:read`、`quality:read`、`settlement:read`、`work-order-log:read` |
| TECHNICIAN | 11 | `vehicle:read`、`appointment:read`、`work-order:read/repair/submit-quality`、`part:read`、`requisition:read/create/cancel`、`quality:read`、`work-order-log:read` |
| PARTS_MANAGER | 12 | `vehicle:read`、`work-order:read`、`part:read/create/update/delete/stock-in`、`requisition:read/issue/return`、`work-order-log:read`、`inventory:read` |
| INSPECTOR | 6 | `vehicle:read`、`work-order:read`、`requisition:read`、`quality:read/create`、`work-order-log:read` |
| CASHIER | 8 | `vehicle:read`、`work-order:read`、`requisition:read`、`quality:read`、`settlement:read/create/pay`、`work-order-log:read` |

公共注册接口默认分配 OWNER。`INSPECTOR` 权限数更少，但属于内部质检岗位，不开放注册；OWNER 是面向外部用户的最低权限业务角色。完整“角色 × 权限”初始化矩阵见 `backend/src/main/resources/data.sql`。权限由 `JwtAuthenticationFilter` 每次请求从数据库重新加载，`@PreAuthorize` 在 Controller 方法上强制执行。归属校验位于 `WorkOrderService`、`VehicleService`、`AppointmentService` 等 Service 中，修改角色权限后无需重启后端。

## 6. 数据库设计

```mermaid
erDiagram
    SYS_USER ||--o{ SYS_USER_ROLE : has
    SYS_ROLE ||--o{ SYS_USER_ROLE : assigned
    SYS_ROLE ||--o{ SYS_ROLE_PERMISSION : grants
    SYS_PERMISSION ||--o{ SYS_ROLE_PERMISSION : includes
    SYS_USER ||--o{ VEHICLE : owns
    VEHICLE ||--o{ APPOINTMENT : booked
    VEHICLE ||--o{ REPAIR_ORDER : repaired
    APPOINTMENT ||--o| REPAIR_ORDER : converts
    REPAIR_ORDER ||--o{ REPAIR_ITEM : quotes
    REPAIR_ORDER ||--o{ MATERIAL_REQUISITION : requests
    MATERIAL_REQUISITION ||--o{ MATERIAL_REQUISITION_ITEM : contains
    PART ||--o{ MATERIAL_REQUISITION_ITEM : used
    PART ||--o{ INVENTORY_TRANSACTION : tracks
    REPAIR_ORDER ||--o{ QUALITY_INSPECTION : inspects
    REPAIR_ORDER ||--o| SETTLEMENT : settles
    REPAIR_ORDER ||--o{ WORK_ORDER_LOG : traces
```

| 表 | 用途 |
|---|---|
| sys_user / sys_role / sys_permission | 用户、角色、操作权限 |
| sys_user_role / sys_role_permission | 多对多授权关系 |
| vehicle | 车主车辆档案 |
| appointment | 车主预约及受理状态 |
| repair_order | 维修工单主表和状态 |
| repair_item | 检测后的维修项目及工时报价 |
| part | 配件档案和当前库存 |
| material_requisition / material_requisition_item | 领料申请、实际发料和退料数量 |
| inventory_transaction | 入库、发料、退料的库存前后值流水 |
| quality_inspection | 质检结果及返工原因 |
| settlement | 工时、净配件费用、收款状态 |
| work_order_log | 每次状态变化和维修记录 |

完整 DDL 和种子脚本分别为 `backend/src/main/resources/schema.sql`、`data.sql`。金额统一以“分”存储，业务表包含创建和更新时间。

## 7. 功能清单

- 认证：注册、BCrypt、登录、当前用户权限、服务端退出失效。
- 管理：用户 CRUD、启禁、分配角色；角色 CRUD、分配权限；权限实时生效。
- 车主：车辆 CRUD、预约、报价确认/驳回、自己的工单/质检/结算查看。
- 服务顾问：预约受理/驳回/转工单、现场建单、接车、报价、指派技师、交车。
- 技师：维修记录、领料申请/取消、提交质检。
- 配件管理员：配件 CRUD、入库、发料、退料、库存流水。
- 质检员：质检通过或驳回，驳回后返回维修。
- 结算员：根据维修项目和实际净领料生成结算、确认收款。
- 通用：服务端分页筛选、参数校验、统一响应、全局异常、工单状态日志。

已知待办和验证边界见本文第 11、15 节，不能把代码存在等同于所有场景已经通过。

## 8. 接口文档

后端启动后：

- Swagger UI：<http://localhost:8080/swagger-ui.html>
- OpenAPI JSON：<http://localhost:8080/v3/api-docs>

主要资源：

| 前缀 | 内容 |
|---|---|
| `/api/auth` | 注册、登录、退出、当前用户 |
| `/api/users`、`/api/roles`、`/api/permissions` | RBAC 管理 |
| `/api/vehicles`、`/api/appointments` | 车辆与预约 |
| `/api/work-orders` | 工单、报价、维修、状态日志 |
| `/api/parts`、`/api/inventory-transactions` | 配件与库存流水 |
| `/api/requisitions` | 领料、发料、退料 |
| `/api/quality-inspections` | 质检 |
| `/api/settlements` | 结算与收款 |

## 9. 本地运行

### 9.1 环境要求

- Windows 10/11（当前实际验证系统）
- JDK 17
- Node.js 与 npm
- 无需安装 MySQL、Redis 或 Docker

### 9.2 启动后端

在项目根目录执行：

```powershell
cd backend
$env:JWT_SECRET = "请替换为本地随机生成且至少32字节的字符串"
.\mvnw.cmd spring-boot:run
```

首次启动会自动创建 `backend/data` 目录和 `backend/data/autorepair.db`，并执行建表和种子脚本。该数据库文件被 `.gitignore` 排除；启动程序会先确保数据库目录存在。JWT 密钥只从环境变量读取，模板见 `.env.example`；模板本身不会被 Spring Boot 自动加载。

> 注意：如果项目路径包含中文，Spring Boot 3 的 Maven 插件在 Windows 上可能报 `ClassNotFoundException: com.autorepair.AutoRepairApplication`。这是插件对非 ASCII 路径的已知限制，不是代码问题。任选一种方式启动：
>
> 1. 把项目复制到纯英文路径后执行上面的命令（本次已在英文路径实测，4.18 秒启动成功）；
> 2. 在当前中文路径下打包后直接运行 jar（本次已在中文路径实测启动成功）：
>
> ```powershell
> .\mvnw.cmd -DskipTests package
> java -jar target\auto-repair-backend-1.0.0.jar
> ```

### 9.3 启动前端

另开终端，在项目根目录执行：

```powershell
cd frontend
npm install
npm run dev
```

访问终端输出的本地地址，默认 <http://localhost:5173>。Vite 将 `/api` 代理到 `http://localhost:8080`。

## 10. 演示账号

以下仅为 `data.sql` 中明确标注的课程演示账号，不是生产用户或真实客户数据：

| 角色 | 用户名 | 密码 |
|---|---|---|
| 系统管理员 | `admin` | `Admin123` |
| 车主 | `owner` | `Owner123` |
| 服务顾问 | `advisor` | `Advisor123` |
| 维修技师 | `technician` | `Tech123` |
| 配件管理员 | `parts` | `Parts123` |
| 质检员 | `inspector` | `Quality123` |
| 结算员 | `cashier` | `Cashier123` |

建议按角色依次演示：受理预约 → 转工单 → 接车 → 指派技师 → 报价 → 车主确认 → 技师领料 → 配件管理员发料 → 提交质检 → 质检通过 → 结算收款 → 服务顾问交车。另应使用直接接口请求验证 401、403、重复发料和非法状态跳转。

## 11. 测试与真实验证记录

运行全部后端测试并生成覆盖率：

```powershell
cd backend
.\mvnw.cmd test
```

- Surefire 报告：`backend/target/surefire-reports/`
- JaCoCo HTML：`backend/target/site/jacoco/index.html`
- 2026-12-01 升级 Spring Boot 3.3.5 / JDK 17 后复核执行 `mvn test`：**34 个测试全部通过，失败 0、错误 0、跳过 0**，共 6 个使用 MockMvc 的集成测试类。
- 复核重新生成 `jacoco.xml` 后计算，`com.autorepair.service` 行覆盖为 **692/747，即 92.64%**；Controller 91.78%，Security 90.48%。[查看真实报告截图](docs/coverage.png)。JaCoCo 数据默认写入系统临时目录，报告生成在 `backend/target/site/jacoco`，避免中文路径编码问题。
- 测试曾发现“删除被库存流水引用的配件返回 500”的缺陷；在全局异常处理中补充 SQLite 外键异常映射后，已重新运行全部测试并全部通过。
- 复核执行 `npm install` 与 `npm run build` 成功，Vite 6.4.6 转换 52 个模块。
- 复核使用真实 HTTP 请求验证：7 个演示账号全部登录成功；车主 Token 访问 `/api/users` 返回 403；退出登录后旧 Token 访问 `/api/auth/me` 返回 401。
- 2026-12-01 升级后实测：打包 jar 在中文路径启动成功（Spring Boot 3.3.5 / Tomcat 10.1.31），`/v3/api-docs` 返回 200，`admin` 登录成功，`/api/auth/me` 返回 51 个权限，无 Token 访问 `/api/work-orders` 返回 401；英文路径下 `spring-boot:run` 4.18 秒启动。
- 完整业务状态流转由 `RepairBusinessWorkflowIntegrationTest` 真实覆盖，包括报价驳回重报、质检驳回返工、部分退料、重复发料拦截、非法状态跳转和跨车主越权。历史记录中的“结算 74600 分、14 条工单日志、5 条库存流水”和浏览器逐页验证未留存可复核日志或截图，因此不作为独立证据引用。

### 11.1 测试用例清单

| 测试类 | 用例数 | 覆盖内容 |
|---|---:|---|
| `AuthAndSecurityIntegrationTest` | 8 | 注册参数校验、重复用户名、登录成功/失败、匿名 401、无权限 403、跨车主越权、退出后旧 Token 失效、畸形 Token |
| `UserAndRoleIntegrationTest` | 7 | 用户增删改查、禁用用户、管理员自禁用保护、重复/弱密码、角色生命周期、权限变更即时生效、重新分配角色后旧 Token 失效 |
| `VehicleAndAppointmentIntegrationTest` | 6 | 车辆增删改查与分页筛选、预约创建/修改/取消、预约非法参数、驳回原因、预约转工单、跨车主车辆使用 |
| `WorkOrderManagementIntegrationTest` | 4 | 工单增删改查/分页/日志/状态限制、报价技师校验与车主确认、技师只能操作自己的工单、非法状态/未知车辆/空报价 |
| `PartAndInventoryIntegrationTest` | 4 | 配件增删改查、入库与流水筛选、参数校验、禁用配件入库、被库存流水引用的配件删除返回 409 |
| `RepairBusinessWorkflowIntegrationTest` | 5 | 完整流程（报价驳回重报、返工、净配件结算、收款交车）、库存不足回滚、重复发料拒绝、退料归属校验、待处理领料阻止质检 |
| **合计** | **34** | 6 个 MockMvc 集成测试类 |

## 12. 附加分申请

当前不申请附加分。未配置 CI、公网部署、Docker Compose、Redis、WebSocket 或外部系统，不将这些未实现项写为加分成果。

## 13. 第三方代码与开源依赖声明

使用 Spring Boot、Spring Security、MyBatis-Plus、SQLite JDBC、JJWT、SpringDoc、Lombok、Vue、Vue Router、Vite、JUnit、JaCoCo 和 Apache Maven Wrapper。Maven Wrapper 脚本由官方 Maven Wrapper 插件生成。未复制现成全栈后台项目，未使用第三方业务代码。

## 14. AI 使用说明

本项目在 TraeCode 编程助手辅助下完成。AI 负责后端/前端代码初稿、数据库脚本、测试用例和文档初稿；本人负责需求确认、技术方案取舍、环境配置、运行验收和文档校对。认证、RBAC、工单状态机、库存流水等关键逻辑均已通过自动化测试和真实 HTTP 请求复核。

使用的核心 Prompt、AI 生成范围、验收内容和已知限制记录在 [docs/prompts.md](docs/prompts.md)。

## 15. 当前限制与提交前待办

1. 分工表目前是后续完善阶段的计划分工，搭档的真实姓名、学号待补；最终贡献比例需按双方实际提交校准。个人简历尚未随项目提交。
2. Git 已初始化并推送；后续按功能分支和 PR 继续补充提交，提交前核对 30 次提交、跨 3 个不同周和 2 人组 5 个已合并 PR 的要求。
3. 浏览器逐页验证未留存截图或录屏，因此不作为可复核证据；自动化测试和 HTTP 验证记录见第 11 节。
4. 提交前每位成员需要能解释自己负责的代码，并按实际工作补充分工和贡献比例。
