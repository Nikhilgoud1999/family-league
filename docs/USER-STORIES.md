# User Stories
## Family League – Prediction Platform Backend
**Version:** 1.0  
**Date:** 2026-05-23

---

## Module 1: Authentication & User Management

### US-1.1 — User Registration
**As a** visitor,  
**I want to** register with a username, email, and password,  
**So that** I can participate in league predictions.

**Acceptance Criteria:**
- [ ] Registration requires: `username`, `email`, `password`
- [ ] Username and email must be unique; returns 409 if duplicate
- [ ] Password stored as BCrypt hash
- [ ] Role defaults to `USER`
- [ ] Returns `AuthResponse` with JWT token on success
- [ ] A WELCOME email is logged on successful registration

---

### US-1.2 — User Login
**As a** registered user,  
**I want to** log in with my email and password,  
**So that** I receive a JWT token to access the platform.

**Acceptance Criteria:**
- [ ] Accepts `email` + `password`
- [ ] Returns JWT token with configurable expiry
- [ ] Returns 401 if credentials are invalid
- [ ] Soft-deleted or inactive users cannot log in

---

### US-1.3 — View Own Profile
**As a** logged-in user,  
**I want to** view my own profile,  
**So that** I can see my account details.

**Acceptance Criteria:**
- [ ] `GET /users/me` returns current user's data
- [ ] Password hash never exposed in response

---

### US-1.4 — Update Own Profile
**As a** logged-in user,  
**I want to** update my display name and avatar URL,  
**So that** my profile reflects my current details.

**Acceptance Criteria:**
- [ ] Can update `first_name`, `last_name`, `avatar_url`
- [ ] Cannot change `role` or `email` via this endpoint
- [ ] Returns updated profile in response

---

### US-1.5 — Admin: List Users
**As an** admin,  
**I want to** see a paginated list of all users with search and sort,  
**So that** I can manage users effectively.

**Acceptance Criteria:**
- [ ] Supports `page`, `size`, `sortBy`, `sortDir` query params
- [ ] Supports `search` by username or email
- [ ] Excludes soft-deleted users by default
- [ ] Returns `PagedResponse<UserResponse>`

---

### US-1.6 — Admin: Create User
**As an** admin,  
**I want to** create a user with any role (including ADMIN),  
**So that** I can onboard new users and admins.

**Acceptance Criteria:**
- [ ] Admin can set `role` to ADMIN or USER
- [ ] Returns 403 if requested by a non-admin

---

### US-1.7 — Admin: Soft Delete User
**As an** admin,  
**I want to** deactivate a user account,  
**So that** they can no longer log in without permanently losing their data.

**Acceptance Criteria:**
- [ ] Sets `is_deleted = true`
- [ ] Deleted user receives 401 on next login attempt
- [ ] User data and history preserved in DB

---

## Module 2: League & Season Management

### US-2.1 — Admin: Create League
**As an** admin,  
**I want to** create a named league (e.g., "IPL"),  
**So that** I can group seasons under a single umbrella.

**Acceptance Criteria:**
- [ ] Requires `name` (unique), `sport`
- [ ] Optional: `description`
- [ ] Returns 409 if name already exists
- [ ] Accessible only to ADMIN

---

### US-2.2 — Admin: Create Season
**As an** admin,  
**I want to** create a season under a league (e.g., "IPL 2024"),  
**So that** participants can predict outcomes for this specific edition.

**Acceptance Criteria:**
- [ ] Requires `leagueId`, `name`, `startDate`
- [ ] Default status: `UPCOMING`
- [ ] `league_lock_time` is null until first match is created

---

### US-2.3 — Admin: Transition Season Status
**As an** admin,  
**I want to** move a season through its lifecycle states,  
**So that** the platform knows when predictions are open and when results are final.

**Acceptance Criteria:**
- [ ] Valid transitions: UPCOMING → IN_PROGRESS → COMPLETED → CLOSED
- [ ] `CLOSED` is irreversible
- [ ] Returns 403 on any write attempt to a CLOSED season

---

### US-2.4 — User: Browse Leagues and Seasons
**As a** user,  
**I want to** view a list of all leagues and their seasons,  
**So that** I can choose which season to participate in.

**Acceptance Criteria:**
- [ ] Paginated list with search and sort
- [ ] All authenticated users can view
- [ ] Response includes season status and prediction window info

---

## Module 3: Team & Player Management

### US-3.1 — Admin: Create Team
**As an** admin,  
**I want to** create a team in the master registry,  
**So that** it can be assigned to multiple seasons.

**Acceptance Criteria:**
- [ ] Requires `name` (unique), `shortName`
- [ ] Optional: `logoUrl`
- [ ] Team exists independently of any season

