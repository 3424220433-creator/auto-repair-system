-- 仅用于课程项目本地演示的初始化数据，不代表真实客户或真实门店数据。
INSERT OR IGNORE INTO sys_user (id, username, password_hash, real_name, phone, enabled, token_version, deleted, created_at, updated_at) VALUES
(1, 'admin', '$2a$10$qXHycjaoN2zwSrgXmVUxcOUTIOn815onO5rh2bJlg7ZJcRSaNEVEy', '演示管理员', '13800000001', 1, 0, 0, datetime('now', 'localtime'), datetime('now', 'localtime')),
(2, 'owner', '$2a$10$UbHv8Il8HtcPV0zxECUZ6uG8KZChwpWndyKkn00xP.HLcVA2Frp8y', '演示车主', '13800000002', 1, 0, 0, datetime('now', 'localtime'), datetime('now', 'localtime')),
(3, 'advisor', '$2a$10$WeIPmso2fszY3vqAlJCA7ejWvk6eVu3adY0THR9OIThhKKZ6Q00V.', '演示服务顾问', '13800000003', 1, 0, 0, datetime('now', 'localtime'), datetime('now', 'localtime')),
(4, 'technician', '$2a$10$2IyWHkSrTzAI4V5aCTteKOJzaeJfxYktS.HnCcdTfe7SitMpoUDKC', '演示维修技师', '13800000004', 1, 0, 0, datetime('now', 'localtime'), datetime('now', 'localtime')),
(5, 'parts', '$2a$10$RJpsf05DsTbuU/rUcjg3v.Z1vcnRfCzqjXdnZE5qu0FOFlO9NW1tO', '演示配件管理员', '13800000005', 1, 0, 0, datetime('now', 'localtime'), datetime('now', 'localtime')),
(6, 'inspector', '$2a$10$JwC1ostX.OvzvTXEfFa7kO8Qks5DTOlxibom6IUyAoP4qAgvsCUeG', '演示质检员', '13800000006', 1, 0, 0, datetime('now', 'localtime'), datetime('now', 'localtime')),
(7, 'cashier', '$2a$10$fGfcQZOxLWiyYel3AhNrh.x2le4x.Bb0a456u6s2BrJQmDXHzliZq', '演示结算员', '13800000007', 1, 0, 0, datetime('now', 'localtime'), datetime('now', 'localtime'));

INSERT OR IGNORE INTO sys_role (id, code, name, description, created_at, updated_at) VALUES
(1, 'ADMIN', '系统管理员', '管理用户、角色、权限和系统数据', datetime('now', 'localtime'), datetime('now', 'localtime')),
(2, 'OWNER', '车主', '管理自己的车辆预约并确认报价', datetime('now', 'localtime'), datetime('now', 'localtime')),
(3, 'ADVISOR', '服务顾问', '接车、检测报价、指派技师和交车', datetime('now', 'localtime'), datetime('now', 'localtime')),
(4, 'TECHNICIAN', '维修技师', '维修、申请领料和提交质检', datetime('now', 'localtime'), datetime('now', 'localtime')),
(5, 'PARTS_MANAGER', '配件管理员', '配件档案、入库、发料和退料', datetime('now', 'localtime'), datetime('now', 'localtime')),
(6, 'INSPECTOR', '质检员', '维修质量检查', datetime('now', 'localtime'), datetime('now', 'localtime')),
(7, 'CASHIER', '结算员', '生成结算单和确认收款', datetime('now', 'localtime'), datetime('now', 'localtime'));

