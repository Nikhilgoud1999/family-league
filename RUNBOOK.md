# Family League – Step-by-Step Run & Test Guide

---

## Prerequisites

Make sure the following are installed on your machine:

| Tool | Check command | Required version |
|------|--------------|-----------------|
| Java | `java -version` | 17 or 21 |
| Maven | `/opt/homebrew/bin/mvn -version` | 3.9+ |
| PostgreSQL | `psql --version` | 14+ |

> Your machine already has **Java 21**, **Maven 3.9.15** (Homebrew), and **PostgreSQL 18** installed.

---

## Step 1 — Navigate to the project

```bash
cd /Users/nikhil/Desktop/session/technical/family-league
```

---

## Step 2 — Verify the .env file

The `.env` file already exists with the correct local settings.
Open it to confirm:

```bash
cat .env
```

You should see:

```
DB_URL=jdbc:postgresql://localhost:5432/familyleague
DB_USERNAME=nikhil
DB_PASSWORD=
JWT_SECRET=ZmFtaWx5bGVhZ3VlLXN1cGVyLXNlY3JldC1rZXktZm9yLWRldmVsb3BtZW50LW9ubHktMjAyNg==
```

If you ever clone this project fresh on another machine, copy the example first:

```bash
cp .env.example .env
# then edit .env with your DB credentials
```

---

## Step 3 — Verify PostgreSQL is running

```bash
pg_isready
```

Expected output:
```
/tmp:5432 - accepting connections
```

The `familyleague` database was already created. To confirm it exists:

```bash
psql -d postgres -c "\l" | grep familyleague
```

If it is missing, create it:

```bash
psql -d postgres -c "CREATE DATABASE familyleague OWNER nikhil;"
```

---

## Step 4 — Load environment variables

Every time you open a new terminal you must load the `.env` variables before running Maven:

```bash
export $(grep -v '^#' .env | xargs)
```

Verify they loaded:

```bash
echo $DB_URL
# jdbc:postgresql://localhost:5432/familyleague
```

---

## Step 5 — Run the unit tests

```bash
export JAVA_HOME=/opt/homebrew/Cellar/openjdk@21/21.0.11/libexec/openjdk.jdk/Contents/Home

/opt/homebrew/bin/mvn test
```

Expected output:

```
Tests run: 3, Failures: 0, Errors: 0  -- UserControllerTest
Tests run: 2, Failures: 0, Errors: 0  -- UserServiceTest
Tests run: 5, Failures: 0, Errors: 0
BUILD SUCCESS
```

| Test class | Tests | What is verified |
|------------|-------|-----------------|
| `UserServiceTest` | 2 | Business logic: create user, duplicate email rejection |
| `UserControllerTest` | 3 | HTTP layer: 201 on create, 422 on validation fail, 403 on wrong role |

---

## Step 6 — Start the application

```bash
export JAVA_HOME=/opt/homebrew/Cellar/openjdk@21/21.0.11/libexec/openjdk.jdk/Contents/Home
export $(grep -v '^#' .env | xargs)

/opt/homebrew/bin/mvn spring-boot:run
```

Watch the console. You should see these lines in order:

```
Flyway Community Edition 9.22.3 by Redgate
Database: jdbc:postgresql://localhost:5432/familyleague
Successfully validated 1 migration
Successfully applied 1 migration to schema "public", now at version v1
Tomcat started on port 8080 with context path '/api'
Started FamilyLeagueApplication in 2.7 seconds
```

The app is now live at: `http://localhost:8080/api`

---

## Step 7 — Open Swagger UI

Open your browser and go to:

```
http://localhost:8080/api/swagger-ui.html
```

You will see all available endpoints grouped by tag:
- **Authentication** — /auth/login, /auth/register
- **Users** — CRUD endpoints

You can execute every API directly from this page.

---

## Step 8 — Register your first user

Open a new terminal tab (keep the app running in the other tab).

