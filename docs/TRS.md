# Technical Requirements Specification (TRS)
## Family League – Prediction Platform Backend
**Version:** 1.0  
**Date:** 2026-05-23  
**Status:** Active

---

## 1. Technology Stack

| Layer | Technology | Version |
|-------|-----------|---------|
| Language | Java | 17 |
| Framework | Spring Boot | 3.x |
| Security | Spring Security + JWT | — |
| ORM | Spring Data JPA + Hibernate | — |
| Database | PostgreSQL | 14+ |
| Migrations | Flyway | — |
| Build | Maven | 3.9+ |
| Validation | Spring Validation (jakarta.validation) | — |
| Email | Spring Mail (JavaMailSender) | — |
| Scheduling | Spring @Scheduled / TaskScheduler | — |
| Documentation | SpringDoc OpenAPI (Swagger UI) | — |
| Logging | Logback (console + rolling file) | — |
| Testing | JUnit 5, Mockito, Spring Boot Test | — |

---

## 2. Project Package Structure

```
com.familyleague
├── audit/              # AuditAwareImpl
├── config/             # SecurityConfig, OpenApiConfig, JpaConfig, MailConfig, SchedulerConfig
├── controller/         # One controller per domain
├── dto/
│   ├── request/        # Input DTOs per endpoint
│   └── response/       # ApiResponse<T>, PagedResponse<T>, domain response DTOs
├── entity/             # BaseEntity + all JPA entities
├── enums/              # Role, SeasonStatus, MatchStatus, EmailType, PredictionType
├── exception/          # GlobalExceptionHandler, ResourceNotFoundException, BusinessException
├── repository/         # Spring Data JPA repositories
├── scheduler/          # Scheduled tasks (prediction lock check, email reminders)
├── security/           # JwtTokenProvider, JwtAuthenticationFilter, UserDetailsServiceImpl
└── service/
    ├── interfaces/     # Service interfaces
    └── impl/           # Service implementations
```

---

## 3. Database Schema

### 3.1 All Tables (13 total)

| Table | Purpose |
|-------|---------|
| `users` | Platform users (ADMIN + USER) |
| `leagues` | Umbrella league definitions |
| `seasons` | Season instances of a league |
| `teams` | Master team registry |
| `players` | Players within teams |
| `season_teams` | Team participation per season |
| `matches` | Individual matches in a season |
| `match_results` | Admin-published match outcomes |
| `match_predictions` | User predictions per match |
| `league_predictions` | User predictions for final standings |
| `prediction_scores` | Immutable per-prediction point records |
| `user_season_scores` | Aggregated leaderboard per season |
| `email_logs` | Full audit of all sent/attempted emails |

### 3.2 Common Audit Columns (on all tables)

```sql
created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
created_by   VARCHAR(255),
updated_at   TIMESTAMPTZ,
updated_by   VARCHAR(255),
is_deleted   BOOLEAN NOT NULL DEFAULT FALSE,
version      BIGINT NOT NULL DEFAULT 0
```

### 3.3 Flyway Migration Files

| File | Contents |
|------|----------|
| `V1__init_schema.sql` | ✅ Done — `users` table + indexes |
| `V2__leagues_seasons.sql` | `leagues`, `seasons` tables + indexes |
| `V3__teams_players.sql` | `teams`, `players`, `season_teams` tables + indexes |
| `V4__matches.sql` | `matches` table + indexes + constraints |
| `V5__predictions.sql` | `match_predictions`, `league_predictions` + DB triggers |
| `V6__results_scores.sql` | `match_results`, `prediction_scores`, `user_season_scores` |
| `V7__email_logs.sql` | `email_logs` table + indexes |

---

## 4. API Endpoints

All endpoints are prefixed with `/api/v1`.

### 4.1 Auth (Public)

| Method | Path | Description |
|--------|------|-------------|
| POST | `/auth/register` | Register new user |
| POST | `/auth/login` | Login, returns JWT |

### 4.2 Users

| Method | Path | Role | Description |
|--------|------|------|-------------|
| GET | `/users` | ADMIN | Paginated list with search/sort |
| POST | `/users` | ADMIN | Create user with any role |
| GET | `/users/me` | Any | Own profile |
| GET | `/users/{id}` | ADMIN or owner | Get by ID |
| PUT | `/users/{id}` | ADMIN or owner | Update profile |
| DELETE | `/users/{id}` | ADMIN | Soft delete |

### 4.3 Leagues

| Method | Path | Role | Description |
|--------|------|------|-------------|
| GET | `/leagues` | Any | Paginated list |
| POST | `/leagues` | ADMIN | Create league |
| GET | `/leagues/{id}` | Any | Get league |
| PUT | `/leagues/{id}` | ADMIN | Update league |
| DELETE | `/leagues/{id}` | ADMIN | Soft delete |

### 4.4 Seasons

