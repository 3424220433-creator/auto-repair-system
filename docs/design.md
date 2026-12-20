# 汽车维修工单与配件管理系统设计基线

> **版本说明**：本文档保留自 **2026-12-01 初期底座设计基线**，供追溯项目早期架构演进。项目最终的完整架构图、21 张数据表清单、7 角色 × 56 权限矩阵、Redis / MinIO / WebSocket / AI / 审计日志等扩展设计与最新测试覆盖率请以仓库根目录 [README.md](../README.md) 为准。

本文记录经用户确认的设计方向。功能是否完成以代码和实际测试结果为准，本文不作为完成证明。

## 1. 技术基线

- 本机环境（2026-12-01 升级后）：JDK 17.0.21、Node.js 26.13.1、npm 11.20.0、Git 2.56.1。
- 后端：Spring Boot 3.3.5、Spring Security 6、MyBatis-Plus 3.5.7。
- 数据库：SQLite 文件数据库；运行时持久化，自动化测试使用隔离数据库。
- 前端：Vue 3 + Vite。
- 认证：JWT + BCrypt + 用户 token_version；退出、禁用用户时递增 token_version。

## 2. 角色与职责

| 角色代码 | 角色 | 主要职责 |
|---|---|---|
| ADMIN | 系统管理员 | 用户、角色、权限及全部基础数据 |
| OWNER | 车主 | 自己的车辆、预约、报价确认、工单和费用 |
| ADVISOR | 服务顾问 | 接车、检测报价、指派技师、交付车辆 |
| TECHNICIAN | 维修技师 | 被分配工单、维修、申请领料、提交质检 |
| PARTS_MANAGER | 配件管理员 | 配件档案、入库、发料、退料、库存流水 |
| INSPECTOR | 质检员 | 质检通过或驳回 |
| CASHIER | 结算员 | 生成结算单、确认收款 |

车主的数据归属在服务层验证；技师只能处理分配给自己的工单。所有业务接口使用后端权限校验。

## 3. 工单状态机

```text
PENDING_RECEPTION（待接车）
  → INSPECTING（检测中）
  → QUOTE_PENDING（待客户确认报价）
  → REPAIRING（维修中）
  → QUALITY_PENDING（待质检）
  → SETTLEMENT_PENDING（待结算）
  → PENDING_DELIVERY（待交车）
  → DELIVERED（已交车）
```

- 报价驳回：`QUOTE_PENDING → INSPECTING`。
- 质检驳回：`QUALITY_PENDING → REPAIRING`。
- 每次状态变化写入 `work_order_log`。
- 不允许跳过状态；服务层同时验证当前状态、操作权限和数据归属。

## 4. 预约状态

```text
PENDING → ACCEPTED → CONVERTED
PENDING → REJECTED
PENDING/ACCEPTED → CANCELLED
```

只有已受理且未生成工单的预约可以转为维修工单。

## 5. 配件与库存

```text
PENDING（待领料）→ ISSUED（已发料）
PENDING → CANCELLED（已取消）
ISSUED → 可部分或全部退料
```

发料时在同一事务内校验待发状态、条件扣减库存、写入实际发料数量和库存流水；任一项失败则全部回滚。库存不足禁止发料，重复请求不得重复扣减。结算只计算实际发料减退料后的配件费用。

## 6. 数据模型

RBAC：`sys_user`、`sys_role`、`sys_permission`、`sys_user_role`、`sys_role_permission`。

业务：`vehicle`、`appointment`、`repair_order`、`repair_item`、`part`、`material_requisition`、`material_requisition_item`、`inventory_transaction`、`quality_inspection`、`settlement`、`work_order_log`。

金额在数据库和 Java 后端统一使用“分”（Long），避免浮点金额误差；前端负责格式化展示。

## 7. 分层与接口约束

- Controller：接收参数、调用 Service、返回统一结果。
- Service：认证、权限补充校验、数据归属、状态流转、事务和库存一致性。
- Mapper：数据库访问。
- DTO/VO：隔离请求、响应与数据库实体，任何响应不包含密码。
- 统一响应：`{code, message, data}`；无权限 HTTP 403，无有效凭证 HTTP 401。
- OpenAPI 地址：`/v3/api-docs`，Swagger UI：`/swagger-ui.html`。
