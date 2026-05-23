# TASK-11 — Cross-Cutting Concerns & Code Hardening
**Status:** ⬜ Not Started  
**Sprint:** 7  
**Depends On:** All previous tasks (done last)  
**Blocks:** TASK-12 (Submission)

---

## Overview

Final quality pass across the entire codebase covering: consistent API contracts, pagination/search/sort on all list endpoints, Javadoc inline documentation, Logback configuration, MDC correlation IDs, security guard review, soft-delete filter verification, OpenAPI `@Schema` annotations, integration tests for DB triggers, and optional caching. This sprint ensures the platform meets every "Must Have" and targeted "Good to Have" items from the submission checklist.

---

## Business Rules / Submission Requirements Applied

**Must Have (from submission checklist):**
- "Clear logging to the right level and detail (Console and File are must)"
- "Inline documentation should be apt"
- "Exception handling"
- "Consistent API agreements (Request and Response Data Structures)"
- "Pagination, Search, Sort all handled in the APIs that needs these"
- "Interface driven development where applicable"
- "API Collection in any form chosen including OpenAPI documentation"
- "Standards of Java, JEE, Spring and in general backend development good practices"
- "Configurability to the max"
- "Modularity to the cleanest possible limits"
- "Normalization to the best"
- "APIs must be apt to the business needs (all needs by one API is not acceptable)"

**Good to Have (from submission checklist):**
- "Abstracting the common attributes in ORM" — `BaseEntity` already done
- "Auto population of audit fields" — `AuditAwareImpl` already done
- "Unit Testing"
- "e2e Testing of APIs"
- "Caching (Only if safeguarded with proper eviction policy)"

---

## Implementation Checklist

### 1. API Contract Consistency

- [ ] All endpoints return `ApiResponse<T>` wrapper for single objects
- [ ] All list endpoints return `ApiResponse<PagedResponse<T>>`
- [ ] Error response always uses `{ success: false, message, errors: [{field, message}], timestamp }`
- [ ] HTTP status codes consistent:
  - `200 OK` — successful GET / UPDATE
  - `201 Created` — successful POST
  - `204 No Content` — successful DELETE
  - `400 Bad Request` — validation failure
  - `401 Unauthorized` — missing/invalid JWT
  - `403 Forbidden` — insufficient role
  - `404 Not Found` — resource not found
  - `409 Conflict` — duplicate / lock violation
  - `500 Internal Server Error` — unhandled exception

### 2. Pagination, Search, Sort on All List Endpoints

Verify the following endpoints support all three: `page`, `size`, `sortBy`, `sortDir`, `search` (where applicable):

| Endpoint | Pagination | Sort | Search |
|----------|-----------|------|--------|
| `GET /users` | ✅ Already done | ✅ | ✅ (username, email) |
| `GET /leagues` | ⬜ | ⬜ | ⬜ (name, sport) |
| `GET /leagues/{id}/seasons` | ⬜ | ⬜ | ⬜ (name) |
| `GET /teams` | ⬜ | ⬜ | ⬜ (name, shortName) |
| `GET /teams/{id}/players` | ⬜ | ⬜ | ⬜ (name) |
| `GET /seasons/{id}/teams` | ⬜ | ⬜ | — |
| `GET /seasons/{id}/matches` | ⬜ | ⬜ | — |
| `GET /seasons/{id}/leaderboard` | ⬜ | ⬜ | — |
| `GET /admin/emails` | ⬜ | ⬜ | ⬜ (email, type, status) |

### 3. Inline Javadoc Documentation

- [ ] All public service interface methods have Javadoc (at least one-line description)
- [ ] All controller methods have Javadoc or `@Operation(summary = "...")` via SpringDoc
- [ ] All entity classes have class-level Javadoc
- [ ] All DTO classes have `@Schema(description = "...")` on the class and key fields
- [ ] Complex business logic methods (scoring, lock time derivation) have explanatory comments

### 4. Logging Standards

- [ ] Every controller method logs at DEBUG: `Received {METHOD} {path} request`
- [ ] Every service method logs at INFO on success: `{action} completed for {entityType} id={id}`
- [ ] Every service method logs at ERROR on failure with stack trace
- [ ] Scheduler runs log at INFO: `Running {schedulerName} at {timestamp}`
- [ ] Email sends log at INFO on success, ERROR on failure
- [ ] Logback config in `logback-spring.xml`:
  - Console appender: level controlled by `${LOG_LEVEL:INFO}`
  - Rolling file appender: daily + gzip, retain 30 days
  - File path: `${LOG_FILE:logs/family-league.log}`
- [ ] MDC request correlation ID added via servlet filter:
  ```java
  MDC.put("requestId", UUID.randomUUID().toString());
  // Pattern: %d{yyyy-MM-dd HH:mm:ss} [%thread] [%X{requestId}] %-5level %logger{36} - %msg%n
  ```

### 5. Security Config Final Review

Verify SecurityConfig covers all endpoints:

