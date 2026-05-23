# Implementation Task Breakdown
## Family League – Prediction Platform Backend
**Version:** 1.0  
**Date:** 2026-05-23

---

## Legend

| Symbol | Meaning |
|--------|---------|
| ✅ | Completed |
| 🔄 | In Progress |
| ⬜ | Not Started |

---

## Sprint 1: Foundation & Auth (COMPLETED ✅)

All tasks in this sprint are complete. The application boots, connects to PostgreSQL, and user authentication is fully functional.

| # | Task | Status | Notes |
|---|------|--------|-------|
| T1.1 | Spring Boot project setup (pom.xml, main class) | ✅ | Java 17, Spring Boot 3.x |
| T1.2 | `application.yml` with environment variable externalization | ✅ | All secrets from .env |
| T1.3 | Flyway V1 migration: `users` table + indexes | ✅ | `V1__init_schema.sql` |
| T1.4 | `BaseEntity` with full audit columns + soft delete | ✅ | `@MappedSuperclass` |
| T1.5 | `AuditAwareImpl` — auto-fill createdBy/updatedBy | ✅ | Reads from SecurityContext |
| T1.6 | `JpaConfig` — enable JPA auditing | ✅ | |
| T1.7 | `User` entity with Lombok builder | ✅ | |
| T1.8 | `Role` enum (`ADMIN`, `USER`) | ✅ | |
| T1.9 | `UserRepository` with search query and soft-delete filter | ✅ | |
| T1.10 | `JwtTokenProvider` — generate/validate JWT | ✅ | |
| T1.11 | `JwtAuthenticationFilter` — per-request token validation | ✅ | |
| T1.12 | `UserDetailsServiceImpl` — load user for Spring Security | ✅ | |
| T1.13 | `SecurityConfig` — permit auth routes, protect all others | ✅ | |
| T1.14 | `AuthService` + `AuthServiceImpl` — register and login | ✅ | |
| T1.15 | `UserService` + `UserServiceImpl` — CRUD, pagination, search | ✅ | |
| T1.16 | `AuthController` — POST /auth/register, POST /auth/login | ✅ | |
| T1.17 | `UserController` — CRUD endpoints with role guards | ✅ | |
| T1.18 | Request DTOs: `CreateUserRequest`, `LoginRequest`, `UpdateUserRequest` | ✅ | |
| T1.19 | Response DTOs: `ApiResponse<T>`, `PagedResponse<T>`, `UserResponse`, `AuthResponse` | ✅ | |
| T1.20 | Exception handling: `GlobalExceptionHandler`, `ResourceNotFoundException`, `BusinessException` | ✅ | |
| T1.21 | `OpenApiConfig` — SpringDoc setup, JWT bearer scheme | ✅ | |
| T1.22 | Unit tests: `UserServiceTest`, `UserControllerTest` | ✅ | |
| T1.23 | `README.md` + `RUNBOOK.md` | ✅ | |
| T1.24 | `.env.example` | ✅ | |

---

## Sprint 2: League, Season, Team, Player (⬜ Not Started)

### 2A: Database Migrations

| # | Task | Status |
|---|------|--------|
| T2.1 | Flyway `V2__leagues_seasons.sql` — `leagues`, `seasons` tables + indexes | ⬜ |
| T2.2 | Flyway `V3__teams_players.sql` — `teams`, `players`, `season_teams` tables + indexes | ⬜ |

### 2B: Entities

| # | Task | Status |
|---|------|--------|
| T2.3 | `League` entity | ⬜ |
| T2.4 | `Season` entity | ⬜ |
| T2.5 | `Team` entity | ⬜ |
| T2.6 | `Player` entity | ⬜ |
| T2.7 | `SeasonTeam` entity | ⬜ |
| T2.8 | Enums: `SeasonStatus` (UPCOMING, IN_PROGRESS, COMPLETED, CLOSED), `PlayerRole` | ⬜ |

### 2C: Repositories

