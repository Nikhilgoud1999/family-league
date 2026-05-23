# Product Requirements Document (PRD)
## Family League – Prediction Platform Backend
**Version:** 1.0  
**Date:** 2026-05-23  
**Status:** Active

---

## 1. Product Overview

Family League is a RESTful backend platform where a group of users predicts the outcomes of real sports leagues and individual matches. The platform manages the full lifecycle — from league creation by admins to result publishing, point calculation, leaderboard rankings, and email notifications — all exposed via a well-documented JSON API.

---

## 2. User Personas

### Persona 1: Admin
- Creates and manages leagues, seasons, teams, players, and matches
- Publishes match results
- Monitors the leaderboard and manages the season close
- Sends bulk communications to users

### Persona 2: Regular User
- Self-registers and logs in
- Submits predictions for matches and league standings
- Views their own score and the leaderboard
- Receives email reminders and notifications

---

## 3. Product Features

### Feature 1: Authentication & User Management
**Priority:** P0 — Must Have  
**Status:** ✅ Implemented

| ID | Feature | Description |
|----|---------|-------------|
| F1-1 | User Registration | Self-register with username, email, password |
| F1-2 | User Login | Authenticate and receive JWT token |
| F1-3 | Profile Management | Update name, avatar URL |
| F1-4 | Admin User Management | Admin creates, lists, updates, and soft-deletes users |
| F1-5 | JWT Auth | All protected endpoints require Bearer JWT |
| F1-6 | Role-based Access | ADMIN vs USER role enforced on every route |

**Acceptance Criteria:**
- Registration fails if email or username already exists
- JWT has configurable expiry (default 24 h)
- Soft-deleted users cannot log in
- Admin can search/filter users with pagination

---

### Feature 2: League & Season Management
**Priority:** P0 — Must Have  
**Status:** ⬜ Not Started

| ID | Feature | Description |
|----|---------|-------------|
| F2-1 | Create League | Admin creates an umbrella league (e.g., "IPL") |
| F2-2 | Create Season | Admin creates a season under a league (e.g., "IPL 2024") |
| F2-3 | Season Lifecycle | Admin transitions season: UPCOMING → IN_PROGRESS → COMPLETED → CLOSED |
| F2-4 | Close Season | Closing is irreversible; no further edits allowed |
| F2-5 | List Leagues/Seasons | Paginated list with search and sort |

**Acceptance Criteria:**
- League name must be unique
- Season is always associated with a league
- A closed season returns 403 on any write attempt
- `league_lock_time` is auto-set when the first match is created (start_time − 4 hrs)

---

### Feature 3: Team & Player Management
**Priority:** P0 — Must Have  
**Status:** ⬜ Not Started

| ID | Feature | Description |
|----|---------|-------------|
| F3-1 | Create Team | Admin creates master team entries |
| F3-2 | Manage Players | Admin creates/updates players tied to a team |
| F3-3 | Assign Teams to Season | Admin links teams to a specific season |
| F3-4 | List Teams/Players | Paginated list accessible to all authenticated users |

**Acceptance Criteria:**
- Team names must be unique
- Players reference a valid team
- A team may be assigned to a season only once
- Deactivated players are excluded from prediction options

---

### Feature 4: Match Management
**Priority:** P0 — Must Have  
**Status:** ⬜ Not Started

| ID | Feature | Description |
|----|---------|-------------|
| F4-1 | Create Match | Admin creates a match with two teams, date/time, venue |
| F4-2 | Auto Lock Time | System derives `lock_time = start_time − 1 hour` on save |
| F4-3 | Auto League Lock | System derives `league_lock_time = first match start_time − 4 hours` on first match save |
| F4-4 | Match Status | Admin transitions match status: SCHEDULED → LIVE → COMPLETED / CANCELLED |
| F4-5 | List Matches | Users can view all matches in a season |

**Acceptance Criteria:**
- A team cannot play itself (home_team ≠ away_team)
- Both teams must be registered in the season
- match_number must be unique within a season
- Cancelled matches award no points

---

### Feature 5: Match Predictions
**Priority:** P0 — Must Have  
**Status:** ⬜ Not Started

| ID | Feature | Description |
|----|---------|-------------|
| F5-1 | Submit Prediction | User submits winner, toss winner, player-of-match prediction |
| F5-2 | Edit Prediction | User can update prediction before lock time |
| F5-3 | Lock Enforcement | Predictions blocked at DB level after lock_time |
| F5-4 | View Own Predictions | User views their own predictions at any time |
| F5-5 | View All Predictions | Head-to-head view only after prediction window closes |

**Acceptance Criteria:**
- At most one prediction row per user per match
- All three fields are optional (partial prediction allowed)
- POST/PUT returns 409 if lock_time has passed
- Admin cannot bypass the lock window

---

### Feature 6: League Predictions
**Priority:** P0 — Must Have  
**Status:** ⬜ Not Started

