USE inspect_flow;

INSERT INTO tenant (id, name, code, status, deleted)
VALUES (1, 'Demo Tenant', 'demo', 'ENABLED', 0);

INSERT INTO user_account (id, tenant_id, username, password_hash, nickname, mobile, status, deleted)
VALUES
    (1, 1, 'admin', '{noop}123456', 'Admin', '13800000000', 'ENABLED', 0),
    (2, 1, 'maintainer01', '{noop}123456', 'Maintainer A', '13800000001', 'ENABLED', 0);

INSERT INTO role (id, tenant_id, role_code, role_name, deleted)
VALUES
    (1, 1, 'TENANT_ADMIN', 'Tenant Admin', 0),
    (2, 1, 'MAINTAINER', 'Maintainer', 0);

INSERT INTO user_role (tenant_id, user_id, role_id)
VALUES
    (1, 1, 1),
    (1, 2, 2);

INSERT INTO project (id, tenant_id, name, code, address, status, deleted)
VALUES (1, 1, 'Main Office', 'PROJECT_A', 'Shanghai', 'ENABLED', 0);

INSERT INTO asset (id, tenant_id, name, code, category, location, owner_user_id, status, deleted)
VALUES
    (1, 1, 'Office Printer', 'ASSET_001', 'PRINTER', '3F Finance Area', 2, 'ENABLED', 0),
    (2, 1, 'Meeting Room Projector', 'ASSET_002', 'PROJECTOR', '8F Room A', 2, 'ENABLED', 0);

INSERT INTO work_order (id, tenant_id, project_id, asset_id, source_record_id, order_no, title, description, priority, status, reporter_user_id, assignee_user_id, deleted)
VALUES
    (1, 1, 1, 1, NULL, 'WO202604280001', 'Printer cannot connect', 'Print jobs are stuck', 'HIGH', 'PENDING_PROCESS', 1, 2, 0);
