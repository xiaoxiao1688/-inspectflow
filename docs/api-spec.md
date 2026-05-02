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

### Create work order comment

`POST /work-orders/{id}/comments`

用于在工单上添加评论，报修人、维修员、管理员都可以对有权限访问的工单添加评论。评论内容独立存储，不会写回工单 description 字段。

Request body:

```json
{
  "content": "请问这个问题什么时候能修好？"
}
```

**请求字段说明**:

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `content` | String | 是 | 评论内容，不能为空，最大 1000 字符 |

**权限说明**：与工单详情接口权限一致，不可越权操作
- `TENANT_ADMIN` / `AUDITOR`: 可对任意工单添加评论
- `MAINTAINER`: 仅可对分配给自己的工单添加评论
- 普通用户: 仅可对自己报告的工单添加评论
- 越权操作返回 "work order not found"（不泄露工单存在信息）

**响应字段说明**:

| 字段 | 类型 | 说明 |
|------|------|------|
| `data.id` | Long | 评论 ID |
| `data.workOrderId` | Long | 工单 ID |
| `data.commenterUserId` | Long | 评论人用户 ID |
| `data.commenterNickname` | String | 评论人昵称 |
| `data.content` | String | 评论内容 |
| `data.createdAt` | DateTime | 评论创建时间 |

Success Response (HTTP 200):

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "id": 1,
    "workOrderId": 10,
    "commenterUserId": 101,
    "commenterNickname": "普通用户小李",
    "content": "请问这个问题什么时候能修好？",
    "createdAt": "2024-01-15T10:30:00"
  }
}
```

Error Response - Invalid content (HTTP 400):

```json
{
  "code": 4001,
  "message": "content cannot be blank",
  "data": null
}
```

### List work order comments

`GET /work-orders/{id}/comments?page=1&size=20`

分页查询工单的评论列表。

Query parameters:
- `page`: 页码，从 1 开始，默认 1
  - 参数校验：page < 1 时返回错误码 4001
- `size`: 每页数量，默认 20
  - 合法范围：1-100
  - 参数校验：size < 1 或 size > 100 时返回错误码 4002

**权限说明**：与工单详情接口权限一致，不可越权访问
- `TENANT_ADMIN` / `AUDITOR`: 可查看任意工单的评论
- `MAINTAINER`: 仅可查看分配给自己的工单的评论
- 普通用户: 仅可查看自己报告的工单的评论
- 越权访问返回 "work order not found"（不泄露工单存在信息）

**响应字段说明**:

| 字段 | 类型 | 说明 |
|------|------|------|
| `data.records` | Array | 评论列表 |
| `data.records[].id` | Long | 评论 ID |
| `data.records[].workOrderId` | Long | 工单 ID |
| `data.records[].commenterUserId` | Long | 评论人用户 ID |
| `data.records[].commenterNickname` | String | 评论人昵称 |
| `data.records[].content` | String | 评论内容 |
| `data.records[].createdAt` | DateTime | 评论创建时间 |
| `data.total` | Long | 总记录数 |
| `data.size` | Integer | 每页数量 |
| `data.current` | Integer | 当前页码 |
| `data.pages` | Integer | 总页数 |

**commenterNickname 规则**:
- 当用户不存在时：commenterNickname 为 null
- 当用户昵称空白时：commenterNickname 为 null
- 当用户存在且昵称有效时：返回实际昵称

Success Response (HTTP 200):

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
        "commenterNickname": "普通用户小李",
        "content": "请问这个问题什么时候能修好？",
        "createdAt": "2024-01-15T10:30:00"
      },
      {
        "id": 2,
        "workOrderId": 10,
        "commenterUserId": 2,
        "commenterNickname": "维修人员小王",
        "content": "我们已经安排维修人员，预计今天下午可以完成",
        "createdAt": "2024-01-15T11:00:00"
      },
      {
        "id": 3,
        "workOrderId": 10,
        "commenterUserId": 1,
        "commenterNickname": "系统管理员",
        "content": "已确认，请用户耐心等待",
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

评论排序：按创建时间 `createdAt` 升序排列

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
