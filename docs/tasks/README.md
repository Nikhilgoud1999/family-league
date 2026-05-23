# Implementation Tasks Index
## Family League – Prediction Platform Backend

Each task file contains: user stories covered, business rules applied, database migration, entities, repository, service interface + implementation logic, controller routes, all DTOs (request + response), tests, and acceptance criteria.

---

## Task List

| Task | Domain | Status | Sprint | Depends On |
|------|--------|--------|--------|------------|
| [TASK-01](TASK-01-foundation-project-setup.md) | Foundation & Project Setup | ✅ Complete | 1 | — |
| [TASK-02](TASK-02-authentication-user-management.md) | Authentication & User Management | ✅ Complete | 1 | TASK-01 |
| [TASK-03](TASK-03-league-season-management.md) | League & Season Management | ⬜ Not Started | 2 | TASK-02 |
| [TASK-04](TASK-04-team-player-management.md) | Team & Player Management | ⬜ Not Started | 2 | TASK-02 |
| [TASK-05](TASK-05-match-management.md) | Match Management | ⬜ Not Started | 3 | TASK-03, TASK-04 |
| [TASK-06](TASK-06-match-predictions.md) | Match Predictions | ⬜ Not Started | 4 | TASK-05 |
| [TASK-07](TASK-07-league-predictions.md) | League Predictions | ⬜ Not Started | 4 | TASK-05 |
| [TASK-08](TASK-08-results-scoring-leaderboard.md) | Results, Scoring & Leaderboard | ⬜ Not Started | 5 | TASK-06, TASK-07 |
| [TASK-09](TASK-09-email-notifications-scheduling.md) | Email Notifications & Scheduling | ⬜ Not Started | 6 | TASK-08 |
| [TASK-10](TASK-10-admin-bulk-communication.md) | Admin Bulk Communication | ⬜ Not Started | 6 | TASK-09 |
| [TASK-11](TASK-11-cross-cutting-hardening.md) | Cross-Cutting Concerns & Hardening | ⬜ Not Started | 7 | All above |
| [TASK-12](TASK-12-submission-checklist.md) | Submission Preparation | ⬜ Not Started | 7 | TASK-11 |

---

## Dependency Chain

```
TASK-01 (Foundation)
  └─► TASK-02 (Auth & Users)
        └─► TASK-03 (League & Season)  ──┐
        └─► TASK-04 (Team & Player)    ──┤
                                          └─► TASK-05 (Matches)
                                                └─► TASK-06 (Match Predictions)   ──┐
                                                └─► TASK-07 (League Predictions)  ──┤
                                                                                     └─► TASK-08 (Results & Scoring)
                                                                                           └─► TASK-09 (Email & Scheduling)
                                                                                                 └─► TASK-10 (Bulk Communication)
                                                                                                       └─► TASK-11 (Hardening)
                                                                                                             └─► TASK-12 (Submission)
```

---

## What Each Task File Contains

Each task is a self-contained implementation spec including:

1. **Overview** — what this task does and why
2. **User Stories** — which US-x.x stories are fulfilled
3. **Business Rules** — which BR-xx rules from the BRD apply
4. **Database Migration** — exact SQL for Flyway migration file
5. **Entities** — JPA entity class sketches
6. **Enums** — required enum types
7. **Repositories** — Spring Data JPA interface with all required methods
8. **Services** — interface + key implementation logic (business rules in pseudo-code)
9. **Controllers** — all route mappings with role guards
10. **DTOs** — exact JSON request and response shapes with validation rules
11. **Tests** — unit test cases and controller test cases required
12. **Acceptance Criteria** — checkboxes to confirm completion

---

## Flyway Migration Plan

| Migration File | Task | Tables |
|---------------|------|--------|
| `V1__init_schema.sql` | TASK-01 | `users` |
| `V2__leagues_seasons.sql` | TASK-03 | `leagues`, `seasons` |
| `V3__teams_players.sql` | TASK-04 | `teams`, `players`, `season_teams` |
| `V4__matches.sql` | TASK-05 | `matches` |
| `V5__predictions.sql` | TASK-06 + TASK-07 | `match_predictions`, `league_predictions`, DB triggers |
| `V6__results_scores.sql` | TASK-08 | `match_results`, `prediction_scores`, `user_season_scores` |
| `V7__email_logs.sql` | TASK-09 | `email_logs` |
