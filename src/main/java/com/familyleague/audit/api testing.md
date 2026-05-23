# Family League API — Tested Payloads

**Base URL:** `http://localhost:8080/api/v1`
**Swagger UI:** `http://localhost:8080/api/swagger-ui.html`
**All 53 endpoint variations tested and working.**

---

## Bugs Fixed During Testing

| # | Bug | Fix Applied |
|---|-----|-------------|
| 1 | `SecurityConfig` wildcard `POST /v1/matches/**` (ADMIN) was blocking USER predictions (403) | Moved specific sub-path rules above wildcard rules |
| 2 | `LazyInitializationException` on all GET endpoints | Added class-level `@Transactional(readOnly = true)` to all 12 service implementations |
| 3 | Async scoring ran before parent transaction committed — `MatchResult not found` | Used `TransactionSynchronizationManager.afterCommit()` in `ResultServiceImpl` |
| 4 | `recalculateLeaderboard` was `@Async` causing same race condition inside scoring | Removed `@Async` (already runs inside the async `calculateMatchScores` thread) |
| 5 | `email_logs` table missing `created_by`, `updated_by`, `version` columns | Added V8 Flyway migration |
| 6 | Login uses `identifier` field, not `email` | Documented below |
| 7 | `CreateLeagueRequest` requires `sport` field | Documented below |
| 8 | `CreateSeasonRequest` requires `startDate` (LocalDate `YYYY-MM-DD`) | Documented below |
| 9 | `CreatePlayerRequest` uses `playerRole`, not `role` | Documented below |

---

## Important Timing Rules

| Rule | Value |
|------|-------|
| Match lock time | `startTime - 1 hour` (predictions blocked after this) |
| League lock time | First match `startTime - 4 hours` (league predictions blocked after this) |
| Safe match startTime for testing | At least **5 hours** from now keeps both windows open |
| GET all predictions | Only visible after lock window closes — returns 409 while open |

---

## STEP 1 — Register User

```
POST /v1/auth/register
Content-Type: application/json
```
```json
{
  "username": "player1",
  "email": "player1@test.com",
  "password": "Player@123"
}
```
**Response 201:**
```json
{
  "success": true,
  "message": "Registration successful",
  "data": {
    "accessToken": "<JWT_TOKEN>",
    "tokenType": "Bearer",
    "expiresIn": 86400000,
    "user": { "id": "<USER_ID>", "username": "player1", "email": "player1@test.com", "role": "USER" }
  }
}
```
> All users registered via this endpoint get role `USER`. To create the first ADMIN, register then run in DB:
> `UPDATE users SET role = 'ADMIN' WHERE email = 'admin@test.com';`

---

## STEP 2 — Login

```
POST /v1/auth/login
Content-Type: application/json
```
```json
{
  "identifier": "admin@test.com",
  "password": "Admin@123"
}
```
> Field name is `identifier` (NOT `email`). Accepts either email or username.

**Response 200:** Same structure as register — contains `accessToken`.

Use on all subsequent requests: `Authorization: Bearer <accessToken>`

---

## STEP 3 — Get Current User

```
GET /v1/users/me
Authorization: Bearer <TOKEN>
```
**Response 200:**
```json
{
  "success": true,
  "data": { "id": "<USER_ID>", "username": "player1", "email": "player1@test.com", "role": "USER", "active": true }
}
```

---

## STEP 4 — League (ADMIN)

**Create:**
```
POST /v1/leagues
Authorization: Bearer <ADMIN_TOKEN>
Content-Type: application/json
```
```json
{
  "name": "IPL 2026",
  "description": "Indian Premier League 2026",
  "sport": "Cricket"
}
```
> `name` and `sport` are required.

**Response 201:** `{ "success": true, "message": "League created", "data": { "id": "<LEAGUE_ID>", ... } }`

