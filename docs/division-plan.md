# 团队两周冲刺分工与任务认领书（v1.0 优化与加分版）

> **说明**：本文档基于仓库 `v0.1` 初始底座（2026-12-01 提交 `a083842`）制定，适用于剩余 **2 周** 的双人协同开发。请两人确认后各自按分支认领任务，并在完成开发后同步更新 `README.md` 第 2 节（最终分工表必须与 Git 提交记录完全一致）。

---

## 1. 现状盘点与两周时间窗口

- **自然周分布（满足任务书“跨 ≥ 3 个不同周”要求）**：
  - **第 1 自然周（12-01 所在周，已完成）**：苏培恒完成系统底座初始化（`a083842`、`730201b`）。
  - **第 2 自然周（12-09 ~ 12-15，冲刺第 1 周）**：底座缺陷修复、VO 展示增强、双方独立后端业务模块 + 单元测试、Redis/安全增强落地。
  - **第 3 自然周（12-16 ~ 12-22，冲刺第 2 周）**：WebSocket / AI / 外部系统对接、Docker + CI + E2E + 无障碍验收、联调测试、文档与个人简历收口。
- **核心原则（两周压缩版策略）**：
  1. **不伪造历史、不冒领底座**：`a083842` 已提交的模块归属苏培恒；两人通过接下来真实的增量业务、重构修复、独立单元测试与附加分模块实现 **约 50% : 50%** 的可核查贡献。
  2. **先保 P0、再冲 P1**：核心功能（80 分）必须 100% 稳定可演示，其次优先拿下性价比最高、互不阻塞的 **P0 附加分（合计约 +7.5 ~ +8.5 分）**；若第 2 周中期进度顺利，再冲刺 **P1 附加分**凑满 +10 分上限。
  3. **Git 硬指标**：合计 **≥ 30 次有意义的 commit**、**≥ 5 个已合并 PR 且互写有效 Review 评论**、最后 48 小时提交量 **≤ 50%**。

---

## 2. 双人模块与任务认领表

### 2.1 苏培恒（底座加固 + 运营看板统计 + 中间件/外部对接 + 容器与 CI）

| 优先级 | 类别 | 具体任务 | 涉及主要文件 / 模块 | 验收标准（含单测） |
|---|---|---|---|---|
| **P0** | 底座缺陷修复 | 1. 修复多角色数据隔离 Bug（`ADMIN` 兼任 `OWNER`/`TECHNICIAN` 时被误过滤）<br>2. 修复 `data.sql` 重启覆写已修改角色权限的问题<br>3. 清理 `inSql` 字符串拼接；为 `backend/mvnw` 补充可执行权限 | `WorkOrderService.java`、`VehicleService.java`、`AppointmentService.java`、`RequisitionService.java`、`QualityService.java`、`SettlementService.java`、`RoleService.java`、`data.sql`、`application.yml` | 多角色账号越权/权限持久化测试全部通过；Linux/macOS `./mvnw test` 可直接执行 |
| **P0** | 后端新业务 | **门店运营看板与结算统计模块**：待受理预约数、各状态工单分布、营收与净配件汇总、低库存配件预警 | 新增 `DashboardController.java`、`DashboardService.java`、`DashboardSummaryResponse.java`；新增权限 `dashboard:read` | 接口带 `@PreAuthorize` 校验；新增对应 Service 单元测试与 Controller 集成测试 |
| **P0** | 附加分：高级中间件 (+0.5) | **Redis 实质性集成**（至少 2~4 种用途）：<br>① 图形验证码存储；<br>② `token_version` / Refresh Token 状态缓存；<br>③ 热点配件/看板缓存与更新淘汰；<br>④ 分布式锁防重复发料/重复结算 | `pom.xml`、`RedisConfig.java`、`PartService.java`、`RequisitionService.java`、`SettlementService.java`、`DashboardService.java` | 本地 Docker Redis 实测通过；`application-test.yml` 下无 Redis 服务时有降级或 Mock 测试保障 `mvn test` 稳定通过 |
| **P0** | 附加分：外部对接 (+0.5~1.5) | **MinIO 图片上传 + 核销二维码/邮件提醒**（至少落地 2 项）：<br>① 接车故障照片/质检图片上传至 MinIO 并在工单展示；<br>② 预约/工单二维码生成与扫码核销，或预约受理邮件提醒 | 新增 `FileController.java`、`FileService.java`（或 `NotificationMailService.java`）；工单/质检表扩展附件字段 | 图片可上传预览；第三方客户端有 Mock 单元测试 |
| **P0** | 附加分：部署与 CI (+1.0~1.5) | **Docker Compose 一键启动**（前端 + 后端 + SQLite 卷 + Redis + MinIO）+ **GitHub Actions CI**（自动跑 `mvn test` 与 `npm run build`） | `docker-compose.yml`、`backend/Dockerfile`、`frontend/Dockerfile`、`.github/workflows/ci.yml` | 全新环境一条命令 `docker compose up -d` 可拉起演示；GitHub Actions 绿灯通过 |
| **P0** | 前端联动 | 改造 `DashboardView.vue` 接入真实统计卡片与低库存预警；工单/质检页接入图片上传与二维码展示 | `frontend/src/views/DashboardView.vue`、`WorkOrderDetailView.vue`、`QualityView.vue` | 浏览器实测无报错，不同角色权限展示正确 |
| **P1** | 附加分：架构升级 (+2) / 压测 | 若第 2 周中期 P0 全部合入：整理为 **DDD 分层架构**（`interfaces / application / domain / infrastructure`）+ 补 k6/JMeter 压测报告 | 后端包结构重构、`docs/architecture.md`、`README.md` | 重构后 100% 测试通过且更新架构图；若时间紧则不强拆包结构，优先保 P0 |