| Method | Path | Role | Description |
|--------|------|------|-------------|
| GET | `/leagues/{leagueId}/seasons` | Any | List seasons for league |
| POST | `/leagues/{leagueId}/seasons` | ADMIN | Create season |
| GET | `/seasons/{id}` | Any | Get season |
| PUT | `/seasons/{id}` | ADMIN | Update season (not if CLOSED) |
| PUT | `/seasons/{id}/status` | ADMIN | Transition season status |
| DELETE | `/seasons/{id}` | ADMIN | Soft delete (not if CLOSED) |

### 4.5 Teams

| Method | Path | Role | Description |
|--------|------|------|-------------|
| GET | `/teams` | Any | Paginated list |
| POST | `/teams` | ADMIN | Create team |
| GET | `/teams/{id}` | Any | Get team |
| PUT | `/teams/{id}` | ADMIN | Update team |
| DELETE | `/teams/{id}` | ADMIN | Soft delete |
| GET | `/teams/{id}/players` | Any | List players for team |
| POST | `/teams/{id}/players` | ADMIN | Add player to team |
| PUT | `/players/{id}` | ADMIN | Update player |
| DELETE | `/players/{id}` | ADMIN | Soft delete player |

### 4.6 Season Teams

| Method | Path | Role | Description |
|--------|------|------|-------------|
| GET | `/seasons/{seasonId}/teams` | Any | Teams in a season |
| POST | `/seasons/{seasonId}/teams` | ADMIN | Assign team to season |
| DELETE | `/seasons/{seasonId}/teams/{teamId}` | ADMIN | Remove team from season |

### 4.7 Matches

| Method | Path | Role | Description |
|--------|------|------|-------------|
| GET | `/seasons/{seasonId}/matches` | Any | List matches in season |
| POST | `/seasons/{seasonId}/matches` | ADMIN | Create match |
| GET | `/matches/{id}` | Any | Get match |
| PUT | `/matches/{id}` | ADMIN | Update match |
| PUT | `/matches/{id}/status` | ADMIN | Update match status |
| DELETE | `/matches/{id}` | ADMIN | Soft delete match |

### 4.8 Match Predictions

| Method | Path | Role | Description |
|--------|------|------|-------------|
| POST | `/matches/{matchId}/predictions` | USER | Submit prediction |
| PUT | `/matches/{matchId}/predictions` | USER | Update prediction (pre-lock) |
| GET | `/matches/{matchId}/predictions/me` | USER | Own prediction |
| GET | `/matches/{matchId}/predictions` | Any | All predictions (post-lock only) |

### 4.9 League Predictions

| Method | Path | Role | Description |
|--------|------|------|-------------|
| POST | `/seasons/{seasonId}/predictions` | USER | Submit league predictions |
| PUT | `/seasons/{seasonId}/predictions` | USER | Update league predictions (pre-lock) |
| GET | `/seasons/{seasonId}/predictions/me` | USER | Own predictions |
| GET | `/seasons/{seasonId}/predictions` | Any | All predictions (post-lock only) |

### 4.10 Match Results

| Method | Path | Role | Description |
|--------|------|------|-------------|
| POST | `/matches/{matchId}/results` | ADMIN | Publish result |
| PUT | `/matches/{matchId}/results` | ADMIN | Correct result (triggers recalculation) |
| GET | `/matches/{matchId}/results` | Any | Get result |

### 4.11 Leaderboard

| Method | Path | Role | Description |
|--------|------|------|-------------|
| GET | `/seasons/{seasonId}/leaderboard` | Any | Paginated ranked leaderboard |
| GET | `/seasons/{seasonId}/scores/me` | USER | Own score details |

### 4.12 Email / Admin Communication

| Method | Path | Role | Description |
|--------|------|------|-------------|
| GET | `/admin/emails` | ADMIN | Paginated email log |
| POST | `/admin/emails/bulk` | ADMIN | Send bulk communication |

---

## 5. Request / Response Contracts

### 5.1 Standard Response Envelope

```json
{
  "success": true,
  "message": "Operation successful",
  "data": { ... },
  "timestamp": "2026-05-23T10:00:00Z"
}
```

### 5.2 Paginated Response

```json
{
  "success": true,
  "data": {
    "content": [...],
    "page": 0,
    "size": 20,
    "totalElements": 100,
    "totalPages": 5,
    "last": false
  }
}
```

### 5.3 Error Response

```json
{
  "success": false,
  "message": "Validation failed",
  "errors": [
    { "field": "email", "message": "must be a valid email" }
  ],
  "timestamp": "2026-05-23T10:00:00Z"
}
```

---

## 6. Security Architecture

### 6.1 JWT Flow
1. Client POSTs credentials to `/auth/login`
2. Server validates, returns `{ token: "Bearer eyJ..." }`
3. Client sends `Authorization: Bearer <token>` header on all subsequent requests
4. `JwtAuthenticationFilter` intercepts, validates, injects `SecurityContext`