**Update:**
```
PUT /v1/leagues/{id}
Authorization: Bearer <ADMIN_TOKEN>
Content-Type: application/json
```
```json
{ "description": "Updated description", "sport": "Cricket" }
```

**Other endpoints:**
```
GET    /v1/leagues?page=0&size=10&search=IPL    — list (authenticated)
GET    /v1/leagues/{id}                          — get one (authenticated)
DELETE /v1/leagues/{id}                          — soft delete, returns 204 (ADMIN)
```

---

## STEP 5 — Season (ADMIN)

**Create:**
```
POST /v1/leagues/{leagueId}/seasons
Authorization: Bearer <ADMIN_TOKEN>
Content-Type: application/json
```
```json
{
  "name": "IPL 2026 Season 1",
  "description": "Main tournament",
  "startDate": "2026-06-01",
  "endDate": "2026-09-30"
}
```
> `name` and `startDate` are required. `startDate` format: `YYYY-MM-DD`.

**Response 201:** `{ "success": true, "message": "Season created", "data": { "id": "<SEASON_ID>", "status": "UPCOMING", "leagueLockTime": null, ... } }`

**Update:**
```
PUT /v1/seasons/{id}
Authorization: Bearer <ADMIN_TOKEN>
Content-Type: application/json
```
```json
{ "name": "Updated Name", "description": "Updated desc", "endDate": "2026-10-15" }
```

**Status transition:**
```
PATCH /v1/seasons/{id}/status
Authorization: Bearer <ADMIN_TOKEN>
Content-Type: application/json
```
```json
{ "status": "IN_PROGRESS" }
```
Valid transitions: `UPCOMING→IN_PROGRESS`, `IN_PROGRESS→COMPLETED`. For COMPLETED→CLOSED use `/close` endpoint.

**Other endpoints:**
```
GET    /v1/leagues/{id}/seasons?page=0&size=10  — list (authenticated)
GET    /v1/seasons/{id}                          — get one (authenticated)
DELETE /v1/seasons/{id}                          — soft delete, returns 204 (ADMIN)
```

---

## STEP 6 — Teams (ADMIN)

**Create:**
```
POST /v1/teams
Authorization: Bearer <ADMIN_TOKEN>
Content-Type: application/json
```
```json
{
  "name": "Mumbai Indians",
  "shortName": "MI",
  "logoUrl": "https://example.com/mi.png"
}
```
> `name` and `shortName` required. `shortName` max 10 chars.

**Update:**
```
PUT /v1/teams/{id}
Authorization: Bearer <ADMIN_TOKEN>
Content-Type: application/json
```
```json
{ "shortName": "MI", "logoUrl": "https://example.com/new.png" }
```

**Other endpoints:**
```
GET    /v1/teams?page=0&size=10&search=Mumbai   — list (authenticated)
GET    /v1/teams/{id}                            — get one (authenticated)
DELETE /v1/teams/{id}                            — soft delete, returns 204 (ADMIN)
```

---

## STEP 7 — Players (ADMIN)

**Create:**
```
POST /v1/teams/{teamId}/players
Authorization: Bearer <ADMIN_TOKEN>
Content-Type: application/json
```
```json
{
  "name": "Rohit Sharma",
  "jerseyNumber": 45,
  "playerRole": "BATSMAN",
  "avatarUrl": "https://example.com/rohit.png"
}
```
> Field is `playerRole` (NOT `role`). Valid values: `BATSMAN`, `BOWLER`, `ALL_ROUNDER`, `WICKET_KEEPER`.

**Update:**
```
PUT /v1/players/{id}
Authorization: Bearer <ADMIN_TOKEN>
Content-Type: application/json
```
```json
{ "name": "Rohit Sharma", "jerseyNumber": 45, "playerRole": "BATSMAN" }
```

