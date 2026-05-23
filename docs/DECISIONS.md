# Architecture & Design Decisions

This document records the significant design decisions made during implementation of the Family League backend.

---

## D-01: Soft Delete Pattern

**Decision:** All entities use a `deleted` boolean column (`is_deleted` in DB) rather than physical deletes.  
**Reason:** Predictions, scores, and audit trails must remain queryable even after a league/season/team is removed.  
**Impact:** All repository methods use `DeletedFalse` suffix on find methods.

---

## D-02: UUID Primary Keys

**Decision:** All entity IDs are UUID v4, generated at the database or application layer via `@GeneratedValue(strategy = GenerationType.UUID)`.  
**Reason:** Prevents sequential ID enumeration in API responses; suitable for distributed inserts.  
**Impact:** All path variables are UUID type.

---

## D-03: JWT Stateless Authentication

**Decision:** Stateless JWT bearer tokens; no server-side session storage.  
**Reason:** Horizontally scalable; no sticky sessions required.  
**Impact:** Every request must carry a valid Bearer token. Token expiry defaults to 24 hours.

---

## D-04: Flyway Migrations + `validate` DDL

**Decision:** JPA `ddl-auto=validate`. All schema changes go through numbered Flyway migrations.  
**Reason:** Prevents schema drift between environments; migrations are tracked and auditable.  
**Impact:** Any new entity requires a corresponding Flyway SQL file before the app starts.

---

## D-05: Spring Data Auditing for Timestamps

**Decision:** `created_at`, `updated_at`, `created_by`, `updated_by` are populated automatically via `@EnableJpaAuditing` with `AuditorAwareImpl`.  
**Reason:** Avoids manually setting audit fields in every service method.

---

## D-06: Prediction Lock at DB Level (Triggers)

**Decision:** DB triggers (`trg_match_prediction_lock`, `trg_league_prediction_lock`) prevent inserts/updates to predictions after the lock time, independently of application-layer checks.  
**Reason:** Defence in depth — DB enforces the invariant even if the application layer is bypassed (e.g., direct DB clients, future microservices).  
**Impact:** Application layer also checks the lock time first (better error messages); DB trigger is a backstop.

---

## D-07: 422 for Validation Errors

**Decision:** `@Valid` / `@Validated` failures return HTTP 422 UNPROCESSABLE_ENTITY, not 400.  
**Reason:** RFC 4918 — 422 more precisely signals that the request was well-formed but semantically invalid.

---

## D-08: Async Scoring via `@Async`

**Decision:** `ScoringServiceImpl.calculateMatchScores()` and `LeaderboardServiceImpl.recalculateLeaderboard()` run asynchronously after a result is published.  
**Reason:** Score calculation and leaderboard rebuild can be expensive; the admin's result-publish request should return immediately.  
**Impact:** Scores and leaderboard may lag by seconds after a result is published. `ThreadPoolTaskExecutor` with 5 core / 10 max threads handles concurrency.

---

## D-09: Immutable Prediction Score Records

**Decision:** `PredictionScore` does not extend `BaseEntity` (no `is_deleted`, no audit fields). Corrections are stored as new rows with negative `points_awarded`.  
**Reason:** Immutable ledger — never rewrite history, only append corrections.  
**Impact:** Totals are computed as `SUM(points_awarded)` per user per season. The leaderboard recalculation handles this correctly.

---

## D-10: Partial Predictions Allowed

**Decision:** All three prediction fields (`predictedWinnerTeam`, `predictedTossWinner`, `predictedPlayerOfMatch`) are nullable. A user can submit only some.  
**Reason:** Maximises participation — users may not know all outcomes.  
**Impact:** Scoring only awards points for the fields that were predicted correctly.

---

## D-11: Predictions Visible Only After Lock

**Decision:** `getAllPredictions()` throws 403 if the match lock time has not passed yet.  
**Reason:** Prevents users from copying others' predictions before the window closes.

---

## D-12: League Predictions Require Complete Standings

**Decision:** `submitLeaguePredictions()` validates that positions are contiguous from 1 to N (total teams in season), with no duplicates.  
**Reason:** Partial league standings would make scoring ambiguous.

---

## D-13: First Match Sets League Lock Time

**Decision:** When the first match is created for a season, `Season.leagueLockTime` is set to `match.startTime - leagueLockHours`. Subsequent match creations do not change it.  
**Reason:** League predictions should close before any match is played (so no match results influence the season prediction).

---

## D-14: Match Status Transition Guard

**Decision:** Match status may only transition: SCHEDULED→LIVE, SCHEDULED→CANCELLED, LIVE→COMPLETED, LIVE→CANCELLED.  
**Reason:** Prevents nonsensical transitions (e.g., COMPLETED→SCHEDULED).

---

## D-15: Season Status Transition Guard

**Decision:** Season status may only transition: UPCOMING→IN_PROGRESS, IN_PROGRESS→COMPLETED, COMPLETED→CLOSED.  
**Reason:** Ensures seasons follow a linear lifecycle with no backward steps.

---

## D-16: Email Never Throws

**Decision:** `EmailServiceImpl.sendEmail()` catches all exceptions and logs them at ERROR level, then saves the log with `status=FAILED`. It does not re-throw.  
**Reason:** Email delivery failure should never abort the primary operation (result publish, registration, etc.).

---

## D-17: Admin Submits Final League Standings Explicitly

**Decision:** The COMPLETED→CLOSED season transition is handled by `POST /v1/seasons/{id}/close` with a `FinalStandingsRequest` body, not by the generic `PATCH /seasons/{id}/status`.  
**Reason:** League score calculation requires the admin to declare the actual final team positions. There is no reliable way to derive them from match results (e.g., net run rate tiebreakers are not tracked).  
**Impact:** Season closure and league scoring are atomic from the admin's perspective.

---

## D-18: Bulk Email Batch Processing

**Decision:** Bulk emails are processed in configurable batches (default 50) with per-email exception handling.  
**Reason:** A single failed recipient should not abort delivery to hundreds of others. Batch size limits memory pressure for large user bases.