```bash
curl -s -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "alice",
    "email": "alice@example.com",
    "password": "SecurePass1",
    "firstName": "Alice",
    "lastName": "Wonderland"
  }' | python3 -m json.tool
```

Expected response:

```json
{
  "success": true,
  "message": "Registration successful",
  "data": {
    "accessToken": "eyJhbGciOi...",
    "tokenType": "Bearer",
    "expiresIn": 86400000,
    "user": {
      "id": "...",
      "username": "alice",
      "email": "alice@example.com",
      "role": "USER",
      "active": true
    }
  }
}
```

> Self-registration always creates a `USER` role. Admin users must be promoted via the database (Step 11).

---

## Step 9 — Login and capture the JWT token

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "identifier": "alice@example.com",
    "password": "SecurePass1"
  }' | python3 -c "import sys,json; print(json.load(sys.stdin)['data']['accessToken'])")

echo $TOKEN
```

You should see a long JWT string printed. This token is valid for 24 hours.

---

## Step 10 — Test the USER role APIs

**Get your own profile:**

```bash
curl -s http://localhost:8080/api/v1/users/me \
  -H "Authorization: Bearer $TOKEN" \
  | python3 -m json.tool
```

**Try to create a user (should fail with 403 — USER role not allowed):**

```bash
curl -s -X POST http://localhost:8080/api/v1/users \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "username": "bob",
    "email": "bob@example.com",
    "password": "SecurePass1"
  }' | python3 -m json.tool
```

Expected response:

```json
{
  "success": false,
  "message": "Access denied"
}
```

**Try to list all users (should fail with 403):**

```bash
curl -s http://localhost:8080/api/v1/users \
  -H "Authorization: Bearer $TOKEN" \
  | python3 -m json.tool
```

---

## Step 11 — Promote alice to ADMIN

Open a new terminal tab and run:

```bash
psql -d familyleague -c "UPDATE users SET role = 'ADMIN' WHERE email = 'alice@example.com';"
```

Now login again to get a fresh token with the ADMIN role:

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "identifier": "alice@example.com",
    "password": "SecurePass1"
  }' | python3 -c "import sys,json; print(json.load(sys.stdin)['data']['accessToken'])")

echo "New token captured"
```

---

## Step 12 — Test the ADMIN role APIs

**Create a new user as ADMIN:**

```bash
curl -s -X POST http://localhost:8080/api/v1/users \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "username": "bob",
    "email": "bob@example.com",
    "password": "SecurePass1",
    "firstName": "Bob",
    "lastName": "Builder",
    "role": "USER"
  }' | python3 -m json.tool
```

Copy the `id` from the response — you will need it for update and delete.

---

**List all users with pagination:**

```bash
curl -s "http://localhost:8080/api/v1/users?page=0&size=10&sortBy=createdAt&sortDir=desc" \
  -H "Authorization: Bearer $TOKEN" \
  | python3 -m json.tool
```

Response includes:
- `content` — array of users
- `page`, `size`, `totalElements`, `totalPages` — pagination metadata

---

**Search users by name or email:**

```bash
curl -s "http://localhost:8080/api/v1/users?search=bob" \
  -H "Authorization: Bearer $TOKEN" \
  | python3 -m json.tool
```

---

**Get a specific user by ID:**

```bash
USER_ID="<paste-bob-uuid-here>"

curl -s "http://localhost:8080/api/v1/users/$USER_ID" \
  -H "Authorization: Bearer $TOKEN" \
  | python3 -m json.tool
```

---

**Update a user's profile:**

```bash
curl -s -X PUT "http://localhost:8080/api/v1/users/$USER_ID" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "firstName": "Robert",
    "lastName": "Builder Updated",
    "avatarUrl": "https://example.com/avatar.png"
  }' | python3 -m json.tool
```

---

**Soft-delete a user:**