**Other endpoints:**
```
GET    /v1/teams/{id}/players?page=0&size=10    — players in team (authenticated)
GET    /v1/players/{id}                          — get one (authenticated)
GET    /v1/seasons/{id}/players                  — all active players in season (authenticated)
DELETE /v1/players/{id}                          — soft delete, returns 204 (ADMIN)
```

---

## STEP 8 — Assign Teams to Season (ADMIN)

**Assign:**
```
POST /v1/seasons/{seasonId}/teams/{teamId}
Authorization: Bearer <ADMIN_TOKEN>
```
> No request body. Returns 409 if team already assigned.

**Response 201:** `{ "success": true, "message": "Team assigned to season" }`

**Remove:**
```
DELETE /v1/seasons/{seasonId}/teams/{teamId}
Authorization: Bearer <ADMIN_TOKEN>
```
**Response 204** (no body)

**List:**
```
GET /v1/seasons/{seasonId}/teams
Authorization: Bearer <TOKEN>
```

---

## STEP 9 — Matches (ADMIN)

**Create:**
```
POST /v1/seasons/{seasonId}/matches
Authorization: Bearer <ADMIN_TOKEN>
Content-Type: application/json
```
```json
{
  "matchNumber": 1,
  "homeTeamId": "<TEAM_A_ID>",
  "awayTeamId": "<TEAM_B_ID>",
  "venue": "Wankhede Stadium",
  "startTime": "2026-05-24T14:00:00Z"
}
```
> All fields except `venue` are required. `startTime` must be in the future (ISO 8601 UTC).
> First match creation also sets `season.leagueLockTime = startTime - 4 hours`.

**Response 201:**
```json
{
  "success": true,
  "message": "Match created",
  "data": {
    "id": "<MATCH_ID>",
    "matchNumber": 1,
    "homeTeam": { "id": "...", "name": "Mumbai Indians", "shortName": "MI" },
    "awayTeam": { "id": "...", "name": "Chennai Super Kings", "shortName": "CSK" },
    "venue": "Wankhede Stadium",
    "startTime": "2026-05-24T14:00:00Z",
    "lockTime": "2026-05-24T13:00:00Z",
    "status": "SCHEDULED",
    "predictionOpen": true
  }
}
```

**Update:**
```
PUT /v1/matches/{id}
Authorization: Bearer <ADMIN_TOKEN>
Content-Type: application/json
```
```json
{ "venue": "DY Patil Stadium", "startTime": "2026-05-24T15:00:00Z" }
```

**Status update:**
```
PATCH /v1/matches/{id}/status
Authorization: Bearer <ADMIN_TOKEN>
Content-Type: application/json
```
```json
{ "status": "LIVE" }
```
Valid transitions: `SCHEDULED→LIVE`, `SCHEDULED→CANCELLED`, `LIVE→COMPLETED`, `LIVE→CANCELLED`.

**Other endpoints:**
```
GET    /v1/seasons/{id}/matches?page=0&size=10  — list matches (authenticated)
GET    /v1/matches/{id}                          — get one (authenticated)
DELETE /v1/matches/{id}                          — soft delete, returns 204 (ADMIN)
```

---

## STEP 10 — Match Predictions (USER only)

**Submit:**
```
POST /v1/matches/{matchId}/predictions
Authorization: Bearer <USER_TOKEN>
Content-Type: application/json
```
```json
{
  "predictedWinnerTeamId": "<TEAM_A_ID>",
  "predictedTossWinnerId": "<TEAM_B_ID>",
  "predictedPlayerOfMatchId": "<PLAYER_ID>"
}
```
> All three fields are optional — partial prediction is allowed.
> Returns 409 if `match.lockTime` has passed.
> ADMIN role gets 403 — only USER role can predict.

**Response 201:** `{ "success": true, "message": "Prediction submitted", "data": { ... } }`

**Update (before lockTime):**
```
PUT /v1/matches/{matchId}/predictions
Authorization: Bearer <USER_TOKEN>
Content-Type: application/json
(same payload)
```

