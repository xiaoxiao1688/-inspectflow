# API Draft 1.0

Base URL: `/api/v1`

Common response:

```json
{
  "code": 0,
  "message": "ok",
  "data": {}
}
```

Common error codes:

- `4000`: business error
- `4001`: request validation error, or `page < 1`
- `4002`: `size` is out of range, valid range is `1-100`
- `4030`: no permission to process this work order
- `4031`: work order is assigned to another maintainer
- `5000`: internal server error

## 1. Health

### Health check

`GET /health`

Success response:

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "service": "inspectflow-backend",
    "status": "UP"
  }
}
```

## 2. Auth

### Login

`POST /auth/login`

Request body:

```json
{
  "username": "admin",
  "password": "123456"
}
```

Success response:

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "token": "mock-jwt-token",
    "userId": 1,
    "nickname": "System Admin",
    "roles": [
      "TENANT_ADMIN"
    ]
  }
}
```

### Current user

`GET /auth/me`

Header:

`Authorization: Bearer <token>`

Returns the current authenticated user object from the security context.

## 3. Assets

### Create asset

`POST /assets`

Permission:

- `TENANT_ADMIN` only

Request body:

```json
{
  "name": "Office Printer",
  "code": "ASSET-001",
  "category": "PRINTER",
  "location": "3F Finance Area",
  "ownerUserId": 101
}
```

Success response:

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "id": 1,
    "name": "Office Printer",
    "code": "ASSET-001",
    "category": "PRINTER",
    "location": "3F Finance Area",
    "ownerUserId": 101,
    "status": "ACTIVE"
  }
}
```

### List assets

`GET /assets?keyword=printer`

Returns a list of assets matching the optional keyword.

## 4. Work Orders

### Create work order

`POST /work-orders`

Request body:

```json
{
  "assetId": 1,
  "sourceRecordId": 0,
  "title": "Printer cannot connect",
  "priority": "HIGH",
  "description": "Print jobs are stuck"
}
```

Success response:

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "id": 10,
    "orderNo": "WO20240115103000123",
    "assetId": 1,
    "title": "Printer cannot connect",
    "description": "Print jobs are stuck",
    "priority": "HIGH",
    "status": "PENDING_ASSIGN",
    "assigneeUserId": null
  }
}
```

### List work orders

`GET /work-orders?status=PENDING_PROCESS&keyword=printer`

Permission:

- `TENANT_ADMIN` / `AUDITOR`: can view all work orders in the tenant
- `MAINTAINER`: can view assigned work orders
- `USER`: can view work orders reported by self

### Work order detail

`GET /work-orders/{id}`

Permission scope is the same as work order list.

### Work order flow logs

`GET /work-orders/{id}/logs?page=1&size=20`

Query parameters:

- `page`: starts from `1`, default `1`
- `size`: default `20`, valid range `1-100`

Validation rules:

- `page < 1`: returns error code `4001`
- `size < 1` or `size > 100`: returns error code `4002`

Permission:

- `TENANT_ADMIN` / `AUDITOR`: can view all tenant work order logs
- `MAINTAINER`: can view logs of assigned work orders
- `USER`: can view logs of work orders reported by self
- Unauthorized access returns `work order not found` to avoid leaking existence

Response fields:

| Field | Type | Description |
|------|------|------|
| `data.records` | Array | Log list |
| `data.records[].id` | Long | Log ID |
| `data.records[].actionType` | String | Action type, such as `CREATE`, `ASSIGN`, `ACCEPT`, `COMPLETE`, `REVIEW` |
| `data.records[].operatorUserId` | Long | Operator user ID, may be `null` |
| `data.records[].operatorNickname` | String | Operator nickname, may be `null` |
| `data.records[].fromStatus` | String | Previous status |
| `data.records[].toStatus` | String | New status |
| `data.records[].remark` | String | Operation remark |
| `data.records[].createdAt` | DateTime | Operation time |
| `data.total` | Long | Total records |
| `data.size` | Integer | Page size |
| `data.current` | Integer | Current page |
| `data.pages` | Integer | Total pages |

`operatorNickname` rules:

- When `operatorUserId` is `null`, `operatorNickname` is `null`
- When the user does not exist, `operatorNickname` is `null`
- When the user nickname is blank, `operatorNickname` is `null`
- Only return the actual nickname when the user exists and the nickname is non-blank