---

### US-3.2 — Admin: Manage Players
**As an** admin,  
**I want to** add players to a team and update their details,  
**So that** users can make player-of-match predictions.

**Acceptance Criteria:**
- [ ] Player requires `name`, `teamId`
- [ ] Optional: `jerseyNumber`, `playerRole`, `avatarUrl`
- [ ] Inactive players (`is_active = false`) excluded from prediction options

---

### US-3.3 — Admin: Assign Teams to Season
**As an** admin,  
**I want to** assign specific teams to a season,  
**So that** only participating teams are available for predictions.

**Acceptance Criteria:**
- [ ] A team can be assigned to a season only once (unique constraint)
- [ ] Only teams in the season's assigned list can be used in match creation

---

### US-3.4 — User: View Teams and Players
**As a** user,  
**I want to** view the teams and players in a season,  
**So that** I can make informed predictions.

**Acceptance Criteria:**
- [ ] Paginated list of teams with their players
- [ ] Available to all authenticated users

---

## Module 4: Match Management

### US-4.1 — Admin: Create Match
**As an** admin,  
**I want to** create a match with two teams, a venue, and a start time,  
**So that** users can submit predictions before the match.

**Acceptance Criteria:**
- [ ] Requires `seasonId`, `homeTeamId`, `awayTeamId`, `startTime`, `venue`, `matchNumber`
- [ ] `lock_time` auto-set to `start_time − 1 hour`
- [ ] `league_lock_time` set on season if this is the first match
- [ ] Home team ≠ away team
- [ ] Both teams must be assigned to the season

---

### US-4.2 — Admin: Update Match Status
**As an** admin,  
**I want to** update a match's status (LIVE, COMPLETED, CANCELLED),  
**So that** the system correctly reflects the current state of play.

**Acceptance Criteria:**
- [ ] SCHEDULED → LIVE → COMPLETED / CANCELLED
- [ ] CANCELLED matches award no points

---

### US-4.3 — User: View Match Schedule
**As a** user,  
**I want to** see all matches in a season with their status and lock times,  
**So that** I know when to submit my predictions.

**Acceptance Criteria:**
- [ ] Lists matches sorted by start_time
- [ ] Shows `lock_time` and current `status`
- [ ] Accessible to all authenticated users

---

## Module 5: Match Predictions

### US-5.1 — User: Submit Match Prediction
**As a** user,  
**I want to** predict the winner, toss winner, and player of the match before the lock time,  
**So that** I earn points if my predictions are correct.

**Acceptance Criteria:**
- [ ] Accepts: `predictedWinnerTeamId`, `predictedTossWinnerId`, `predictedPlayerOfMatchId` (all optional)
- [ ] Returns 409 if lock_time has already passed
- [ ] One prediction row per user per match
- [ ] DB trigger blocks the insert if lock_time passed

---

### US-5.2 — User: Edit Match Prediction
**As a** user,  
**I want to** update my prediction before the lock time,  
**So that** I can revise my pick if I change my mind.

**Acceptance Criteria:**
- [ ] PUT replaces all three fields (null = no prediction for that field)
- [ ] Returns 409 if lock_time has passed
- [ ] DB trigger blocks the update if lock_time passed

---

### US-5.3 — User: View Own Match Prediction
**As a** user,  
**I want to** see my current prediction for any match,  
**So that** I know what I've predicted.

**Acceptance Criteria:**
- [ ] Returns own prediction row with correctness flags after result is published
- [ ] Available at any time (pre and post lock)

---

### US-5.4 — User: View All Match Predictions (Head-to-Head)
**As a** user,  
**I want to** see everyone's predictions after the prediction window closes,  
**So that** I can compare picks with other participants.

**Acceptance Criteria:**
- [ ] Returns 403 if the match's lock_time has NOT yet passed
- [ ] Shows all predictions with correctness after result is published

---

## Module 6: League Predictions

### US-6.1 — User: Submit League Predictions
**As a** user,  
**I want to** predict the final standings of all teams in the season,  
**So that** I earn points for each correctly placed team.

**Acceptance Criteria:**
- [ ] One row per team: `{ teamId, predictedPosition }`
- [ ] Predicted positions must be 1 to n with no duplicates
- [ ] Returns 409 if league_lock_time has passed
- [ ] DB trigger blocks insert if lock time passed

---

### US-6.2 — User: Edit League Predictions
**As a** user,  
**I want to** change my league position predictions before the lock time,  
**So that** I can update my standings forecast.

**Acceptance Criteria:**
- [ ] Replaces all position predictions atomically
- [ ] Returns 409 if lock time has passed

---

