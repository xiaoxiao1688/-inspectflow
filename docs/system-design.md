# System Design

## 1. Positioning

System name: `InspectFlow`

Target users:

- internal IT support teams
- facilities maintenance teams
- chain store operations teams

Goal:

- provide a web portal for repair request, dispatch, processing, and review
- provide backend capability for asset registry, permissions, audit trail, and reporting

## 2. MVP Scope

### Roles

- `SUPER_ADMIN`
- `TENANT_ADMIN`
- `USER`
- `MAINTAINER`
- `AUDITOR`

### Business flow

1. Admin creates assets
2. User submits repair tickets and can bind an asset
3. Admin assigns tickets
4. Maintainer accepts and processes tickets
5. Auditor reviews and closes tickets
6. Admin checks dashboard and asset history

## 3. Modules

- `auth`
- `tenant`
- `asset`
- `workorder`
- `file`
- `notify`
- `report`

## 4. Key Design

### Multi-tenant

- all business tables contain `tenant_id`
- default queries are tenant-scoped

### RBAC

- one user can have multiple roles
- actions are protected by role and data scope

### Work order state machine

- `PENDING_ASSIGN`
- `PENDING_PROCESS`
- `PROCESSING`
- `PENDING_REVIEW`
- `DONE`
- `CLOSED`
- `CANCELED`

### Asset registry

- every asset has a unique code
- assets keep category, location, owner, and status
- work orders can link to assets

### Audit

- write action logs for key transitions
- track operator, time, from status, to status, and remark

## 5. Non-functional

- unified authentication
- idempotent core actions
- file upload support
- consistent datetime handling
- soft delete with `deleted`

## 6. Iterations

### Phase 1

- login
- asset management
- work order creation
- ticket assignment and processing
- dashboard

### Phase 2

- notifications
- SLA reminders
- export

### Phase 3

- QR code for assets
- knowledge base suggestions
- AI ticket summary