| # | Task | Status |
|---|------|--------|
| T2.9 | `LeagueRepository` | ⬜ |
| T2.10 | `SeasonRepository` | ⬜ |
| T2.11 | `TeamRepository` | ⬜ |
| T2.12 | `PlayerRepository` | ⬜ |
| T2.13 | `SeasonTeamRepository` | ⬜ |

### 2D: Services

| # | Task | Status |
|---|------|--------|
| T2.14 | `LeagueService` + `LeagueServiceImpl` | ⬜ |
| T2.15 | `SeasonService` + `SeasonServiceImpl` (includes lifecycle transitions, CLOSED immutability) | ⬜ |
| T2.16 | `TeamService` + `TeamServiceImpl` | ⬜ |
| T2.17 | `PlayerService` + `PlayerServiceImpl` | ⬜ |
| T2.18 | `SeasonTeamService` + `SeasonTeamServiceImpl` | ⬜ |

### 2E: Controllers & DTOs

| # | Task | Status |
|---|------|--------|
| T2.19 | `LeagueController` — CRUD endpoints | ⬜ |
| T2.20 | `SeasonController` — CRUD + status transition | ⬜ |
| T2.21 | `TeamController` — CRUD + player subresource | ⬜ |
| T2.22 | `SeasonTeamController` — assign/remove teams | ⬜ |
| T2.23 | Request/Response DTOs for all above | ⬜ |

### 2F: Tests

| # | Task | Status |
|---|------|--------|
| T2.24 | Unit tests for `LeagueService`, `SeasonService`, `TeamService` | ⬜ |
| T2.25 | Controller tests for League, Season, Team endpoints | ⬜ |

---

## Sprint 3: Match Management (⬜ Not Started)

### 3A: Database Migration

| # | Task | Status |
|---|------|--------|
| T3.1 | Flyway `V4__matches.sql` — `matches` table, CHECK constraints, indexes | ⬜ |

### 3B: Entity & Enums

| # | Task | Status |
|---|------|--------|
| T3.2 | `Match` entity | ⬜ |
| T3.3 | `MatchStatus` enum (SCHEDULED, LIVE, COMPLETED, CANCELLED) | ⬜ |

### 3C: Repository & Service

| # | Task | Status |
|---|------|--------|
| T3.4 | `MatchRepository` | ⬜ |
| T3.5 | `MatchService` + `MatchServiceImpl` | ⬜ |
| T3.6 | Business logic: auto-derive `lock_time` on create | ⬜ |
| T3.7 | Business logic: auto-set `season.league_lock_time` on first match | ⬜ |

### 3D: Controller & DTOs

| # | Task | Status |
|---|------|--------|
| T3.8 | `MatchController` — CRUD + status transition | ⬜ |
| T3.9 | Request/Response DTOs for Match | ⬜ |

### 3E: Tests

| # | Task | Status |
|---|------|--------|
| T3.10 | Unit tests for `MatchService` (lock_time derivation, league_lock_time logic) | ⬜ |
| T3.11 | Controller tests for Match endpoints | ⬜ |

---

## Sprint 4: Predictions (⬜ Not Started)

### 4A: Database Migration

| # | Task | Status |
|---|------|--------|
| T4.1 | Flyway `V5__predictions.sql` — `match_predictions`, `league_predictions` tables + DB triggers | ⬜ |
| T4.2 | DB trigger: `prevent_locked_match_prediction` (blocks insert/update after lock_time) | ⬜ |
| T4.3 | DB trigger: `prevent_locked_league_prediction` (blocks insert/update after league_lock_time) | ⬜ |

### 4B: Entities

| # | Task | Status |
|---|------|--------|
| T4.4 | `MatchPrediction` entity | ⬜ |
| T4.5 | `LeaguePrediction` entity | ⬜ |

### 4C: Repositories

| # | Task | Status |
|---|------|--------|
| T4.6 | `MatchPredictionRepository` | ⬜ |
| T4.7 | `LeaguePredictionRepository` | ⬜ |

### 4D: Services

| # | Task | Status |
|---|------|--------|
| T4.8 | `MatchPredictionService` + `MatchPredictionServiceImpl` | ⬜ |
| T4.9 | Business logic: head-to-head visibility (post-lock only) | ⬜ |
| T4.10 | `LeaguePredictionService` + `LeaguePredictionServiceImpl` | ⬜ |
| T4.11 | Business logic: validate no duplicate positions per user/season | ⬜ |