**Get my prediction:**
```
GET /v1/matches/{matchId}/predictions/me
Authorization: Bearer <USER_TOKEN>
```

**Get all predictions (ONLY after lockTime passes):**
```
GET /v1/matches/{matchId}/predictions
Authorization: Bearer <TOKEN>
```
> Returns 409 if prediction window is still open.

---

## STEP 11 — League Predictions (USER only)

**Submit:**
```
POST /v1/seasons/{seasonId}/league-predictions
Authorization: Bearer <USER_TOKEN>
Content-Type: application/json
```
```json
{
  "predictions": [
    { "teamId": "<TEAM_A_ID>", "predictedPosition": 1 },
    { "teamId": "<TEAM_B_ID>", "predictedPosition": 2 }
  ]
}
```
> Must include ALL teams in the season with contiguous positions from 1.
> Returns 409 if `season.leagueLockTime` has passed.

**Update (replaces all):**
```
PUT /v1/seasons/{seasonId}/league-predictions
Authorization: Bearer <USER_TOKEN>
Content-Type: application/json
(same payload — atomically replaces all predictions)
```

**Get my predictions:**
```
GET /v1/seasons/{seasonId}/league-predictions/me
Authorization: Bearer <USER_TOKEN>
```

**Get all users' predictions (ONLY after leagueLockTime):**
```
GET /v1/seasons/{seasonId}/league-predictions
Authorization: Bearer <TOKEN>
```

---

## STEP 12 — Publish Result (ADMIN)

**Publish:**
```
POST /v1/matches/{matchId}/results
Authorization: Bearer <ADMIN_TOKEN>
Content-Type: application/json
```
```json
{
  "tie": false,
  "winnerTeamId": "<TEAM_A_ID>",
  "tossWinnerTeamId": "<TEAM_B_ID>",
  "playerOfMatchId": "<PLAYER_ID>"
}
```
> For a tie: `"tie": true`, omit `winnerTeamId`. `tossWinnerTeamId` always required.

**Response 201:**
```json
{
  "success": true,
  "message": "Result published",
  "data": {
    "id": "<RESULT_ID>",
    "matchId": "<MATCH_ID>",
    "winnerTeam": { "id": "...", "shortName": "MI" },
    "tossWinnerTeam": { "id": "...", "shortName": "CSK" },
    "tie": false,
    "publishedBy": "testadmin",
    "publishedAt": "2026-05-23T08:49:13Z"
  }
}
```
> Leaderboard updates automatically ~1–2 seconds after publish (async scoring).

**Scoring rules:**

| Prediction | Points |
|-----------|--------|
| Correct match winner | 2 |
| Correct toss winner | 1 |
| Correct player of match | 2 |
| Predicted tie (when match is a tie) | 1 |

**Update result:**
```
PUT /v1/matches/{matchId}/results
Authorization: Bearer <ADMIN_TOKEN>
Content-Type: application/json
(same payload — reverses old scores then recalculates)
```

**Get result:**
```
GET /v1/matches/{matchId}/results
Authorization: Bearer <TOKEN>
```

---

## STEP 13 — Leaderboard

```
GET /v1/seasons/{seasonId}/leaderboard?page=0&size=20
Authorization: Bearer <TOKEN>
```
**Response 200:**
```json
{
  "success": true,
  "data": {
    "content": [
      { "userId": "...", "username": "player1", "rank": 1, "totalPoints": 3 }
    ],
    "page": 0, "size": 20, "totalElements": 1, "totalPages": 1
  }
}
```

---

## STEP 14 — Personal Scores

**My score:**
```
GET /v1/seasons/{seasonId}/scores/me
Authorization: Bearer <USER_TOKEN>
```

**Any user's score (admin view):**
```
GET /v1/seasons/{seasonId}/scores/{userId}
Authorization: Bearer <ADMIN_TOKEN>
```

