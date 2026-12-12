PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS sys_user (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    username TEXT NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    real_name TEXT NOT NULL,
    phone TEXT,
    enabled INTEGER NOT NULL DEFAULT 1,
    token_version INTEGER NOT NULL DEFAULT 0,
    deleted INTEGER NOT NULL DEFAULT 0,
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS sys_role (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    code TEXT NOT NULL UNIQUE,
    name TEXT NOT NULL,
    description TEXT,
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS sys_permission (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    code TEXT NOT NULL UNIQUE,
    name TEXT NOT NULL,
    description TEXT,
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS sys_user_role (
    user_id INTEGER NOT NULL,
    role_id INTEGER NOT NULL,
    PRIMARY KEY (user_id, role_id),
    FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE,
    FOREIGN KEY (role_id) REFERENCES sys_role(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS sys_role_permission (
    role_id INTEGER NOT NULL,
    permission_id INTEGER NOT NULL,
    PRIMARY KEY (role_id, permission_id),
    FOREIGN KEY (role_id) REFERENCES sys_role(id) ON DELETE CASCADE,
    FOREIGN KEY (permission_id) REFERENCES sys_permission(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS sys_seed (
    seed_key TEXT PRIMARY KEY,
    applied_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS vehicle (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    owner_id INTEGER NOT NULL,
    plate_number TEXT NOT NULL UNIQUE,
    vin TEXT UNIQUE,
    brand TEXT NOT NULL,
    model TEXT NOT NULL,
    model_year INTEGER,
    mileage INTEGER NOT NULL DEFAULT 0 CHECK (mileage >= 0),
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (owner_id) REFERENCES sys_user(id)
);

CREATE TABLE IF NOT EXISTS appointment (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    appointment_no TEXT NOT NULL UNIQUE,
    owner_id INTEGER NOT NULL,
    vehicle_id INTEGER NOT NULL,
    expected_time TEXT NOT NULL,
    problem_description TEXT NOT NULL,
    status TEXT NOT NULL,
    reject_reason TEXT,
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (owner_id) REFERENCES sys_user(id),
    FOREIGN KEY (vehicle_id) REFERENCES vehicle(id)
);

CREATE TABLE IF NOT EXISTS repair_order (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    order_no TEXT NOT NULL UNIQUE,
    appointment_id INTEGER UNIQUE,
    owner_id INTEGER NOT NULL,
    vehicle_id INTEGER NOT NULL,
    advisor_id INTEGER NOT NULL,
    technician_id INTEGER,
    status TEXT NOT NULL,
    problem_description TEXT NOT NULL,
    inspection_result TEXT,
    quote_total_cents INTEGER NOT NULL DEFAULT 0 CHECK (quote_total_cents >= 0),
    actual_total_cents INTEGER NOT NULL DEFAULT 0 CHECK (actual_total_cents >= 0),
    quote_confirmed_at TEXT,
    version INTEGER NOT NULL DEFAULT 0,
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (appointment_id) REFERENCES appointment(id),
    FOREIGN KEY (owner_id) REFERENCES sys_user(id),
    FOREIGN KEY (vehicle_id) REFERENCES vehicle(id),
    FOREIGN KEY (advisor_id) REFERENCES sys_user(id),
    FOREIGN KEY (technician_id) REFERENCES sys_user(id)
);

CREATE TABLE IF NOT EXISTS repair_item (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    order_id INTEGER NOT NULL,
    item_name TEXT NOT NULL,
    description TEXT,
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    unit_price_cents INTEGER NOT NULL CHECK (unit_price_cents >= 0),
    amount_cents INTEGER NOT NULL CHECK (amount_cents >= 0),
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (order_id) REFERENCES repair_order(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS part (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    part_no TEXT NOT NULL UNIQUE,
    name TEXT NOT NULL,
    specification TEXT,
    unit TEXT NOT NULL,
    sale_price_cents INTEGER NOT NULL CHECK (sale_price_cents >= 0),
    stock_quantity INTEGER NOT NULL DEFAULT 0 CHECK (stock_quantity >= 0),
    min_stock INTEGER NOT NULL DEFAULT 0 CHECK (min_stock >= 0),
    enabled INTEGER NOT NULL DEFAULT 1,
    version INTEGER NOT NULL DEFAULT 0,
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS material_requisition (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    requisition_no TEXT NOT NULL UNIQUE,
    order_id INTEGER NOT NULL,
    applicant_id INTEGER NOT NULL,
    status TEXT NOT NULL,
    remark TEXT,
    issued_by INTEGER,
    issued_at TEXT,
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (order_id) REFERENCES repair_order(id),
    FOREIGN KEY (applicant_id) REFERENCES sys_user(id),
    FOREIGN KEY (issued_by) REFERENCES sys_user(id)
);

CREATE TABLE IF NOT EXISTS material_requisition_item (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    requisition_id INTEGER NOT NULL,
    part_id INTEGER NOT NULL,
    requested_quantity INTEGER NOT NULL CHECK (requested_quantity > 0),
    issued_quantity INTEGER NOT NULL DEFAULT 0 CHECK (issued_quantity >= 0),
    returned_quantity INTEGER NOT NULL DEFAULT 0 CHECK (returned_quantity >= 0),
    unit_price_cents INTEGER NOT NULL CHECK (unit_price_cents >= 0),
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (requisition_id) REFERENCES material_requisition(id) ON DELETE CASCADE,
    FOREIGN KEY (part_id) REFERENCES part(id)
);

CREATE TABLE IF NOT EXISTS inventory_transaction (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    transaction_no TEXT NOT NULL UNIQUE,
    part_id INTEGER NOT NULL,
    requisition_item_id INTEGER,
    transaction_type TEXT NOT NULL,
    change_quantity INTEGER NOT NULL,
    before_quantity INTEGER NOT NULL,
    after_quantity INTEGER NOT NULL,
    operator_id INTEGER NOT NULL,
    remark TEXT,
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (part_id) REFERENCES part(id),
    FOREIGN KEY (requisition_item_id) REFERENCES material_requisition_item(id),
    FOREIGN KEY (operator_id) REFERENCES sys_user(id)
);

CREATE TABLE IF NOT EXISTS quality_inspection (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    order_id INTEGER NOT NULL,
    inspector_id INTEGER NOT NULL,
    result TEXT NOT NULL,
    remark TEXT NOT NULL,
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (order_id) REFERENCES repair_order(id),
    FOREIGN KEY (inspector_id) REFERENCES sys_user(id)
);

CREATE TABLE IF NOT EXISTS settlement (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    settlement_no TEXT NOT NULL UNIQUE,
    order_id INTEGER NOT NULL UNIQUE,
    labor_amount_cents INTEGER NOT NULL CHECK (labor_amount_cents >= 0),
    parts_amount_cents INTEGER NOT NULL CHECK (parts_amount_cents >= 0),
    total_amount_cents INTEGER NOT NULL CHECK (total_amount_cents >= 0),
    status TEXT NOT NULL,
    payment_method TEXT,
    paid_at TEXT,
    cashier_id INTEGER NOT NULL,
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (order_id) REFERENCES repair_order(id),
    FOREIGN KEY (cashier_id) REFERENCES sys_user(id)
);

CREATE TABLE IF NOT EXISTS work_order_log (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    order_id INTEGER NOT NULL,
    from_status TEXT,
    to_status TEXT NOT NULL,
    operator_id INTEGER NOT NULL,
    action TEXT NOT NULL,
    remark TEXT,
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (order_id) REFERENCES repair_order(id) ON DELETE CASCADE,
    FOREIGN KEY (operator_id) REFERENCES sys_user(id)
);

CREATE TABLE IF NOT EXISTS sys_audit_log (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    operator_id INTEGER,
    operator_username TEXT,
    module TEXT NOT NULL,
    action TEXT NOT NULL,
    http_method TEXT NOT NULL,
    request_uri TEXT NOT NULL,
    client_ip TEXT,
    success INTEGER NOT NULL DEFAULT 1,
    error_message TEXT,
    duration_ms INTEGER NOT NULL DEFAULT 0,
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS work_order_attachment (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    order_id INTEGER NOT NULL,
    file_name TEXT NOT NULL,
    content_type TEXT,
    size_bytes INTEGER NOT NULL DEFAULT 0 CHECK (size_bytes >= 0),
    object_key TEXT NOT NULL UNIQUE,
    uploader_id INTEGER NOT NULL,
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (order_id) REFERENCES repair_order(id) ON DELETE CASCADE,
    FOREIGN KEY (uploader_id) REFERENCES sys_user(id)
);

CREATE INDEX IF NOT EXISTS idx_appointment_owner ON appointment(owner_id, status);
CREATE INDEX IF NOT EXISTS idx_order_owner ON repair_order(owner_id, status);
CREATE INDEX IF NOT EXISTS idx_order_technician ON repair_order(technician_id, status);
CREATE INDEX IF NOT EXISTS idx_repair_item_order ON repair_item(order_id);
CREATE INDEX IF NOT EXISTS idx_requisition_order ON material_requisition(order_id, status);
CREATE INDEX IF NOT EXISTS idx_requisition_item_part ON material_requisition_item(part_id);
CREATE INDEX IF NOT EXISTS idx_inventory_part ON inventory_transaction(part_id, created_at);
CREATE INDEX IF NOT EXISTS idx_quality_order ON quality_inspection(order_id, created_at);
CREATE INDEX IF NOT EXISTS idx_work_log_order ON work_order_log(order_id, created_at);
CREATE INDEX IF NOT EXISTS idx_audit_log_created ON sys_audit_log(created_at, operator_username, module);
CREATE INDEX IF NOT EXISTS idx_attachment_order ON work_order_attachment(order_id, created_at);

CREATE TABLE IF NOT EXISTS verification_code (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    biz_type TEXT NOT NULL,
    biz_id INTEGER NOT NULL,
    code TEXT NOT NULL UNIQUE,
    status TEXT NOT NULL,
    expire_at TEXT,
    used_at TEXT,
    used_by INTEGER,
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (used_by) REFERENCES sys_user(id)
);

CREATE INDEX IF NOT EXISTS idx_verification_biz ON verification_code(biz_type, biz_id, status);

CREATE TABLE IF NOT EXISTS notification_mail (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    biz_type TEXT NOT NULL,
    biz_id INTEGER,
    recipient TEXT,
    subject TEXT NOT NULL,
    content TEXT,
    status TEXT NOT NULL,
    error_message TEXT,
    sent_at TEXT,
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_notification_mail_biz ON notification_mail(biz_type, biz_id, created_at);