### US-6.3 — User: View League Predictions (Post-Lock)
**As a** user,  
**I want to** compare my league predictions with others after the window closes,  
**So that** I can see who made what predictions.

**Acceptance Criteria:**
- [ ] Returns 403 if league_lock_time has NOT passed
- [ ] Own predictions always accessible regardless of lock state

---

## Module 7: Results & Scoring

### US-7.1 — Admin: Publish Match Result
**As an** admin,  
**I want to** publish the official outcome of a match,  
**So that** points can be calculated for all participants.

**Acceptance Criteria:**
- [ ] Accepts: `winnerTeamId` (null if tie), `tossWinnerTeamId`, `playerOfMatchId`, `isTie`
- [ ] Only ADMIN can call this endpoint
- [ ] Returns 409 if result already published (one result per match)
- [ ] Triggers async leaderboard recalculation after publish

---

### US-7.2 — System: Calculate Match Points (Async)
**As the** system,  
**I want to** calculate and record points for every prediction after a result is published,  
**So that** the leaderboard stays accurate without blocking the admin's request.

**Acceptance Criteria:**
- [ ] Runs asynchronously via `@Async`
- [ ] Inserts rows into `prediction_scores` (immutable, never updated)
- [ ] Tie rule: either team prediction earns +1
- [ ] Admin emailed when complete

---

### US-7.3 — System: Update Leaderboard
**As the** system,  
**I want to** recalculate and update `user_season_scores` after each result,  
**So that** users always see an up-to-date leaderboard.

**Acceptance Criteria:**
- [ ] RANK() OVER (PARTITION BY season_id ORDER BY total_points DESC)
- [ ] Equal points → same rank
- [ ] Stored in `user_season_scores.rank`

---

### US-7.4 — User: View Leaderboard
**As a** user,  
**I want to** see the ranked leaderboard for a season,  
**So that** I know how I compare to other participants.

**Acceptance Criteria:**
- [ ] Paginated and sorted by rank ascending
- [ ] Shows: user, total_points, rank
- [ ] Available to all authenticated users

---

### US-7.5 — User: View Personal Score Summary
**As a** user,  
**I want to** see a breakdown of my points per match and per prediction type,  
**So that** I understand what I predicted correctly.

**Acceptance Criteria:**
- [ ] Shows points by match
- [ ] Shows prediction type: MATCH_WINNER, TOSS_WINNER, PLAYER_OF_MATCH, LEAGUE_POSITION

---

## Module 8: Email Notifications

### US-8.1 — System: Send Match Reminder Email
**As the** system,  
**I want to** send a reminder email to users who haven't predicted a match,  
**So that** they don't miss the prediction window.

**Acceptance Criteria:**
- [ ] Triggered by a scheduler before match lock_time
- [ ] Only sent to users who have NOT yet submitted a prediction for the match
- [ ] Email logged in `email_logs` with type = MATCH_REMINDER

---

### US-8.2 — System: Send League Locked Notification
**As the** system,  
**I want to** notify all users when the league prediction window closes,  
**So that** they know no more changes can be made.

**Acceptance Criteria:**
- [ ] Sent when `league_lock_time` passes
- [ ] Email type = LEAGUE_LOCKED
- [ ] Logged in `email_logs`

---

### US-8.3 — System: Send Result Update Alert to Admin
**As the** system,  
**I want to** send an email to the admin when a result is published,  
**So that** admins are informed of any pending scoring actions.

**Acceptance Criteria:**
- [ ] Triggered immediately after result publish
- [ ] Email type = RESULT_UPDATE

---

### US-8.4 — System: Send Leaderboard Updated Alert to Admin
**As the** system,  
**I want to** notify the admin when leaderboard recalculation completes,  
**So that** admins can verify the updated standings.

**Acceptance Criteria:**
- [ ] Triggered after async recalculation completes
- [ ] Email type = LEADERBOARD_UPDATED

---

### US-8.5 — Admin: Send Bulk Communication
**As an** admin,  
**I want to** send a custom message to selected users,  
**So that** I can communicate announcements or updates to the group.

**Acceptance Criteria:**
- [ ] Admin selects target user IDs and provides subject + body
- [ ] Sent to all selected users
- [ ] Each email logged in `email_logs` with type = BULK_COMMUNICATION
- [ ] Processed in batches (configurable batch size)

---

### US-8.6 — Admin: View Email Logs
**As an** admin,  
**I want to** see a log of all emails sent or attempted,  
**So that** I can audit notifications and investigate failures.

**Acceptance Criteria:**
- [ ] Paginated log with filter by `email_type` and `status`
- [ ] Shows: recipient, subject, type, status, sent_at, error_message
- [ ] Accessible only to ADMIN