**Response 200:**
```json
{
  "success": true,
  "data": {
    "userId": "...", "seasonName": "IPL 2026 Season 1",
    "totalPoints": 3, "rank": 1,
    "breakdown": [
      { "matchNumber": 1, "predictionType": "MATCH_WINNER", "pointsAwarded": 2 },
      { "matchNumber": 1, "predictionType": "TOSS_WINNER", "pointsAwarded": 1 }
    ]
  }
}
```

---

## STEP 15 — Close Season with Final Standings (ADMIN)

**1. First transition to COMPLETED:**
```
PATCH /v1/seasons/{seasonId}/status
Authorization: Bearer <ADMIN_TOKEN>
Content-Type: application/json
```
```json
{ "status": "COMPLETED" }
```

**2. Then close with final team standings:**
```
POST /v1/seasons/{seasonId}/close
Authorization: Bearer <ADMIN_TOKEN>
Content-Type: application/json
```
```json
{
  "standings": [
    { "teamId": "<TEAM_A_ID>", "finalPosition": 1 },
    { "teamId": "<TEAM_B_ID>", "finalPosition": 2 }
  ]
}
```
**Response 200:** `{ "success": true, "message": "Season closed and league scoring triggered" }`

---

## STEP 16 — Bulk Email (ADMIN)

**Send to all active users:**
```
POST /v1/admin/emails/bulk
Authorization: Bearer <ADMIN_TOKEN>
Content-Type: application/json
```
```json
{
  "subject": "Season has ended!",
  "body": "Check your final scores on the app.",
  "sendToAll": true
}
```

**Send to specific users:**
```json
{
  "subject": "Personal note",
  "body": "Congratulations!",
  "sendToAll": false,
  "recipientUserIds": ["<USER_ID_1>", "<USER_ID_2>"]
}
```

**Response 200:**
```json
{
  "success": true,
  "message": "Bulk email dispatched",
  "data": { "totalRecipients": 4, "sent": 4, "failed": 0 }
}
```

**View email logs:**
```
GET /v1/admin/emails?page=0&size=20
Authorization: Bearer <ADMIN_TOKEN>
```

---

## STEP 17 — Admin User Management

**List all users:**
```
GET /v1/users?page=0&size=10&search=player
Authorization: Bearer <ADMIN_TOKEN>
```

**Update user:**
```
PUT /v1/users/{userId}
Authorization: Bearer <ADMIN_TOKEN>
Content-Type: application/json
```
```json
{ "firstName": "Player", "lastName": "One", "active": true }
```

**Delete user:**
```
DELETE /v1/users/{userId}
Authorization: Bearer <ADMIN_TOKEN>
```
**Response 200:** `{ "success": true, "message": "User deleted successfully" }`

---

## All Endpoints Test Results