INSERT OR IGNORE INTO sys_permission (id, code, name, description) VALUES
(1, 'user:read', '查看用户', '用户列表和详情'),
(2, 'user:create', '创建用户', '创建后台用户'),
(3, 'user:update', '修改用户', '修改用户资料'),
(4, 'user:delete', '删除用户', '软删除用户'),
(5, 'user:assign-role', '分配角色', '修改用户角色'),
(6, 'user:status', '启禁用户', '启用或禁用用户'),
(7, 'role:read', '查看角色权限', '角色和权限列表'),
(8, 'role:create', '创建角色', '创建角色'),
(9, 'role:update', '修改角色', '修改角色'),
(10, 'role:delete', '删除角色', '删除未分配角色'),
(11, 'role:assign-permission', '分配权限', '修改角色权限'),
(12, 'vehicle:read', '查看车辆', '车辆列表和详情'),
(13, 'vehicle:create', '登记车辆', '创建车辆'),
(14, 'vehicle:update', '修改车辆', '修改车辆'),
(15, 'vehicle:delete', '删除车辆', '删除无业务关联车辆'),
(16, 'appointment:read', '查看预约', '预约列表和详情'),
(17, 'appointment:create', '创建预约', '车主预约'),
(18, 'appointment:update', '修改预约', '修改待处理预约'),
(19, 'appointment:delete', '删除预约', '删除待处理预约'),
(20, 'appointment:accept', '受理预约', '服务顾问受理'),
(21, 'appointment:reject', '驳回预约', '服务顾问驳回'),
(22, 'appointment:convert', '预约转工单', '受理后生成工单'),
(23, 'work-order:read', '查看工单', '工单列表和详情'),
(24, 'work-order:create', '创建工单', '现场送修建单'),
(25, 'work-order:update', '修改工单', '修改接车前工单'),
(26, 'work-order:delete', '删除工单', '删除未接车工单'),
(27, 'work-order:reception', '确认接车', '开始检测'),
(28, 'work-order:quote', '提交报价', '检测结果和维修项目报价'),
(29, 'work-order:assign', '指派技师', '分配维修技师'),
(30, 'work-order:confirm-quote', '确认报价', '车主确认报价'),
(31, 'work-order:reject-quote', '驳回报价', '车主驳回报价'),
(32, 'work-order:repair', '执行维修', '技师更新维修结果'),
(33, 'work-order:submit-quality', '提交质检', '完成维修并提交'),
(34, 'work-order:deliver', '确认交车', '结算后交车'),
(35, 'part:read', '查看配件', '配件列表和详情'),
(36, 'part:create', '创建配件', '创建配件档案'),
(37, 'part:update', '修改配件', '修改配件档案'),
(38, 'part:delete', '删除配件', '删除无业务关联配件'),
(39, 'part:stock-in', '配件入库', '入库并记录流水'),
(40, 'requisition:read', '查看领料', '领料单列表和详情'),
(41, 'requisition:create', '申请领料', '技师创建领料单'),
(42, 'requisition:cancel', '取消领料', '取消待发领料单'),
(43, 'requisition:issue', '确认发料', '扣库存并记录流水'),
(44, 'requisition:return', '配件退料', '增加库存并记录流水'),
(45, 'quality:read', '查看质检', '质检记录'),
(46, 'quality:create', '执行质检', '通过或驳回维修'),
(47, 'settlement:read', '查看结算', '结算列表和详情'),
(48, 'settlement:create', '生成结算', '根据实际费用生成结算单'),
(49, 'settlement:pay', '确认收款', '收款并允许交车'),
(50, 'work-order-log:read', '查看流转记录', '工单状态历史'),
(51, 'inventory:read', '查看库存流水', '配件出入库记录'),
(52, 'audit-log:read', '查看审计日志', '查看系统操作审计日志');

-- 新增权限不写死主键，避免已有数据库的自增序号冲突
INSERT OR IGNORE INTO sys_permission (code, name, description) VALUES
('dashboard:read', '查看运营看板', '查看工单、预约、收入、库存与技师工作量统计');

INSERT OR IGNORE INTO sys_user_role (user_id, role_id) VALUES
(1, 1), (2, 2), (3, 3), (4, 4), (5, 5), (6, 6), (7, 7);

-- 角色权限只在首次初始化时写入；之后管理端修改的权限不会被重启覆盖
INSERT OR IGNORE INTO sys_seed (seed_key, applied_at)
SELECT 'rbac-v1', datetime('now', 'localtime')
WHERE EXISTS (SELECT 1 FROM sys_role_permission);