### 4E: Controllers & DTOs

| # | Task | Status |
|---|------|--------|
| T4.12 | `MatchPredictionController` — submit, update, view own, view all (post-lock) | ⬜ |
| T4.13 | `LeaguePredictionController` — submit, update, view own, view all (post-lock) | ⬜ |
| T4.14 | Request/Response DTOs for both prediction types | ⬜ |

### 4F: Tests

| # | Task | Status |
|---|------|--------|
| T4.15 | Unit tests for prediction business logic | ⬜ |
| T4.16 | Controller tests for prediction endpoints | ⬜ |
| T4.17 | Integration test verifying DB trigger blocks prediction after lock | ⬜ |

---

## Sprint 5: Results & Scoring (⬜ Not Started)

### 5A: Database Migration

| # | Task | Status |
|---|------|--------|
| T5.1 | Flyway `V6__results_scores.sql` — `match_results`, `prediction_scores`, `user_season_scores` | ⬜ |

### 5B: Entities & Enums

| # | Task | Status |
|---|------|--------|
| T5.2 | `MatchResult` entity | ⬜ |
| T5.3 | `PredictionScore` entity (no soft delete, immutable) | ⬜ |
| T5.4 | `UserSeasonScore` entity | ⬜ |
| T5.5 | `PredictionType` enum (MATCH_WINNER, TOSS_WINNER, PLAYER_OF_MATCH, LEAGUE_POSITION) | ⬜ |

### 5C: Repositories

| # | Task | Status |
|---|------|--------|
| T5.6 | `MatchResultRepository` | ⬜ |
| T5.7 | `PredictionScoreRepository` | ⬜ |
| T5.8 | `UserSeasonScoreRepository` | ⬜ |

### 5D: Services

| # | Task | Status |
|---|------|--------|
| T5.9 | `ResultService` + `ResultServiceImpl` — publish result (ADMIN only) | ⬜ |
| T5.10 | `ScoringService` — async match point calculation (`@Async`) | ⬜ |
| T5.11 | Scoring logic: MATCH_WINNER (include tie rule), TOSS_WINNER, PLAYER_OF_MATCH | ⬜ |
| T5.12 | `LeaderboardService` — recalculate `user_season_scores` with RANK() | ⬜ |
| T5.13 | `LeaderboardService` — league scoring on season close | ⬜ |

### 5E: Controllers & DTOs

| # | Task | Status |
|---|------|--------|
| T5.14 | `ResultController` — publish and view result | ⬜ |
| T5.15 | `LeaderboardController` — paginated leaderboard + personal score | ⬜ |
| T5.16 | Request/Response DTOs for results and leaderboard | ⬜ |

### 5F: Tests

| # | Task | Status |
|---|------|--------|
| T5.17 | Unit tests for scoring logic (tie rule, correct/incorrect predictions) | ⬜ |
| T5.18 | Unit tests for leaderboard ranking (equal points = same rank) | ⬜ |
| T5.19 | Controller tests for result and leaderboard endpoints | ⬜ |

---

## Sprint 6: Email Notifications (⬜ Not Started)

### 6A: Database Migration

| # | Task | Status |
|---|------|--------|
| T6.1 | Flyway `V7__email_logs.sql` — `email_logs` table + indexes | ⬜ |

### 6B: Entities & Enums

| # | Task | Status |
|---|------|--------|
| T6.2 | `EmailLog` entity | ⬜ |
| T6.3 | `EmailType` enum (WELCOME, MATCH_REMINDER, LEAGUE_LOCKED, RESULT_UPDATE, LEADERBOARD_UPDATED, BULK_COMMUNICATION) | ⬜ |
| T6.4 | `EmailStatus` enum (PENDING, SENT, FAILED) | ⬜ |

### 6C: Repository & Service