| Endpoint | Method | Role | Result |
|----------|--------|------|--------|
| /v1/auth/register | POST | Public | ✅ 201 |
| /v1/auth/login | POST | Public | ✅ 200 |
| /v1/users/me | GET | Any auth | ✅ 200 |
| /v1/users | GET | ADMIN | ✅ 200 |
| /v1/users/{id} | PUT | ADMIN | ✅ 200 |
| /v1/users/{id} | DELETE | ADMIN | ✅ 200 |
| /v1/leagues | GET | Any auth | ✅ 200 |
| /v1/leagues | POST | ADMIN | ✅ 201 |
| /v1/leagues/{id} | GET | Any auth | ✅ 200 |
| /v1/leagues/{id} | PUT | ADMIN | ✅ 200 |
| /v1/leagues/{id} | DELETE | ADMIN | ✅ 204 |
| /v1/leagues/{id}/seasons | GET | Any auth | ✅ 200 |
| /v1/leagues/{id}/seasons | POST | ADMIN | ✅ 201 |
| /v1/seasons/{id} | GET | Any auth | ✅ 200 |
| /v1/seasons/{id} | PUT | ADMIN | ✅ 200 |
| /v1/seasons/{id} | DELETE | ADMIN | ✅ 204 |
| /v1/seasons/{id}/status | PATCH | ADMIN | ✅ 200 |
| /v1/seasons/{id}/close | POST | ADMIN | ✅ 200 |
| /v1/seasons/{id}/teams | GET | Any auth | ✅ 200 |
| /v1/seasons/{id}/teams/{teamId} | POST | ADMIN | ✅ 201 |
| /v1/seasons/{id}/teams/{teamId} | DELETE | ADMIN | ✅ 204 |
| /v1/seasons/{id}/players | GET | Any auth | ✅ 200 |
| /v1/seasons/{id}/matches | GET | Any auth | ✅ 200 |
| /v1/seasons/{id}/matches | POST | ADMIN | ✅ 201 |
| /v1/seasons/{id}/leaderboard | GET | Any auth | ✅ 200 |
| /v1/seasons/{id}/scores/me | GET | Any auth | ✅ 200 |
| /v1/seasons/{id}/scores/{userId} | GET | Any auth | ✅ 200 |
| /v1/seasons/{id}/league-predictions | POST | USER | ✅ 201 |
| /v1/seasons/{id}/league-predictions | PUT | USER | ✅ 200 |
| /v1/seasons/{id}/league-predictions/me | GET | Any auth | ✅ 200 |
| /v1/seasons/{id}/league-predictions | GET | Any auth (after lock) | ✅ 200 |
| /v1/teams | GET | Any auth | ✅ 200 |
| /v1/teams | POST | ADMIN | ✅ 201 |
| /v1/teams/{id} | GET | Any auth | ✅ 200 |
| /v1/teams/{id} | PUT | ADMIN | ✅ 200 |
| /v1/teams/{id} | DELETE | ADMIN | ✅ 204 |
| /v1/teams/{id}/players | GET | Any auth | ✅ 200 |
| /v1/teams/{id}/players | POST | ADMIN | ✅ 201 |
| /v1/players/{id} | GET | Any auth | ✅ 200 |
| /v1/players/{id} | PUT | ADMIN | ✅ 200 |
| /v1/players/{id} | DELETE | ADMIN | ✅ 204 |
| /v1/matches/{id} | GET | Any auth | ✅ 200 |
| /v1/matches/{id} | PUT | ADMIN | ✅ 200 |
| /v1/matches/{id}/status | PATCH | ADMIN | ✅ 200 |
| /v1/matches/{id}/predictions | POST | USER | ✅ 201 |
| /v1/matches/{id}/predictions | PUT | USER | ✅ 200 |
| /v1/matches/{id}/predictions/me | GET | Any auth | ✅ 200 |
| /v1/matches/{id}/predictions | GET | Any auth (after lock) | ✅ 200 |
| /v1/matches/{id}/results | POST | ADMIN | ✅ 201 |
| /v1/matches/{id}/results | PUT | ADMIN | ✅ 200 |
| /v1/matches/{id}/results | GET | Any auth | ✅ 200 |
| /v1/admin/emails/bulk | POST | ADMIN | ✅ 200 |
| /v1/admin/emails | GET | ADMIN | ✅ 200 |

---

## Error Cases (All Verified)

| Scenario | HTTP | Verified |
|----------|------|---------|
| Login with wrong password | 401 | ✅ |
| USER hits ADMIN endpoint | 403 | ✅ |
| ADMIN tries to submit prediction | 403 | ✅ |
| Duplicate match result | 409 | ✅ |
| Invalid season status transition | 400 | ✅ |
| Predict after match lock time | 409 | ✅ |
| League predict after lock time | 409 | ✅ |
| GET predictions before lock time | 409 | ✅ |
| Missing required field | 422 | ✅ |
| Resource not found | 404 | ✅ |
| Duplicate team assignment in season | 409 | ✅ |
