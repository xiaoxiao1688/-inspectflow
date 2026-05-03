CREATE DATABASE IF NOT EXISTS inspect_flow DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE inspect_flow;

CREATE TABLE tenant (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(64) NOT NULL,
    code VARCHAR(64) NOT NULL UNIQUE,
    status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE user_account (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    username VARCHAR(64) NOT NULL,
    password_hash VARCHAR(128) NOT NULL,
    nickname VARCHAR(64) NOT NULL,
    mobile VARCHAR(32),
    status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_tenant_username (tenant_id, username)
);

CREATE TABLE role (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    role_code VARCHAR(64) NOT NULL,
    role_name VARCHAR(64) NOT NULL,
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_tenant_role_code (tenant_id, role_code)
);

CREATE TABLE user_role (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_role (user_id, role_id)
);

CREATE TABLE project (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    name VARCHAR(128) NOT NULL,
    code VARCHAR(64) NOT NULL,
    address VARCHAR(255),
    status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_tenant_project_code (tenant_id, code)
);

CREATE TABLE asset (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    name VARCHAR(128) NOT NULL,
    code VARCHAR(64) NOT NULL,
    category VARCHAR(32) NOT NULL,
    location VARCHAR(255),
    owner_user_id BIGINT,
    status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
    needs_calibration TINYINT NOT NULL DEFAULT 0,
    calibration_due_date DATE,
    certificate_number VARCHAR(64),
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_tenant_asset_code (tenant_id, code)
);

CREATE TABLE work_order (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    project_id BIGINT NOT NULL,
    asset_id BIGINT,
    source_record_id BIGINT,
    order_no VARCHAR(64) NOT NULL,
    title VARCHAR(128) NOT NULL,
    description VARCHAR(1000),
    priority VARCHAR(16) NOT NULL DEFAULT 'MEDIUM',
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING_ASSIGN',
    reporter_user_id BIGINT,
    assignee_user_id BIGINT,
    accepted_at DATETIME,
    completed_at DATETIME,
    reviewed_at DATETIME,
    compliance_risk TINYINT NOT NULL DEFAULT 0,
    compliance_risk_reason VARCHAR(500),
    compliance_reviewed_at DATETIME,
    compliance_reviewer_user_id BIGINT,
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_tenant_order_no (tenant_id, order_no),
    KEY idx_work_order_query (tenant_id, project_id, assignee_user_id, status),
    KEY idx_work_order_compliance (tenant_id, compliance_risk)
);

CREATE TABLE work_order_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    work_order_id BIGINT NOT NULL,
    action_type VARCHAR(32) NOT NULL,
    operator_user_id BIGINT NOT NULL,
    from_status VARCHAR(32),
    to_status VARCHAR(32),
    remark VARCHAR(500),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_order_log (work_order_id, created_at)
);

CREATE TABLE work_order_comment (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    work_order_id BIGINT NOT NULL,
    commenter_user_id BIGINT NOT NULL,
    content VARCHAR(1000) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_order_comment (work_order_id, created_at)
);

CREATE TABLE file_asset (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    biz_type VARCHAR(32) NOT NULL,
    biz_id BIGINT NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    file_url VARCHAR(500) NOT NULL,
    file_type VARCHAR(32),
    file_size BIGINT,
    created_by BIGINT,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_file_asset_biz (tenant_id, biz_type, biz_id)
);

CREATE TABLE notify_message (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    receiver_user_id BIGINT NOT NULL,
    channel VARCHAR(16) NOT NULL,
    template_code VARCHAR(64) NOT NULL,
    biz_type VARCHAR(32) NOT NULL,
    biz_id BIGINT NOT NULL,
    send_status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    send_time DATETIME,
    fail_reason VARCHAR(255),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_notify_receiver (tenant_id, receiver_user_id, send_status)
);

CREATE TABLE metrology_accuracy_event (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    event_chain_id VARCHAR(64) NOT NULL,
    asset_id BIGINT NOT NULL,
    trigger_type VARCHAR(32) NOT NULL,
    trigger_reason VARCHAR(500) NOT NULL,
    time_window_start DATETIME,
    time_window_end DATETIME,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    total_impacted_records INT NOT NULL DEFAULT 0,
    resolved_records INT NOT NULL DEFAULT 0,
    resolved_at DATETIME,
    resolved_by BIGINT,
    remark VARCHAR(1000),
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_event_chain_id (tenant_id, event_chain_id),
    KEY idx_event_asset (tenant_id, asset_id),
    KEY idx_event_status (tenant_id, status)
);

CREATE TABLE impacted_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    event_id BIGINT NOT NULL,
    event_chain_id VARCHAR(64) NOT NULL,
    record_type VARCHAR(32) NOT NULL,
    record_id BIGINT NOT NULL,
    credibility_flag VARCHAR(32) NOT NULL DEFAULT 'QUESTIONABLE',
    review_status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    is_work_order_frozen TINYINT NOT NULL DEFAULT 0,
    recheck_task_id BIGINT,
    original_status VARCHAR(32),
    resolved_at DATETIME,
    resolved_by BIGINT,
    resolve_remark VARCHAR(1000),
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_impacted_event (event_id),
    KEY idx_impacted_chain (tenant_id, event_chain_id),
    KEY idx_impacted_record (tenant_id, record_type, record_id),
    KEY idx_impacted_review (tenant_id, review_status)
);

ALTER TABLE inspection_record
ADD COLUMN event_chain_id VARCHAR(64) NULL,
ADD COLUMN credibility_flag VARCHAR(32) NOT NULL DEFAULT 'NORMAL',
ADD COLUMN review_status VARCHAR(32) NOT NULL DEFAULT 'NONE',
ADD KEY idx_inspection_chain (tenant_id, event_chain_id);

ALTER TABLE work_order
ADD COLUMN event_chain_id VARCHAR(64) NULL,
ADD COLUMN credibility_flag VARCHAR(32) NOT NULL DEFAULT 'NORMAL',
ADD COLUMN review_status VARCHAR(32) NOT NULL DEFAULT 'NONE',
ADD COLUMN is_frozen TINYINT NOT NULL DEFAULT 0,
ADD KEY idx_work_order_chain (tenant_id, event_chain_id);
