# TASK-01 — Foundation & Project Setup
**Status:** ✅ Complete  
**Sprint:** 1  
**Depends On:** None  
**Blocks:** All other tasks

---

## Overview

Bootstrap the Spring Boot application with all cross-cutting infrastructure: database connectivity, Flyway migrations, audit auto-population, JWT security framework, exception handling, OpenAPI configuration, and logging. This task establishes the skeleton every subsequent task builds on.

---

## User Stories Covered

- US-1.1 (partial) — Platform boots and database is reachable
- US-1.2 (partial) — JWT infrastructure in place

---

## Business Rules Applied

- **BR-07** — All data changes must be captured with audit fields (`created_at`, `created_by`, `updated_at`, `updated_by`)
- **BR-07** — Soft delete on all records (`is_deleted`)
- **NFR-07** — Flyway manages all schema changes
- **NFR-08** — Console and file logging at configurable levels
- **NFR-09** — All secrets configurable via environment variables

---

## Database Changes

### Migration: `V1__init_schema.sql` ✅
```sql
CREATE TABLE IF NOT EXISTS users (
    id            UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    username      VARCHAR(50)  NOT NULL UNIQUE,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    first_name    VARCHAR(100),
    last_name     VARCHAR(100),
    avatar_url    TEXT,
    role          VARCHAR(20)  NOT NULL DEFAULT 'USER',
    is_active     BOOLEAN      NOT NULL DEFAULT TRUE,
    is_deleted    BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by    VARCHAR(255),
    updated_at    TIMESTAMPTZ,
    updated_by    VARCHAR(255),
    version       BIGINT       NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_users_email    ON users (email)    WHERE is_deleted = FALSE;
CREATE INDEX IF NOT EXISTS idx_users_username ON users (username) WHERE is_deleted = FALSE;
CREATE INDEX IF NOT EXISTS idx_users_role     ON users (role)     WHERE is_deleted = FALSE;
```

---

## Implementation Checklist

### Project Structure
- [x] `pom.xml` — Spring Boot 3.x, Java 17, all required dependencies
- [x] `FamilyLeagueApplication.java` — main class with `@SpringBootApplication`
- [x] `application.yml` — all config externalized via environment variables

### Base Infrastructure
- [x] `BaseEntity.java` — `@MappedSuperclass` with all audit fields + `version` + `is_deleted`
- [x] `AuditAwareImpl.java` — reads authenticated username from `SecurityContextHolder`
- [x] `JpaConfig.java` — `@EnableJpaAuditing(auditorAwareRef = "auditAwareImpl")`

### Security Framework
- [x] `SecurityConfig.java` — `HttpSecurity` config, CORS, CSRF disabled for APIs, route rules
- [x] `JwtTokenProvider.java` — generate, validate, and extract claims from JWT
- [x] `JwtAuthenticationFilter.java` — `OncePerRequestFilter` that validates token per request
- [x] `UserDetailsServiceImpl.java` — loads `UserDetails` from DB for Spring Security

### Enums
- [x] `Role.java` — `ADMIN`, `USER`

### Exception Handling
- [x] `GlobalExceptionHandler.java` — `@RestControllerAdvice`
  - Handles `MethodArgumentNotValidException` → 400
  - Handles `ResourceNotFoundException` → 404
  - Handles `BusinessException` → 409 / 400
  - Handles `AccessDeniedException` → 403
  - Handles generic `Exception` → 500
- [x] `ResourceNotFoundException.java`
- [x] `BusinessException.java`

### OpenAPI
- [x] `OpenApiConfig.java` — SpringDoc config, JWT `SecurityScheme`, API info

### Response Envelopes
- [x] `ApiResponse<T>` — `{ success, message, data, timestamp }`
- [x] `PagedResponse<T>` — `{ content, page, size, totalElements, totalPages, last }`

### Logging (Logback)
- [x] Console appender — configurable log level via `LOG_LEVEL` env var
- [x] Rolling file appender — daily rotation, gzip archive
- [x] Log file path configurable via `LOG_FILE` env var

### Config / Environment Variables

| Variable | Default | Required |
|----------|---------|---------|
| `DB_URL` | `jdbc:postgresql://localhost:5432/familyleague` | Yes |
| `DB_USERNAME` | `postgres` | Yes |
| `DB_PASSWORD` | `postgres` | Yes |
| `DB_POOL_SIZE` | `10` | No |
| `JWT_SECRET` | — | Yes |
| `JWT_EXPIRATION_MS` | `86400000` | No |
| `MAIL_HOST` | `smtp.gmail.com` | No |
| `MAIL_PORT` | `587` | No |
| `MAIL_USERNAME` | — | No |
| `MAIL_PASSWORD` | — | No |
| `MATCH_LOCK_HOURS` | `1` | No |
| `LEAGUE_LOCK_HOURS` | `4` | No |
| `LOG_LEVEL` | `INFO` | No |
| `LOG_FILE` | `logs/family-league.log` | No |

### Documentation
- [x] `README.md` at root — quick start, project structure, env vars, API reference
- [x] `RUNBOOK.md` — operational runbook
- [x] `.env.example` — template with all required variables

---

## Acceptance Criteria

- [x] Application starts from `mvn spring-boot:run` after `cp .env.example .env` and DB creation
- [x] Flyway runs V1 migration cleanly on first start
- [x] Swagger UI accessible at `http://localhost:8080/api/swagger-ui.html`
- [x] Logs written to both console and `logs/family-league.log`
- [x] No hardcoded credentials anywhere in source code