### 6.2 Role Enforcement
```java
// In SecurityConfig
.requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
.requestMatchers(HttpMethod.POST, "/api/v1/leagues/**").hasRole("ADMIN")
.requestMatchers(HttpMethod.POST, "/api/v1/matches/*/results").hasRole("ADMIN")
// etc.
```

### 6.3 Prediction Lock — DB Trigger (enforced at DB layer)
```sql
-- match_predictions lock
CREATE OR REPLACE FUNCTION prevent_locked_match_prediction()
RETURNS TRIGGER AS $$
BEGIN
  IF (SELECT lock_time FROM matches WHERE id = NEW.match_id) <= NOW() THEN
    RAISE EXCEPTION 'Prediction window is closed for this match';
  END IF;
  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- league_predictions lock
CREATE OR REPLACE FUNCTION prevent_locked_league_prediction()
RETURNS TRIGGER AS $$
BEGIN
  IF (SELECT league_lock_time FROM seasons WHERE id = NEW.season_id) <= NOW() THEN
    RAISE EXCEPTION 'League prediction window is closed for this season';
  END IF;
  RETURN NEW;
END;
$$ LANGUAGE plpgsql;
```

---

## 7. Async & Scheduling Architecture

### 7.1 Spring Async for Score Calculation
```java
@Async
public void recalculateLeaderboard(UUID seasonId) { ... }
```
- Called after each result publication
- Sends admin email on completion

### 7.2 Scheduled Tasks
```java
@Scheduled(cron = "${scheduler.match-reminder.cron}")  // default: every 30 min
public void sendMatchReminders() { ... }   // find matches locking in next N hours; email unpredicted users

@Scheduled(cron = "${scheduler.league-lock.cron}")     // default: every hour
public void checkLeagueLock() { ... }      // lock league predictions when league_lock_time passes
```

---

## 8. Email Architecture

### 8.1 EmailService Interface
```java
public interface EmailService {
    void send(EmailRequest request);
    void scheduleReminder(UUID matchId);
    void sendBulk(BulkEmailRequest request);
}
```

### 8.2 EmailLog Persistence
Every email attempt (success or failure) persists a row in `email_logs` with:
- `status`: PENDING → SENT or FAILED
- `error_message`: populated on failure
- `email_type`: enum (WELCOME, MATCH_REMINDER, etc.)

---

## 9. Audit Architecture

### 9.1 BaseEntity
```java
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class BaseEntity {
    @CreatedDate       Instant createdAt;
    @CreatedBy         String createdBy;
    @LastModifiedDate  Instant updatedAt;
    @LastModifiedBy    String updatedBy;
    @Version           Long version;
    boolean isDeleted = false;
}
```

### 9.2 AuditAwareImpl
- Reads authenticated username from `SecurityContextHolder`
- Returns it to Spring Data JPA for `@CreatedBy` / `@LastModifiedBy`

---

## 10. Logging Requirements

| Logger | Level | Destination |
|--------|-------|-------------|
| Application code | INFO (configurable) | Console + rolling file |
| Spring Security | WARN | Console |
| Hibernate SQL | DEBUG (dev only) | Console |
| Scheduler | INFO | File |
| Email sends | INFO + ERROR on failure | File |

Log file: `logs/family-league.log` with daily rolling + gzip archive.

---

## 11. Configuration Properties

```yaml
app:
  jwt:
    secret: ${JWT_SECRET}
    expiration-ms: ${JWT_EXPIRATION_MS:86400000}
  match:
    lock-hours: ${MATCH_LOCK_HOURS:1}
  league:
    lock-hours: ${LEAGUE_LOCK_HOURS:4}
  scheduler:
    match-reminder-cron: ${MATCH_REMINDER_CRON:0 */30 * * * *}
    league-lock-cron: ${LEAGUE_LOCK_CRON:0 0 * * * *}

spring:
  datasource:
    url: ${DB_URL}
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}
  mail:
    host: ${MAIL_HOST:smtp.gmail.com}
    port: ${MAIL_PORT:587}
    username: ${MAIL_USERNAME}
    password: ${MAIL_PASSWORD}
```

---

## 12. Testing Strategy

| Layer | Tool | What to Test |
|-------|------|--------------|
| Service | JUnit 5 + Mockito | Business logic, scoring rules, lock enforcement |
| Controller | Spring Boot Test + MockMvc | HTTP contract, auth/authz, input validation |
| Repository | DataJpaTest + Testcontainers (PostgreSQL) | Queries, soft delete filters, triggers |
| Integration | Spring Boot Test (full context) | End-to-end API flows |
| Email | Mock JavaMailSender | Email content, trigger conditions |

---

## 13. OpenAPI Documentation

- Auto-generated via SpringDoc at `/api/swagger-ui.html`
- All endpoints tagged by domain (Auth, Users, Leagues, Seasons, Teams, Matches, Predictions, Results, Leaderboard, Admin)
- All DTOs documented with `@Schema` annotations
- JWT bearer scheme registered globally in `OpenApiConfig`