```bash
curl -s -X DELETE "http://localhost:8080/api/v1/users/$USER_ID" \
  -H "Authorization: Bearer $TOKEN" \
  | python3 -m json.tool
```

Expected response:

```json
{
  "success": true,
  "message": "User deleted successfully"
}
```

The user is NOT removed from the database. The `is_deleted` flag is set to `true` and the user disappears from all queries.

Verify in the database:

```bash
psql -d familyleague -c "SELECT username, email, is_deleted FROM users WHERE email = 'bob@example.com';"
```

---

## Step 13 — Test validation errors

**Missing required field:**

```bash
curl -s -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "charlie"
  }' | python3 -m json.tool
```

Expected — 422 with field-level error messages:

```json
{
  "success": false,
  "message": "Validation failed",
  "data": {
    "email": "Email is required",
    "password": "Password is required"
  }
}
```

**Short password:**

```bash
curl -s -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "charlie",
    "email": "charlie@example.com",
    "password": "abc"
  }' | python3 -m json.tool
```

Expected:

```json
{
  "success": false,
  "message": "Validation failed",
  "data": {
    "password": "Password must be at least 8 characters"
  }
}
```

**Duplicate registration:**

```bash
curl -s -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "alice",
    "email": "alice@example.com",
    "password": "SecurePass1"
  }' | python3 -m json.tool
```

Expected — 400 business error:

```json
{
  "success": false,
  "message": "Email is already registered: alice@example.com"
}
```

---

## Step 14 — Test no-token access

Try any protected endpoint without the Authorization header:

```bash
curl -s http://localhost:8080/api/v1/users/me | python3 -m json.tool
```

Expected — 403 (Spring Security blocks unauthenticated access):

```json
{
  "success": false,
  "message": "Access denied"
}
```

---

## Step 15 — Check the log file

All application logs are written to both console and file:

```bash
tail -50 logs/family-league.log
```

You will see structured log lines with timestamp, thread, level, and logger name.

---

## Step 16 — Verify the database directly

```bash
psql -d familyleague
```

Inside psql:

```sql
-- See the users table structure
\d users

-- List all users (including soft-deleted)
SELECT id, username, email, role, is_active, is_deleted, created_at, created_by FROM users;

-- See only active users
SELECT username, email, role FROM users WHERE is_deleted = false;

-- Check Flyway migration history
SELECT * FROM flyway_schema_history;
```

Exit psql:

```sql
\q
```

---

## Quick Reference — All API Endpoints

| Method | URL | Auth required | Role | What it does |
|--------|-----|--------------|------|-------------|
| POST | `/api/v1/auth/register` | No | — | Self-register as USER |
| POST | `/api/v1/auth/login` | No | — | Login, returns JWT |
| GET | `/api/v1/users/me` | Yes | Any | Get your own profile |
| POST | `/api/v1/users` | Yes | ADMIN | Create any user |
| GET | `/api/v1/users` | Yes | ADMIN | List users (paginated, searchable) |
| GET | `/api/v1/users/{id}` | Yes | ADMIN or owner | Get user by ID |
| PUT | `/api/v1/users/{id}` | Yes | ADMIN or owner | Update profile |
| DELETE | `/api/v1/users/{id}` | Yes | ADMIN | Soft-delete user |

---

## Common Errors and Fixes

| Error | Cause | Fix |
|-------|-------|-----|
| `Connection refused` on startup | PostgreSQL is not running | Run `brew services start postgresql@18` |
| `familyleague does not exist` | Database not created | Run Step 3 |
| `JWT_SECRET not set` | env not loaded | Re-run `export $(grep -v '^#' .env | xargs)` |
| `403 Access denied` on all endpoints | Token expired or not sent | Login again and capture new `$TOKEN` |
| `TypeTag :: UNKNOWN` compile error | Maven using Java 25 | Set `JAVA_HOME` as shown in Step 5/6 |
| Port 8080 already in use | Another process using the port | `lsof -i :8080` then `kill <PID>` |
