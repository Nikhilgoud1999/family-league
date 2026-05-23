# TASK-02 — Authentication & User Management
**Status:** ✅ Complete  
**Sprint:** 1  
**Depends On:** TASK-01  
**Blocks:** All authenticated tasks

---

## Overview

Implement full user lifecycle management — self-registration, JWT-based login, profile management, and admin user CRUD. Establishes the RBAC foundation (ADMIN vs USER roles) that gates every subsequent module.

---

## User Stories Covered

| Story | Description |
|-------|-------------|
| US-1.1 | User self-registration |
| US-1.2 | User login → JWT token |
| US-1.3 | View own profile |
| US-1.4 | Update own profile (name, avatar) |
| US-1.5 | Admin: paginated user list with search/sort |
| US-1.6 | Admin: create user with any role |
| US-1.7 | Admin: soft-delete user |

---

## Business Rules Applied

- **BR-07** — Soft delete: `is_deleted = true` instead of permanent removal
- **NFR-02** — JWT stateless sessions
- **NFR-03** — Admin routes protected by role
- **FR-01 to FR-06** — Full auth and user management feature set
- Requirement: "Users must be authenticated with JWT. Role-based authorization must protect admin routes."
- Requirement: "Prediction window is open from the moment League is started" — users must exist first

---

## API Endpoints

### Public — No Auth Required

| Method | Path | Description |
|--------|------|-------------|
| `POST` | `/api/v1/auth/register` | Self-register as USER |
| `POST` | `/api/v1/auth/login` | Login → JWT |

### Authenticated

| Method | Path | Role | Description |
|--------|------|------|-------------|
| `GET` | `/api/v1/users/me` | Any | Own profile |
| `PUT` | `/api/v1/users/{id}` | ADMIN or owner | Update profile |
| `GET` | `/api/v1/users/{id}` | ADMIN or owner | Get by ID |
| `GET` | `/api/v1/users` | ADMIN | Paginated user list |
| `POST` | `/api/v1/users` | ADMIN | Create user (any role) |
| `DELETE` | `/api/v1/users/{id}` | ADMIN | Soft delete |

---

## Request / Response DTOs

### POST `/auth/register` — Request
```json
{
  "username": "john_doe",
  "email": "john@example.com",
  "password": "SecureP@ss1",
  "firstName": "John",
  "lastName": "Doe"
}
```

### POST `/auth/login` — Request
```json
{
  "email": "john@example.com",
  "password": "SecureP@ss1"
}
```

### Auth Response
```json
{
  "success": true,
  "data": {
    "token": "eyJhbGciOiJIUzI1NiJ9...",
    "tokenType": "Bearer",
    "expiresIn": 86400000,
    "userId": "uuid",
    "username": "john_doe",
    "role": "USER"
  }
}
```

### UserResponse
```json
{
  "id": "uuid",
  "username": "john_doe",
  "email": "john@example.com",
  "firstName": "John",
  "lastName": "Doe",
  "avatarUrl": "https://...",
  "role": "USER",
  "isActive": true,
  "createdAt": "2026-05-23T10:00:00Z"
}
```

### PUT `/users/{id}` — Request (UpdateUserRequest)
```json
{
  "firstName": "John",
  "lastName": "Smith",
  "avatarUrl": "https://example.com/avatar.jpg"
}
```

### POST `/users` (Admin create) — Request (CreateUserRequest)
```json
{
  "username": "admin2",
  "email": "admin2@example.com",
  "password": "AdminP@ss1",
  "firstName": "Admin",
  "lastName": "Two",
  "role": "ADMIN"
}
```

### GET `/users` — Query Parameters
| Param | Default | Description |
|-------|---------|-------------|
| `page` | `0` | Page number (0-indexed) |
| `size` | `20` | Page size |
| `sortBy` | `createdAt` | Sort field |
| `sortDir` | `desc` | `asc` or `desc` |
| `search` | `""` | Search by username or email |

---

## Implementation Checklist

### Entity
- [x] `User.java` — all fields, Lombok `@Builder`, `@NoArgsConstructor`, `@AllArgsConstructor`
  - Extends `BaseEntity`
  - Fields: `username`, `email`, `passwordHash`, `firstName`, `lastName`, `avatarUrl`, `role`, `isActive`

### Repository
- [x] `UserRepository.java`
  - `findByEmailAndIsDeletedFalse(String email)`
  - `findByUsernameAndIsDeletedFalse(String username)`
  - `existsByEmailAndIsDeletedFalse(String email)`
  - `existsByUsernameAndIsDeletedFalse(String username)`
  - `findAllByIsDeletedFalse(Pageable)` with search support via `@Query`

### Services
- [x] `AuthService.java` (interface)
  - `register(CreateUserRequest) → AuthResponse`
  - `login(LoginRequest) → AuthResponse`
- [x] `AuthServiceImpl.java`
  - Validates uniqueness of email + username
  - BCrypt hashes password
  - Returns JWT on success
- [x] `UserService.java` (interface)
  - `createUser(CreateUserRequest) → UserResponse`
  - `getUserById(UUID) → UserResponse`
  - `getCurrentUser() → UserResponse`
  - `updateUser(UUID, UpdateUserRequest) → UserResponse`
  - `deleteUser(UUID)`
  - `getAllUsers(Pageable, String search) → PagedResponse<UserResponse>`
- [x] `UserServiceImpl.java`
  - Owner check: USER can only update/view their own record
  - Soft delete sets `is_deleted = true` + `is_active = false`

### Controllers
- [x] `AuthController.java`
  - `POST /auth/register` → `@Valid CreateUserRequest`
  - `POST /auth/login` → `@Valid LoginRequest`
- [x] `UserController.java`
  - All CRUD endpoints with `@PreAuthorize` guards
  - Returns `ApiResponse<UserResponse>` or `ApiResponse<PagedResponse<UserResponse>>`

### Validation Rules
- `username` — 3–50 chars, alphanumeric + underscore only, `@NotBlank`
- `email` — valid email format, `@Email`, `@NotBlank`
- `password` — min 8 chars, `@Size(min=8)`, `@NotBlank`
- `role` (admin create only) — must be `ADMIN` or `USER`

### Security Config
- [x] `/api/v1/auth/**` — permit all
- [x] `GET /api/v1/users` — `hasRole('ADMIN')`
- [x] `POST /api/v1/users` — `hasRole('ADMIN')`
- [x] `DELETE /api/v1/users/**` — `hasRole('ADMIN')`
- [x] All others — `authenticated()`

### Tests
- [x] `UserServiceTest.java` — register, login, update, delete, pagination logic
- [x] `UserControllerTest.java` — HTTP contract, auth/authz, validation

---

## Acceptance Criteria

- [x] `POST /auth/register` returns JWT on success; returns 409 if email/username exists
- [x] `POST /auth/login` returns JWT; returns 401 if credentials invalid
- [x] Soft-deleted user cannot log in
- [x] `GET /users/me` returns own profile; password hash never in response
- [x] `PUT /users/{id}` — USER can only update own record; ADMIN can update any
- [x] `GET /users` with `search=john` filters by username or email
- [x] Pagination parameters respected; response uses `PagedResponse<T>`
- [x] `DELETE /users/{id}` sets `is_deleted = true`; data preserved in DB
- [x] All responses use `ApiResponse<T>` envelope