---

### 2.2 陈子炫（关联展示聚合 + 审计与安全增强 + WebSocket + AI + E2E 与无障碍）

| 优先级 | 类别 | 具体任务 | 涉及主要文件 / 模块 | 验收标准（含单测） |
|---|---|---|---|---|
| **P0** | 后端展示增强 | **VO 关联信息聚合与车辆维保履历**：工单、预约、领料、质检、流转日志 VO 返回真实车主姓名、车牌/车型、技师姓名、操作人姓名、配件名称，消除前端 `#ID` 显示；提供按车辆追溯历史工单接口 | `*Response.java`、`WorkOrderService.java`、`AppointmentService.java`、`RequisitionService.java`、`VehicleController.java` | 列表/详情接口返回真实关联名称；补充或更新集成测试断言 |
| **P0** | 后端业务 + 附加分：安全增强 (+1.0) | **个人中心 + AOP 操作审计日志 + 双令牌/登录保护**：<br>① `ProfileController`（修改资料、改密码校验旧密码并递增 `token_version`）；<br>② 新增 `sys_audit_log` 表 + `@AuditLog` 注解与 AOP 切面 + `AuditLogController` 分页筛选（权限 `audit-log:read`）；<br>③ Access/Refresh 双令牌轮换 + 登录失败锁定/图形验证码（复用 Redis） | 新增 `ProfileController.java`、`AuditLogAspect.java`、`AuditLogController.java`、`AuditLogService.java`、`AuditLog.java`、`schema.sql` | 修改密码后旧 Token 返回 401；敏感操作自动落库审计；新增 `ProfileAndSecurityTest`、`AuditLogIntegrationTest`（含 Mockito 单测） |
| **P0** | 附加分：WebSocket (+2.0) | **带 JWT 鉴权的 WebSocket 实时推送**：顾问提交报价推给车主、车主确认/驳回推给技师和顾问、发料与质检结果实时通知并触发前端看板/详情刷新 | 新增 `WebSocketConfig.java`、`JwtHandshakeInterceptor.java`、`RealtimeNoticeService.java`；前端消息订阅组件 | 未携带有效 JWT 拒绝握手；业务状态流转时对目标用户实时推送；编写 WebSocket 鉴权与推送测试 |
| **P0** | 附加分：AI 集成 (+1.0) | **智能故障预检与工单摘要**：后端接入大模型 API（Key 仅读环境变量 `AI_API_KEY`）：<br>① 依据故障描述智能分类并推荐检测项目；<br>② 对当前用户有权查看的工单生成维修与费用摘要 | 新增 `AiAssistantController.java`、`AiAssistantService.java`、`AiPromptConfig.java` | **严格权限校验**：车主无法让 AI 分析他人车辆/工单（返回 403）；单元测试使用 MockClient，无外网 Key 时 `mvn test` 照常通过 |
| **P0** | 前端与附加分：无障碍 (+0.5) | 新增「个人中心页」「审计日志页」「实时通知弹窗」「AI 辅助面板」；改造列表/详情消除 `#ID`；排查全站键盘操作、`<label>`、`aria-label`、对比度 | `App.vue`、`router/index.js`、`ProfileView.vue`、`AuditLogsView.vue`、`WorkOrderDetailView.vue` 等 | 主流程可纯键盘 Tab/Enter/Esc 完成；保留 Lighthouse Accessibility 截图 |
| **P0** | 附加分：E2E 测试 (+0.5) | **Playwright 浏览器端到端测试**：编写自动化脚本跑通「登录 → 预约/接车 → 报价确认 → 退出」核心链路 | `frontend/e2e/`（或 `tests/e2e/`） | 可本地一键运行并留存成功截图/视频证据 |

