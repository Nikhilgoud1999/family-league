# Business Requirements Document (BRD)
## Family League – Prediction Platform Backend
**Version:** 1.0  
**Date:** 2026-05-23  
**Status:** Approved

---

## 1. Executive Summary

Family League is a backend service enabling family and friends to predict outcomes of real-world sports leagues and individual matches, accumulate points for correct predictions, and compete on a shared leaderboard — all within a structured, admin-managed platform.

---

## 2. Business Objectives

| # | Objective |
|---|-----------|
| BO-1 | Enable a group of users to participate in a sports prediction game tied to a real-world league |
| BO-2 | Support multiple leagues and multiple seasons of each league |
| BO-3 | Provide fair, automated, server-calculated scoring with no manual manipulation |
| BO-4 | Ensure prediction integrity via time-locked prediction windows |
| BO-5 | Keep all participants informed via automated email notifications |
| BO-6 | Provide admin users with tools to manage the entire lifecycle of a league/season |

---

## 3. Stakeholders

| Role | Description | Access Level |
|------|-------------|--------------|
| **Admin** | Manages leagues, seasons, matches, results, and users | Full platform management |
| **User** | Participates by submitting predictions and viewing leaderboards | Scoped to own predictions + public leaderboard |
| **System** | Automated scheduler for lock enforcement, notifications, score recalculation | Internal only |

---

## 4. Scope

### In Scope
- Backend REST API (Spring Boot / Java)
- Authentication and role-based authorization
- League, season, team, player management (Admin)
- Match scheduling with prediction windows
- Match-level predictions: winner, toss winner, player of the match
- League-level predictions: full team standings (1st to nth position)
- Admin-controlled result publishing
- Server-side point calculation and leaderboard ranking
- Email notifications (scheduled and event-triggered)
- Full audit trail on all data changes
- Soft-delete on all records

### Out of Scope
- Frontend / User Interface
- Mobile application
- Third-party live score integration
- Payment processing

---

## 5. Business Rules

### BR-01: Prediction Windows
- Match prediction window closes **1 hour before** the match start time.
- League prediction window closes **4 hours before** the first match start time of the season.
- Once closed, no prediction can be created or modified — enforced at the database level.

### BR-02: Prediction Visibility
- Users may NOT view each other's predictions while the prediction window is open.
- Head-to-head predictions become visible only after the prediction window closes.

### BR-03: Scoring Rules
- Each correct prediction earns exactly **1 point**.
- Scorable match prediction fields: match winner, toss winner, player of the match.
- League predictions: 1 point per team correctly placed at its final position.
- **Tie rule:** If a match ends in a tie, any user who predicted either team as the winner earns the point.
- Points are **never accepted via API** — the system calculates them exclusively.

### BR-04: Admin Result Publishing
- Only Admin users can publish match results.
- Publishing a result immediately triggers async leaderboard recalculation.
- Admin receives an email notification after each recalculation completes.

### BR-05: League Lifecycle
- A league season follows: `UPCOMING → IN_PROGRESS → COMPLETED → CLOSED`.
- A `CLOSED` season is fully immutable — no changes, even by Admin.
- Teams are independent of seasons; the same team entity participates in multiple seasons.

### BR-06: User Notifications
- Users who have not submitted a prediction receive a reminder email before the prediction window closes.
- Admin receives result-update and leaderboard-recalculation email alerts.
- All emails are persisted in the `email_logs` table with full metadata.

### BR-07: Data Integrity
- No record is permanently deleted (soft delete everywhere).
- All data changes are captured with audit fields: `created_at`, `created_by`, `updated_at`, `updated_by`.
- `prediction_scores` is immutable — corrections use negative-point reversal rows, not deletes.

### BR-08: Admin Communication
- Admin can broadcast custom messages to selected users filtered by event type.

---

## 6. Functional Requirements

| ID | Module | Requirement |
|----|--------|-------------|
| FR-01 | Auth | Users register with username, email, and password |
| FR-02 | Auth | Login returns a JWT token; all protected routes require it |
| FR-03 | Auth | Role-based access: ADMIN routes are protected from USER access |
| FR-04 | User | Users can update their profile (name, avatar) |
| FR-05 | League | Admin creates leagues (umbrella definition) |
| FR-06 | Season | Admin creates seasons under a league; season lifecycle is managed by admin |
| FR-07 | Team | Admin manages a master list of teams (independent of seasons) |
| FR-08 | Player | Admin manages players belonging to teams |
| FR-09 | Season-Team | Admin assigns teams to a season via a season_teams relationship |
| FR-10 | Match | Admin creates matches with a scheduled start time; lock_time auto-derived |
| FR-11 | Match Prediction | Users submit predictions before the lock time |
| FR-12 | League Prediction | Users predict full team standings before league lock time |
| FR-13 | Result | Admin publishes results for completed matches |
| FR-14 | Scoring | System calculates points server-side after each result publication |
| FR-15 | Leaderboard | Leaderboard is recalculated asynchronously and stored per season |
| FR-16 | Email | Scheduled reminders sent to users who haven't predicted before window closes |
| FR-17 | Email | Admin receives alerts for result updates and leaderboard recalculations |
| FR-18 | Email | All emails persisted in email_logs |
| FR-19 | Admin Comms | Admin can bulk-send custom emails to selected users |
| FR-20 | Audit | All entity changes captured with full audit metadata |

---

## 7. Non-Functional Requirements

| ID | Category | Requirement |
|----|----------|-------------|
| NFR-01 | Security | HTTPS required (local certs acceptable in dev) |
| NFR-02 | Security | JWT token-based session management |
| NFR-03 | Security | Admin routes protected by role-based authorization |
| NFR-04 | Security | Prediction lock enforced at database level (triggers) |
| NFR-05 | Performance | Leaderboard recalculation runs asynchronously (non-blocking) |
| NFR-06 | Reliability | All emails are logged whether sent successfully or not |
| NFR-07 | Maintainability | Flyway manages all database migrations |
| NFR-08 | Observability | Console and file logging at configurable levels |
| NFR-09 | Configurability | Lock hours, SMTP settings, JWT expiry all configurable via environment variables |
| NFR-10 | Pagination | All list endpoints support pagination, search, and sort |

---

## 8. Constraints

- Backend only — no UI in scope.
- Spring Boot (Java) is mandated.
- PostgreSQL is the required data store.
- No hardcoded credentials or API keys in the codebase.
- Points can never be submitted or overridden via any API.

---

## 9. Assumptions

1. The real-world league schedule is manually entered by the Admin.
2. Match results are manually published by the Admin after the actual result.
3. A single instance of the application serves all users (no multi-tenancy).
4. Email delivery uses SMTP (configurable provider).
5. The system clock is the authoritative time source for lock enforcement.

---

## 10. Decision Log

| # | Decision | Justification |
|---|----------|---------------|
| D-01 | League / Season separation | Requirements explicitly state "League as umbrella, Season as instance" — enables multi-year tracking without data duplication |
| D-02 | Teams independent of seasons | Same team entity reused across seasons; `season_teams` is the participation fact table |
| D-03 | DB-level prediction lock via triggers | Application-layer checks can be bypassed; DB triggers cannot — satisfies security requirement |
| D-04 | Immutable `prediction_scores` | Points are financial-like records; corrections use negative-row reversal for full auditability |
| D-05 | PostgreSQL over MySQL | Native UUID support, partial indexes, superior JSONB support for future extensibility |
| D-06 | Async leaderboard recalculation | Prevents blocking the result-publish API on potentially expensive aggregation queries |