INSERT OR IGNORE INTO sys_role_permission (role_id, permission_id)
SELECT 1, id FROM sys_permission
WHERE NOT EXISTS (SELECT 1 FROM sys_seed WHERE seed_key = 'rbac-v1');

INSERT OR IGNORE INTO sys_role_permission (role_id, permission_id)
SELECT 2, id FROM sys_permission WHERE code IN (
'vehicle:read', 'vehicle:create', 'vehicle:update', 'vehicle:delete',
'appointment:read', 'appointment:create', 'appointment:update', 'appointment:delete',
'work-order:read', 'work-order:confirm-quote', 'work-order:reject-quote',
'requisition:read', 'quality:read', 'settlement:read', 'work-order-log:read'
)
AND NOT EXISTS (SELECT 1 FROM sys_seed WHERE seed_key = 'rbac-v1');

INSERT OR IGNORE INTO sys_role_permission (role_id, permission_id)
SELECT 3, id FROM sys_permission WHERE code IN (
'user:read', 'vehicle:read', 'vehicle:create', 'vehicle:update', 'vehicle:delete',
'appointment:read', 'appointment:accept', 'appointment:reject', 'appointment:convert',
'work-order:read', 'work-order:create', 'work-order:update', 'work-order:delete',
'work-order:reception', 'work-order:quote', 'work-order:assign', 'work-order:deliver',
'part:read', 'requisition:read', 'quality:read', 'settlement:read', 'work-order-log:read'
)
AND NOT EXISTS (SELECT 1 FROM sys_seed WHERE seed_key = 'rbac-v1');

INSERT OR IGNORE INTO sys_role_permission (role_id, permission_id)
SELECT 4, id FROM sys_permission WHERE code IN (
'vehicle:read', 'appointment:read', 'work-order:read', 'work-order:repair',
'work-order:submit-quality', 'part:read', 'requisition:read', 'requisition:create',
'requisition:cancel', 'quality:read', 'work-order-log:read'
)
AND NOT EXISTS (SELECT 1 FROM sys_seed WHERE seed_key = 'rbac-v1');

INSERT OR IGNORE INTO sys_role_permission (role_id, permission_id)
SELECT 5, id FROM sys_permission WHERE code IN (
'vehicle:read', 'work-order:read', 'part:read', 'part:create', 'part:update', 'part:delete',
'part:stock-in', 'requisition:read', 'requisition:issue', 'requisition:return',
'work-order-log:read', 'inventory:read'
)
AND NOT EXISTS (SELECT 1 FROM sys_seed WHERE seed_key = 'rbac-v1');

INSERT OR IGNORE INTO sys_role_permission (role_id, permission_id)
SELECT 6, id FROM sys_permission WHERE code IN (
'vehicle:read', 'work-order:read', 'requisition:read', 'quality:read', 'quality:create',
'work-order-log:read'
)
AND NOT EXISTS (SELECT 1 FROM sys_seed WHERE seed_key = 'rbac-v1');

INSERT OR IGNORE INTO sys_role_permission (role_id, permission_id)
SELECT 7, id FROM sys_permission WHERE code IN (
'vehicle:read', 'work-order:read', 'requisition:read', 'quality:read',
'settlement:read', 'settlement:create', 'settlement:pay', 'work-order-log:read'
)
AND NOT EXISTS (SELECT 1 FROM sys_seed WHERE seed_key = 'rbac-v1');

INSERT OR IGNORE INTO sys_seed (seed_key, applied_at)
VALUES ('rbac-v1', datetime('now', 'localtime'));

-- 运营看板权限使用独立种子键，保证已初始化过的数据库也能补发该权限
INSERT OR IGNORE INTO sys_role_permission (role_id, permission_id)
SELECT r.id, p.id FROM sys_role r, sys_permission p
WHERE p.code = 'dashboard:read'
  AND r.code IN ('ADMIN', 'ADVISOR', 'CASHIER', 'PARTS_MANAGER')
  AND NOT EXISTS (SELECT 1 FROM sys_seed WHERE seed_key = 'dashboard-v1');

