# InspectFlow

`InspectFlow` is now positioned as a pure web-based repair ticket system for internal IT support, facilities, and store operations.

This repository currently includes:

- MVP scope
- database schema
- API draft
- Spring Boot backend scaffold

## MVP

The first version focuses on a small but complete loop:

- user login
- asset registry
- create repair tickets
- assign tickets
- process tickets
- review and close tickets
- dashboard statistics

## Tech Stack

- `Spring Boot 3`
- `MyBatis-Plus`
- `MySQL 8`
- `Redis`
- `JWT`

## Structure

- `docs/system-design.md`
- `docs/api-spec.md`
- `docs/database.sql`
- `docs/demo-data.sql`
- `backend/`

## Next

1. Install `JDK 17` and `Maven 3.9+`
2. Initialize the database with `docs/database.sql`
3. Import `docs/demo-data.sql`
4. Continue implementation from `auth`, `asset`, `work-order`, and `report`

## Demo Accounts

- `admin / 123456`
- `maintainer01 / 123456`

## Current Flow

1. Login via `/api/v1/auth/login`
2. Use `Bearer <token>` to access protected APIs
3. Admin creates assets and assigns work orders
4. Maintainer accepts and completes work orders
5. Admin or auditor reviews and closes work orders

## Java Environment

The backend now includes a Java-friendly equivalent of a Python virtual environment:

- `backend/mvnw` and `backend/mvnw.cmd`
- pinned Java version files: `backend/.java-version` and `backend/.sdkmanrc`
- runtime config via environment variables

Use local wrapper:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Build jar:

```powershell
cd backend
.\mvnw.cmd clean package
```

`JAVA_HOME` still needs to point to JDK 17.

Helper scripts:

```powershell
cd backend
.\start-local.ps1
.\build-local.ps1
.\test-local.ps1
```

Local dependencies expected:

- MySQL 8 on `127.0.0.1:3306`
- Redis on `127.0.0.1:6379`

Override config when needed:

```powershell
$env:DB_URL="jdbc:mysql://127.0.0.1:3306/inspect_flow?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai"
$env:DB_USERNAME="root"
$env:DB_PASSWORD="root"
$env:REDIS_HOST="127.0.0.1"
$env:REDIS_PORT="6379"
```