| Pattern | Roles |
|---------|-------|
| `POST /auth/**` | Permit all |
| `GET /leagues/**`, `GET /seasons/**`, `GET /teams/**`, `GET /players/**` | Authenticated |
| `POST /leagues/**`, `PUT /leagues/**`, `DELETE /leagues/**` | ADMIN |
| `POST /seasons/**`, `PUT /seasons/**`, `PATCH /seasons/**`, `DELETE /seasons/**` | ADMIN (except GET) |
| `POST /teams/**`, `PUT /teams/**`, `DELETE /teams/**` | ADMIN |
| `POST /players/**`, `PUT /players/**`, `DELETE /players/**` | ADMIN |
| `POST /seasons/*/matches`, `PUT /matches/**`, `DELETE /matches/**` | ADMIN |
| `POST /matches/*/results`, `PUT /matches/*/results` | ADMIN |
| `POST /matches/*/predictions`, `PUT /matches/*/predictions` | USER only (not ADMIN) |
| `POST /seasons/*/league-predictions`, `PUT /seasons/*/league-predictions` | USER only |
| `GET /matches/*/predictions` | Authenticated |
| `GET /admin/**` | ADMIN |
| All others | Authenticated |

- [ ] Prediction endpoints accessible to USER but not to unauthenticated
- [ ] `prediction_scores` table has no POST/PUT/DELETE endpoint — verify no such route exists

### 6. Soft-Delete Filter Verification

- [ ] All repository `findAll` methods use `isDeletedFalse` filter
- [ ] All `findById` methods use `findByIdAndIsDeletedFalse`
- [ ] Soft-deleted entities never appear in list responses
- [ ] Foreign key references to soft-deleted records handled gracefully (404, not 500)

### 7. DB Trigger Integration Tests

Write Spring Boot integration tests with Testcontainers (PostgreSQL) to verify:
- [ ] `trg_match_prediction_lock` — insert after `lock_time` raises DB exception; Spring maps to 409
- [ ] `trg_league_prediction_lock` — insert after `league_lock_time` raises DB exception; maps to 409
- [ ] Normal inserts before lock time succeed

### 8. OpenAPI Documentation Polish

- [ ] All controllers tagged: `@Tag(name = "Auth")`, `@Tag(name = "Users")`, etc.
- [ ] All endpoints annotated: `@Operation(summary = "...", description = "...")`
- [ ] All request DTOs annotated: `@Schema(description = "...")`
- [ ] All response DTOs annotated: `@Schema(description = "...")`
- [ ] `SecurityRequirement` annotation on all protected endpoints
- [ ] Swagger UI accessible at `/api/swagger-ui.html` and shows all grouped endpoints

### 9. Optional: Caching

If implemented, must have proper eviction policy:

```java
// Example: leaderboard cached per season, evicted on leaderboard recalculation
@Cacheable(value = "leaderboard", key = "#seasonId + '_' + #pageable.pageNumber")
public PagedResponse<LeaderboardEntryResponse> getLeaderboard(UUID seasonId, Pageable pageable) { ... }

@CacheEvict(value = "leaderboard", key = "#seasonId + '_*'")
public void recalculateLeaderboard(UUID seasonId) { ... }
```

Eviction policy:
- Evict leaderboard cache when `recalculateLeaderboard` is called
- Evict season/match caches when admin updates those entities
- Log cache hits/misses at DEBUG level
- Decision logged in DECISIONS.md

### 10. Exception Handling Completeness

- [ ] `GlobalExceptionHandler` handles all these cases:
  - `MethodArgumentNotValidException` → 400 with field-level errors
  - `ConstraintViolationException` → 400
  - `ResourceNotFoundException` → 404
  - `BusinessException` → 409 (or 400/403 based on type)
  - `AccessDeniedException` → 403
  - `AuthenticationException` → 401
  - `DataIntegrityViolationException` → 409 (catches DB trigger exceptions too)
  - `Exception` (fallback) → 500, log full stack trace
- [ ] DB trigger exception message translated to user-friendly 409 response

### 11. e2e API Tests (Good to Have)

Write end-to-end tests covering complete flows:

- [ ] **Flow 1: Full match prediction cycle**
  - Create league → Create season → Create teams → Assign teams → Create match → Submit prediction → Publish result → Verify score → Verify leaderboard
  
- [ ] **Flow 2: Prediction lock enforcement**
  - Create match with `startTime = now + 30 minutes` → Try to predict → Advance time past lock → Try to predict → Expect 409

- [ ] **Flow 3: League prediction full cycle**
  - Create season with teams → Submit league predictions → Advance past league_lock_time → Verify can't update → Close season → Verify league scores calculated

- [ ] **Flow 4: Role-based access**
  - USER tries to create league → 403
  - USER tries to publish result → 403
  - USER tries to view predictions before lock → 403

---

## Tests

### Logback Verification
- [ ] Test that log file is created at configured path
- [ ] Test that log level filtering works (DEBUG messages absent at INFO level)

### SecurityConfig Integration Test
- [ ] Test every protected route returns 401 when unauthenticated
- [ ] Test every ADMIN route returns 403 for USER token
- [ ] Test that prediction routes are accessible to USER

---

## Acceptance Criteria

- [ ] All list endpoints support `page`, `size`, `sortBy`, `sortDir`; applicable ones support `search`
- [ ] All responses use consistent `ApiResponse<T>` / `PagedResponse<T>` envelope
- [ ] Log file created at configured path; rotates daily
- [ ] MDC `requestId` present in every log line
- [ ] Every public service interface has at minimum a one-line Javadoc
- [ ] DB trigger exceptions propagate as HTTP 409 responses
- [ ] No API endpoint exists that writes to `prediction_scores` directly
- [ ] Swagger UI fully documents all 40+ endpoints
- [ ] App starts clean from `git clone` following README steps
