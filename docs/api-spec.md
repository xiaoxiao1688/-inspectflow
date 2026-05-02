# API Draft

Base URL: `/api/v1`

Common response:

```json
{
  "code": 0,
  "message": "ok",
  "data": {}
}
```

## 1. Auth

### Login

`POST /auth/login`

```json
{
  "username": "admin",
  "password": "123456"
}
```

### Current user

`GET /auth/me`

Header:

`Authorization: Bearer <token>`

## 2. Assets

### Create asset

`POST /assets`

```json
{
  "name": "Office Printer",
  "code": "ASSET-001",
  "category": "PRINTER",
  "location": "3F Finance Area",
  "ownerUserId": 101
}
```

### List assets

`GET /assets?keyword=printer`

## 3. Work Orders

### Create work order

`POST /work-orders`

```json
{
  "assetId": 1,
  "sourceRecordId": 0,
  "title": "Printer cannot connect",
  "priority": "HIGH",
  "description": "Print jobs are stuck"
}
```

### List work orders

`GET /work-orders?status=PENDING_PROCESS&keyword=printer`

### Work order detail

`GET /work-orders/{id}`

### Work order flow logs

`GET /work-orders/{id}/logs?page=1&size=20`

Query parameters:
- `page`: 页码，从 1 开始，默认 1
  - 参数校验：page < 1 时返回错误码 4001
- `size`: 每页数量，默认 20
  - 合法范围：1-100
  - 参数校验：size < 1 或 size > 100 时返回错误码 4002

**权限说明**：与工单详情接口权限一致，不可越权访问
- `TENANT_ADMIN` / `AUDITOR`: 可查看租户内所有工单日志
- `MAINTAINER`: 仅可查看分配给自己的工单日志
- 普通用户: 仅可查看自己报告的工单日志
- 越权访问返回 "work order not found"（不泄露工单存在信息）

**响应字段说明**:

| 字段 | 类型 | 说明 |
|------|------|------|
| `data.records` | Array | 日志列表 |
| `data.records[].id` | Long | 日志 ID |
| `data.records[].actionType` | String | 操作类型：CREATE/ASSIGN/ACCEPT/COMPLETE/REVIEW 等 |
| `data.records[].operatorUserId` | Long | 操作人用户 ID，系统自动操作时可为 null |
| `data.records[].operatorNickname` | String | 操作人昵称 |
| `data.records[].fromStatus` | String | 流转前状态 |
| `data.records[].toStatus` | String | 流转后状态 |
| `data.records[].remark` | String | 操作备注 |
| `data.records[].createdAt` | DateTime | 操作时间 |
| `data.total` | Long | 总记录数 |
| `data.size` | Integer | 每页数量 |
| `data.current` | Integer | 当前页码 |
| `data.pages` | Integer | 总页数 |

**operatorNickname 兜底逻辑**:
- 当 operatorUserId 为 null 时：operatorNickname 为 null
- 当用户不存在时：返回 `"用户-{operatorUserId}"`（如 "用户-999999"）
- 当用户昵称空白时：返回 `"用户-{operatorUserId}"`

Response:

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
        "operatorNickname": "普通用户小李",
        "fromStatus": null,
        "toStatus": "PENDING_ASSIGN",
        "remark": "manual create",
        "createdAt": "2024-01-15T10:30:00"
      },
      {
        "id": 2,
        "actionType": "ASSIGN",
        "operatorUserId": 1,
        "operatorNickname": "系统管理员",
        "fromStatus": "PENDING_ASSIGN",
        "toStatus": "PENDING_PROCESS",
        "remark": "Assign to facilities maintainer",
        "createdAt": "2024-01-15T11:00:00"
      },
      {
        "id": 3,
        "actionType": "SYSTEM_AUTO",
        "operatorUserId": 999999,
        "operatorNickname": "用户-999999",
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

日志排序：按操作时间 `createdAt` 升序排列

### Assign work order

`POST /work-orders/{id}/assign`

```json
{
  "assigneeUserId": 2,
  "remark": "Assign to facilities maintainer"
}
```

### Accept work order

`POST /work-orders/{id}/accept`

### Complete work order

`POST /work-orders/{id}/complete`

```json
{
  "processRemark": "Reinstalled the printer driver",
  "attachments": [
    "https://oss.example.com/repair.jpg"
  ]
}
```

### Review work order

`POST /work-orders/{id}/review`

```json
{
  "approved": true,
  "remark": "Reviewed and approved"
}
```

## 4. Report

### Dashboard

`GET /reports/dashboard`

Suggested fields:

- pending work order count
- new work order count today
- done work order count today
- overdue work order count
- total asset count

## 5. Roles

- `TENANT_ADMIN`: create asset, assign ticket, review ticket, view dashboard
- `MAINTAINER`: accept and complete ticket
- `AUDITOR`: review ticket, view dashboard
- authenticated users: create ticket, view own flow in later iterations

## 6. Data Scope

- `TENANT_ADMIN` and `AUDITOR`: can view all work orders in the tenant
- `MAINTAINER`: can only view assigned work orders
- normal authenticated users: can only view work orders created by themselves