INSERT OR IGNORE INTO sys_seed (seed_key, applied_at)
VALUES ('dashboard-v1', datetime('now', 'localtime'));

-- 附件权限使用独立种子键，保证已初始化过的数据库也能补发该权限
INSERT OR IGNORE INTO sys_permission (code, name, description) VALUES
('work-order:attachment', '管理工单附件', '上传、预览和删除维修工单的图片与 PDF 附件');

INSERT OR IGNORE INTO sys_role_permission (role_id, permission_id)
SELECT r.id, p.id FROM sys_role r, sys_permission p
WHERE p.code = 'work-order:attachment'
  AND r.code IN ('ADMIN', 'ADVISOR', 'TECHNICIAN')
  AND NOT EXISTS (SELECT 1 FROM sys_seed WHERE seed_key = 'attachment-v1');

INSERT OR IGNORE INTO sys_seed (seed_key, applied_at)
VALUES ('attachment-v1', datetime('now', 'localtime'));

-- 预约核销权限使用独立种子键，保证已初始化过的数据库也能补发该权限
INSERT OR IGNORE INTO sys_permission (code, name, description) VALUES
('verification:issue', '生成核销码', '为预约生成到店核销二维码'),
('verification:consume', '核销预约', '扫码或输码核销车主到店凭证');

INSERT OR IGNORE INTO sys_role_permission (role_id, permission_id)
SELECT r.id, p.id FROM sys_role r, sys_permission p
WHERE p.code = 'verification:issue'
  AND r.code IN ('ADMIN', 'ADVISOR', 'OWNER')
  AND NOT EXISTS (SELECT 1 FROM sys_seed WHERE seed_key = 'verification-v1');

INSERT OR IGNORE INTO sys_role_permission (role_id, permission_id)
SELECT r.id, p.id FROM sys_role r, sys_permission p
WHERE p.code = 'verification:consume'
  AND r.code IN ('ADMIN', 'ADVISOR')
  AND NOT EXISTS (SELECT 1 FROM sys_seed WHERE seed_key = 'verification-v1');

INSERT OR IGNORE INTO sys_seed (seed_key, applied_at)
VALUES ('verification-v1', datetime('now', 'localtime'));

INSERT OR IGNORE INTO vehicle (id, owner_id, plate_number, vin, brand, model, model_year, mileage, created_at, updated_at) VALUES
(1, 2, '沪DEMO01', 'DEMO0000000000001', '演示品牌', '演示车型', 2022, 28000, datetime('now', 'localtime'), datetime('now', 'localtime'));

INSERT OR IGNORE INTO appointment (id, appointment_no, owner_id, vehicle_id, expected_time, problem_description, status, created_at, updated_at) VALUES
(1, 'APPT-DEMO-001', 2, 1, datetime('now', 'localtime', '+1 day'), '演示预约：车辆制动时有异响，请检测。', 'PENDING', datetime('now', 'localtime'), datetime('now', 'localtime'));

INSERT OR IGNORE INTO part (id, part_no, name, specification, unit, sale_price_cents, stock_quantity, min_stock, enabled, created_at, updated_at) VALUES
(1, 'PART-DEMO-001', '演示机油滤清器', '标准规格', '个', 6800, 50, 5, 1, datetime('now', 'localtime'), datetime('now', 'localtime')),
(2, 'PART-DEMO-002', '演示制动片', '前轮套装', '套', 32800, 20, 3, 1, datetime('now', 'localtime'), datetime('now', 'localtime'));

INSERT OR IGNORE INTO inventory_transaction
(id, transaction_no, part_id, requisition_item_id, transaction_type, change_quantity, before_quantity, after_quantity, operator_id, remark, created_at, updated_at) VALUES
(1, 'INIT-PART-001', 1, NULL, 'STOCK_IN', 50, 0, 50, 5, '演示配件期初库存', datetime('now', 'localtime'), datetime('now', 'localtime')),
(2, 'INIT-PART-002', 2, NULL, 'STOCK_IN', 20, 0, 20, 5, '演示配件期初库存', datetime('now', 'localtime'), datetime('now', 'localtime'));
