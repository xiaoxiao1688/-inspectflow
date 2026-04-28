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