| # | Task | Status |
|---|------|--------|
| T6.5 | `EmailLogRepository` | ⬜ |
| T6.6 | `EmailService` interface + `EmailServiceImpl` | ⬜ |
| T6.7 | `MailConfig` — configure `JavaMailSender` from env vars | ⬜ |
| T6.8 | Welcome email on user registration | ⬜ |
| T6.9 | Result update alert to admin on result publish | ⬜ |
| T6.10 | Leaderboard updated alert to admin on recalculation complete | ⬜ |

### 6D: Scheduled Tasks

| # | Task | Status |
|---|------|--------|
| T6.11 | `MatchReminderScheduler` — find matches locking in N hours; email users with no prediction | ⬜ |
| T6.12 | `LeagueLockScheduler` — send LEAGUE_LOCKED emails when league_lock_time passes | ⬜ |
| T6.13 | `SchedulerConfig` — cron expressions configurable via env vars | ⬜ |

### 6E: Admin Bulk Communication

| # | Task | Status |
|---|------|--------|
| T6.14 | `AdminEmailController` — bulk send endpoint + email log view | ⬜ |
| T6.15 | Bulk send service: batch processing (configurable batch size) | ⬜ |
| T6.16 | Request/Response DTOs for bulk email | ⬜ |

### 6F: Tests

| # | Task | Status |
|---|------|--------|
| T6.17 | Unit tests for email service (mock JavaMailSender) | ⬜ |
| T6.18 | Tests for scheduler logic (match reminder, league lock) | ⬜ |

---

## Sprint 7: Cross-Cutting Concerns & Hardening (⬜ Not Started)

| # | Task | Status | Notes |
|---|------|--------|-------|
| T7.1 | Review all endpoints for consistent `ApiResponse<T>` envelope | ⬜ | |
| T7.2 | Ensure all list endpoints support pagination, sort, search | ⬜ | |
| T7.3 | Add `@Schema` annotations to all DTOs for OpenAPI | ⬜ | |
| T7.4 | Validate all CLOSED season guard conditions | ⬜ | |
| T7.5 | Verify DB triggers work end-to-end (integration test) | ⬜ | |
| T7.6 | Verify `prediction_scores` has no direct API write path | ⬜ | |
| T7.7 | Configure Logback: console + rolling file + per-level | ⬜ | |
| T7.8 | Add correlation ID to request logs (MDC) | ⬜ | |
| T7.9 | Verify soft delete filters across all repositories | ⬜ | |
| T7.10 | Final review of `SecurityConfig` role guards on all routes | ⬜ | |
| T7.11 | Update `README.md` with all API endpoints | ⬜ | |
| T7.12 | Verify app starts cleanly from `git clone` + env setup | ⬜ | |
| T7.13 | Write `DECISIONS.md` with full decision log | ⬜ | |
| T7.14 | Compose `AI-PROMPTS.md` documenting all AI tool usage | ⬜ | |

---

## Dependency Map

```
Sprint 1 (Auth/Users) ──────────────────────────► Must be first
Sprint 2 (League/Season/Team/Player) ──────────► Requires Sprint 1
Sprint 3 (Match Management) ───────────────────► Requires Sprint 2
Sprint 4 (Predictions) ────────────────────────► Requires Sprint 3
Sprint 5 (Results & Scoring) ──────────────────► Requires Sprint 4
Sprint 6 (Email Notifications) ────────────────► Requires Sprint 5
Sprint 7 (Hardening) ──────────────────────────► After all others
```

---

## Summary

| Sprint | Domain | Tasks | Status |
|--------|--------|-------|--------|
| Sprint 1 | Foundation + Auth + Users | 24 | ✅ Complete |
| Sprint 2 | League + Season + Team + Player | 25 | ⬜ Not Started |
| Sprint 3 | Match Management | 11 | ⬜ Not Started |
| Sprint 4 | Predictions | 17 | ⬜ Not Started |
| Sprint 5 | Results + Scoring + Leaderboard | 19 | ⬜ Not Started |
| Sprint 6 | Email Notifications | 18 | ⬜ Not Started |
| Sprint 7 | Cross-cutting + Hardening | 14 | ⬜ Not Started |
| **Total** | | **128** | **24 done / 104 remaining** |