Success response:

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "records": [
      {
        "id": 1,
        "actionType": "CREATE",
        "operatorUserId": 101,
        "operatorNickname": "Reporter Li",
        "fromStatus": null,
        "toStatus": "PENDING_ASSIGN",
        "remark": "manual create",
        "createdAt": "2024-01-15T10:30:00"
      },
      {
        "id": 2,
        "actionType": "ASSIGN",
        "operatorUserId": 1,
        "operatorNickname": "System Admin",
        "fromStatus": "PENDING_ASSIGN",
        "toStatus": "PENDING_PROCESS",
        "remark": "Assign to facilities maintainer",
        "createdAt": "2024-01-15T11:00:00"
      },
      {
        "id": 3,
        "actionType": "SYSTEM_AUTO",
        "operatorUserId": 999999,
        "operatorNickname": null,
        "fromStatus": "PROCESSING",
        "toStatus": "DONE",
        "remark": "system auto process",
        "createdAt": "2024-01-15T12:00:00"
      }
    ],
    "total": 5,
    "size": 20,
    "current": 1,
    "pages": 1
  }
}
```

Sort order:

- Logs are ordered by `createdAt` ascending

### Assign work order

`POST /work-orders/{id}/assign`

Permission:

- `TENANT_ADMIN` only

Request body:

```json
{
  "assigneeUserId": 2,
  "remark": "Assign to facilities maintainer"
}
```

### Accept work order

`POST /work-orders/{id}/accept`

Permission:

- `TENANT_ADMIN`
- `MAINTAINER`

### Complete work order

`POST /work-orders/{id}/complete`

Permission:

- `TENANT_ADMIN`
- `MAINTAINER`

Request body:

```json
{
  "processRemark": "Reinstalled the printer driver",
  "attachments": [
    "https://oss.example.com/repair.jpg"
  ]
}
```

Note:

- `processRemark` is written into the work order log remark
- `processRemark` is not written back into the work order `description`

### Review work order

`POST /work-orders/{id}/review`

Permission:

- `TENANT_ADMIN`
- `AUDITOR`

Request body:

```json
{
  "approved": true,
  "remark": "Reviewed and approved"
}
```

### Create work order comment

`POST /work-orders/{id}/comments`

Creates a comment on a work order. Comment content is stored independently and is not written back into the work order `description`.

Permission:

- `TENANT_ADMIN` / `AUDITOR`: can comment on any work order in the tenant
- `MAINTAINER`: can comment on assigned work orders
- `USER`: can comment on work orders reported by self
- Unauthorized access returns `work order not found`

Request body:

```json
{
  "content": "When can this issue be fixed?"
}
```

Request field rules:

| Field | Type | Required | Description |
|------|------|------|------|
| `content` | String | Yes | Comment content, cannot be blank, max length `1000` |

Success response:

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "id": 1,
    "workOrderId": 10,
    "commenterUserId": 101,
    "commenterNickname": "Reporter Li",
    "content": "When can this issue be fixed?",
    "createdAt": "2024-01-15T10:30:00"
  }
}
```

Validation error example, blank content:

```json
{
  "code": 4001,
  "message": "content cannot be blank",
  "data": null
}
```

Validation error example, content too long:

```json
{
  "code": 4001,
  "message": "content must be at most 1000 characters",
  "data": null
}
```

### List work order comments

`GET /work-orders/{id}/comments?page=1&size=20`

Query parameters:

- `page`: starts from `1`, default `1`
- `size`: default `20`, valid range `1-100`

Validation rules:

- `page < 1`: returns error code `4001`
- `size < 1` or `size > 100`: returns error code `4002`

Permission:

- `TENANT_ADMIN` / `AUDITOR`: can view any work order comments in the tenant
- `MAINTAINER`: can view comments of assigned work orders
- `USER`: can view comments of work orders reported by self
- Unauthorized access returns `work order not found`

Response fields:

| Field | Type | Description |
|------|------|------|
| `data.records` | Array | Comment list |
| `data.records[].id` | Long | Comment ID |
| `data.records[].workOrderId` | Long | Work order ID |
| `data.records[].commenterUserId` | Long | Commenter user ID |
| `data.records[].commenterNickname` | String | Commenter nickname, may be `null` |
| `data.records[].content` | String | Comment content |
| `data.records[].createdAt` | DateTime | Creation time |
| `data.total` | Long | Total records |
| `data.size` | Integer | Page size |
| `data.current` | Integer | Current page |
| `data.pages` | Integer | Total pages |

`commenterNickname` rules:

- When the user does not exist, `commenterNickname` is `null`
- When the user nickname is blank, `commenterNickname` is `null`
- Only return the actual nickname when the user exists and the nickname is non-blank

Success response:

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "records": [
      {
        "id": 1,
        "workOrderId": 10,
        "commenterUserId": 101,
        "commenterNickname": "Reporter Li",
        "content": "When can this issue be fixed?",
        "createdAt": "2024-01-15T10:30:00"
      },
      {
        "id": 2,
        "workOrderId": 10,
        "commenterUserId": 2,
        "commenterNickname": "Maintainer Wang",
        "content": "A maintainer has been scheduled and will handle it this afternoon.",
        "createdAt": "2024-01-15T11:00:00"
      },
      {
        "id": 3,
        "workOrderId": 10,
        "commenterUserId": 1,
        "commenterNickname": "System Admin",
        "content": "Confirmed. Please wait for the repair update.",
        "createdAt": "2024-01-15T11:30:00"
      }
    ],
    "total": 3,
    "size": 20,
    "current": 1,
    "pages": 1
  }
}
```

Sort order:

- Comments are ordered by `createdAt` ascending

## 5. Reports

### Dashboard

`GET /reports/dashboard`

Permission:

- `TENANT_ADMIN`
- `AUDITOR`

Success response:

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "pendingWorkOrderCount": 12,
    "newWorkOrderCount": 5,
    "doneWorkOrderCount": 8,
    "overdueWorkOrderCount": 2,
    "totalAssetCount": 36
  }
}
```