---

## 3. 两周 Git 协作与 PR 排期（目标 ≥ 30 Commits / ≥ 8 个 PR）

> **每日节奏建议**：每完成一个小接口、一组测试或一个页面就单独 commit，不要攒到周末一次性提交。每位成员的每次 PR 必须由另一方在 GitHub PR 页面写出实质性的 Review 意见（如指出边界检查、空指针、权限遗漏等）后再 Merge。

### 冲刺第 1 周（2026-12-09 ~ 2026-12-15）—— 本自然周必须落地

| 序号 | 负责 | 分支名 | PR 内容 | 预计 Commit 数 |
|---|---|---|---|---|
| **PR #1** | 苏培恒 | `fix/rbac-multi-role-and-seed` | 合并分工说明；修复多角色数据权限、`data.sql` 权限覆写、`inSql`、`mvnw` 权限 + 单测 | 4–5 |
| **PR #2** | 陈子炫 | `feat/vo-enrichment-and-profile` | 工单/预约/日志 VO 关联姓名车牌展示增强 + 个人中心/修改密码接口与页面 + 单测 | 4–6 |
| **PR #3** | 苏培恒 | `feat/dashboard-and-redis` | 门店看板统计接口与页面 + Redis 集成（验证码/Token/缓存/锁）+ 测试 | 5–6 |
| **PR #4** | 陈子炫 | `feat/audit-log-and-security` | `sys_audit_log` + `@AuditLog` AOP 切面与查询页 + 双令牌/登录失败锁定 + 单测 | 5–6 |

### 冲刺第 2 周（2026-12-16 ~ 2026-12-22）—— 下一个自然周收口

| 序号 | 负责 | 分支名 | PR 内容 | 预计 Commit 数 |
|---|---|---|---|---|
| **PR #5** | 陈子炫 | `feat/websocket-realtime` | 带 JWT 鉴权的 WebSocket 实时推送（后端 + 前端提醒联动 + 鉴权测试） | 4–5 |
| **PR #6** | 苏培恒 | `feat/minio-qrcode-docker-ci` | MinIO 接车/质检图片上传 + 二维码/邮件 + Docker Compose + GitHub Actions CI | 5–6 |
| **PR #7** | 陈子炫 | `feat/ai-a11y-e2e` | AI 故障预检与摘要（含权限隔离测试）+ 全站无障碍改造 + Playwright E2E 测试 | 5–6 |
| **PR #8** | 双方协作 | `docs/final-release` | 若有余力由苏培恒补 DDD/压测；统一校对 `README.md`（真实分工表、附加分第 12 节证据、覆盖率截图 `docs/coverage.png`、`docs/prompts.md`） | 3–4 |

---

## 4. 避免合并冲突的文件边界约定

1. **共享文件先合并再变基**：`schema.sql`、`data.sql`、`pom.xml`、`router/index.js`、`App.vue`、`README.md` 涉及双方修改时，谁的 PR 先 Review 通过谁先合入 `main`，另一方执行 `git pull --rebase origin main` 处理冲突后再提交自己的 PR。
2. **新增文件零冲突**：各自新开发的 Controller / Service / Mapper / Test / View 放独立文件。
3. **测试隔离红线**：任何依赖 Redis、MinIO、邮件或大模型 API 的功能，在 `src/test` 中必须通过 Mock 或测试配置隔离，确保老师在无外网/无额外中间件时仅执行一条测试命令（`./mvnw test`）依然 **100% 通过**。
4. **密钥安全红线**：`JWT_SECRET`、`AI_API_KEY`、MinIO/邮件密码严禁写入代码、`application.yml` 或提交历史，全部通过环境变量注入并在 `.env.example` 提供占位模板。
5. **个人 Git 配置核对**：提交前请先核对各自本地 `git config user.name` 与 `user.email` 绑定到自己的 GitHub 账号，避免提交记录归属错乱或算成匿名提交。