| ID | Feature | Description |
|----|---------|-------------|
| F6-1 | Submit League Prediction | User predicts final position (1 to n) for every team in the season |
| F6-2 | Edit League Prediction | Editable until league_lock_time |
| F6-3 | Lock Enforcement | DB trigger blocks changes after league_lock_time |
| F6-4 | View Predictions | Own predictions visible always; others' visible after lock |

**Acceptance Criteria:**
- One row per user-season-team
- No two teams at the same predicted position for the same user/season
- Returns 409 on submit after league_lock_time

---

### Feature 7: Match Results & Scoring
**Priority:** P0 — Must Have  
**Status:** ⬜ Not Started

| ID | Feature | Description |
|----|---------|-------------|
| F7-1 | Publish Result | Admin publishes winner, toss winner, player-of-match (or marks tie) |
| F7-2 | Score Calculation | System calculates match prediction scores server-side |
| F7-3 | Leaderboard Update | User season scores recalculated asynchronously |
| F7-4 | Admin Notification | Admin emailed when leaderboard recalculation completes |
| F7-5 | View Leaderboard | Paginated leaderboard for any season |
| F7-6 | Tie Handling | Tie = both teams eligible for match winner point |

**Acceptance Criteria:**
- Points API never accepts user-provided scores
- One result per match only
- Leaderboard recalculation is non-blocking (async)
- Equal-point users share the same rank (standard competition ranking)

---

### Feature 8: Email Notifications
**Priority:** P0 — Must Have  
**Status:** ⬜ Not Started

| ID | Feature | Description |
|----|---------|-------------|
| F8-1 | Match Reminder | Scheduled: sent to users who haven't predicted before lock |
| F8-2 | Result Update Alert | Admin notified when result is published |
| F8-3 | Leaderboard Alert | Admin notified when leaderboard recalculation completes |
| F8-4 | League Locked | Users notified when league prediction window closes |
| F8-5 | Welcome Email | Sent on user registration |
| F8-6 | Email Log | Every email (sent or failed) stored in email_logs |
| F8-7 | Bulk Communication | Admin selects users and sends custom message |

**Acceptance Criteria:**
- Scheduled emails driven by a cron/scheduler (not inline)
- Email log captures: recipient, subject, type, status, timestamps, error if failed
- Bulk send scoped to a configurable batch size

---

### Feature 9: Leaderboard & Scoring Views
**Priority:** P1 — Should Have  
**Status:** ⬜ Not Started

| ID | Feature | Description |
|----|---------|-------------|
| F9-1 | Season Leaderboard | Paginated ranked list of users by total points in a season |
| F9-2 | Personal Score Summary | User views their points breakdown per match/season |
| F9-3 | Prediction History | User views all their past predictions with correctness indicators |

**Acceptance Criteria:**
- Leaderboard sorted by rank (ascending), ties share rank
- Personal score shows points per prediction type
- Results hidden in prediction history if match result not yet published

---

## 4. API Design Principles

- All endpoints prefixed with `/api/v1`
- Consistent response envelope: `{ "success": bool, "data": ..., "message": ..., "timestamp": ... }`
- Paginated responses: `{ "content": [...], "page": n, "size": n, "totalElements": n, "totalPages": n }`
- HTTP status codes: 200 OK, 201 Created, 400 Bad Request, 401 Unauthorized, 403 Forbidden, 404 Not Found, 409 Conflict
- OpenAPI (Swagger) documentation auto-generated and accessible

---

## 5. Email Notification Matrix

| Trigger | Recipient | Type | Scheduled? |
|---------|-----------|------|-----------|
| User registration | User | WELCOME | No (instant) |
| Match about to lock (user has no prediction) | User | MATCH_REMINDER | Yes (scheduler) |
| League prediction window closed | User | LEAGUE_LOCKED | Yes (scheduler) |
| Admin publishes result | Admin | RESULT_UPDATE | No (event) |
| Leaderboard recalculation done | Admin | LEADERBOARD_UPDATED | No (event) |
| Admin bulk send | Selected users | BULK_COMMUNICATION | No (admin-triggered) |

---

## 6. Acceptance Criteria Summary

| Feature | Key Acceptance Criteria |
|---------|------------------------|
| Auth | JWT required on protected routes; role enforced per endpoint |
| League/Season | Closed seasons are immutable; lock times auto-derived |
| Match | Home ≠ away team; lock_time = start_time − 1 h |
| Predictions | DB-level lock enforced; no editing after window closes |
| Results | Admin only; points never accepted via API |
| Scoring | Async calculation; rank uses standard competition ranking |
| Email | All emails logged; scheduled via cron scheduler |

---

## 7. Out of Scope (for this version)

- OAuth / social login
- Real-time score push (WebSockets)
- Live match status from external sources
- Mobile notifications (push)
- Multi-language support
