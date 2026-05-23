# Family League – Data Model

Version 1.0 | Derived from Business Requirements v1.0

---

## 1. Design Principles

| Principle | Applied as |
|-----------|-----------|
| Soft delete everywhere | `is_deleted BOOLEAN DEFAULT FALSE` on every table |
| Full audit trail | `created_at`, `created_by`, `updated_at`, `updated_by` on every table (auto-populated) |
| Optimistic locking | `version BIGINT` on every table (Spring Data JPA `@Version`) |
| No hardcoded points via API | Points calculated server-side only; `prediction_scores` is write-protected from API layer |
| Prediction lock at DB level | `lock_time` stored; a DB trigger blocks INSERT/UPDATE on predictions after lock |
| Normalised to 3NF | No repeating groups, no transitive dependencies |
| UUIDs as primary keys | Avoids enumerable IDs in URLs; safe for distributed inserts |

---

## 2. Entity Overview

| # | Table | Description |
|---|-------|-------------|
| 1 | `users` | Platform users — both ADMINs and USERs |
| 2 | `leagues` | Umbrella concept: "IPL", "World Cup" |
| 3 | `seasons` | A specific instance of a league: "IPL 2024" |
| 4 | `teams` | Master list of teams, independent of any season |
| 5 | `players` | Players belonging to a team |
| 6 | `season_teams` | Which teams participate in which season |
| 7 | `matches` | A single match between two teams in a season |
| 8 | `match_results` | Admin-published outcome of a match |
| 9 | `match_predictions` | A user's prediction for a single match |
| 10 | `league_predictions` | A user's prediction for final team standings in a season |
| 11 | `prediction_scores` | Individual point awards — immutable audit of every earned point |
| 12 | `user_season_scores` | Aggregated leaderboard — recalculated after each result |
| 13 | `email_logs` | Record of every email the system sends or attempts |

---

## 3. ER Diagram

```mermaid
erDiagram

    USERS {
        uuid id PK
        varchar username UK
        varchar email UK
        varchar password_hash
        varchar first_name
        varchar last_name
        varchar avatar_url
        varchar role
        boolean is_active
        boolean is_deleted
        timestamptz created_at
        varchar created_by
        timestamptz updated_at
        varchar updated_by
        bigint version
    }

    LEAGUES {
        uuid id PK
        varchar name UK
        text description
        varchar sport
        varchar status
        boolean is_deleted
        timestamptz created_at
        varchar created_by
        timestamptz updated_at
        varchar updated_by
        bigint version
    }

    SEASONS {
        uuid id PK
        uuid league_id FK
        varchar name
        text description
        varchar status
        date start_date
        date end_date
        timestamptz league_lock_time
        boolean is_deleted
        timestamptz created_at
        varchar created_by
        timestamptz updated_at
        varchar updated_by
        bigint version
    }

    TEAMS {
        uuid id PK
        varchar name UK
        varchar short_name
        varchar logo_url
        boolean is_deleted
        timestamptz created_at
        varchar created_by
        timestamptz updated_at
        varchar updated_by
        bigint version
    }

    PLAYERS {
        uuid id PK
        uuid team_id FK
        varchar name
        int jersey_number
        varchar player_role
        varchar avatar_url
        boolean is_active
        boolean is_deleted
        timestamptz created_at
        varchar created_by
        timestamptz updated_at
        varchar updated_by
        bigint version
    }

    SEASON_TEAMS {
        uuid id PK
        uuid season_id FK
        uuid team_id FK
        boolean is_deleted
        timestamptz created_at
        varchar created_by
        bigint version
    }

    MATCHES {
        uuid id PK
        uuid season_id FK
        uuid home_team_id FK
        uuid away_team_id FK
        int match_number
        varchar venue
        timestamptz start_time
        timestamptz lock_time
        varchar status
        boolean is_deleted
        timestamptz created_at
        varchar created_by
        timestamptz updated_at
        varchar updated_by
        bigint version
    }

    MATCH_RESULTS {
        uuid id PK
        uuid match_id FK
        uuid winner_team_id FK
        uuid toss_winner_team_id FK
        uuid player_of_match_id FK
        boolean is_tie
        uuid published_by FK
        timestamptz published_at
        boolean is_deleted
        timestamptz created_at
        varchar created_by
        timestamptz updated_at
        varchar updated_by
        bigint version
    }

    MATCH_PREDICTIONS {
        uuid id PK
        uuid user_id FK
        uuid match_id FK
        uuid predicted_winner_team_id FK
        uuid predicted_toss_winner_id FK
        uuid predicted_player_of_match_id FK
        boolean is_locked
        boolean is_deleted
        timestamptz created_at
        varchar created_by
        timestamptz updated_at
        varchar updated_by
        bigint version
    }

    LEAGUE_PREDICTIONS {
        uuid id PK
        uuid user_id FK
        uuid season_id FK
        uuid team_id FK
        int predicted_position
        boolean is_locked
        boolean is_deleted
        timestamptz created_at
        varchar created_by
        timestamptz updated_at
        varchar updated_by
        bigint version
    }

    PREDICTION_SCORES {
        uuid id PK
        uuid user_id FK
        uuid season_id FK
        uuid match_result_id FK
        varchar prediction_type
        uuid prediction_ref_id
        int points_awarded
        timestamptz calculated_at
        bigint version
    }

    USER_SEASON_SCORES {
        uuid id PK
        uuid user_id FK
        uuid season_id FK
        int total_points
        int rank
        timestamptz last_calculated_at
        boolean is_deleted
        timestamptz created_at
        varchar created_by
        timestamptz updated_at
        varchar updated_by
        bigint version
    }

    EMAIL_LOGS {
        uuid id PK
        uuid recipient_user_id FK
        varchar recipient_email
        varchar subject
        text body
        varchar email_type
        varchar status
        timestamptz scheduled_at
        timestamptz sent_at
        text error_message
        uuid triggered_by FK
        boolean is_deleted
        timestamptz created_at
        varchar created_by
        timestamptz updated_at
        varchar updated_by
        bigint version
    }

    LEAGUES ||--o{ SEASONS : "has"
    SEASONS ||--o{ SEASON_TEAMS : "includes"
    TEAMS ||--o{ SEASON_TEAMS : "participates in"
    TEAMS ||--o{ PLAYERS : "has"
    SEASONS ||--o{ MATCHES : "schedules"
    TEAMS ||--o{ MATCHES : "plays as home"
    TEAMS ||--o{ MATCHES : "plays as away"
    MATCHES ||--o| MATCH_RESULTS : "produces"
    USERS ||--o{ MATCH_PREDICTIONS : "submits"
    MATCHES ||--o{ MATCH_PREDICTIONS : "receives"
    USERS ||--o{ LEAGUE_PREDICTIONS : "submits"
    SEASONS ||--o{ LEAGUE_PREDICTIONS : "receives"
    TEAMS ||--o{ LEAGUE_PREDICTIONS : "predicted for"
    MATCH_RESULTS ||--o{ PREDICTION_SCORES : "triggers"
    USERS ||--o{ PREDICTION_SCORES : "earns"
    SEASONS ||--o{ PREDICTION_SCORES : "scoped to"
    USERS ||--o{ USER_SEASON_SCORES : "ranked in"
    SEASONS ||--o{ USER_SEASON_SCORES : "ranks"
    USERS ||--o{ EMAIL_LOGS : "receives"
    TEAMS ||--o| MATCH_RESULTS : "wins"
    PLAYERS ||--o{ MATCH_RESULTS : "player of match"
```

---

## 4. Detailed Table Definitions

All tables inherit these audit columns (not repeated in each section below):

| Column | Type | Notes |
|--------|------|-------|
| `created_at` | `TIMESTAMPTZ NOT NULL DEFAULT NOW()` | Auto-set on insert |
| `created_by` | `VARCHAR(255)` | Auto-set from security context |
| `updated_at` | `TIMESTAMPTZ` | Auto-set on update |
| `updated_by` | `VARCHAR(255)` | Auto-set from security context |
| `is_deleted` | `BOOLEAN NOT NULL DEFAULT FALSE` | Soft-delete flag |
| `version` | `BIGINT NOT NULL DEFAULT 0` | Optimistic lock counter |

---

### 4.1 users

The platform's identity store. Admins and regular users share one table, separated by the `role` column.

| Column | Type | Constraints | Notes |
|--------|------|-------------|-------|
| `id` | `UUID` | PK | Auto-generated |
| `username` | `VARCHAR(50)` | NOT NULL, UNIQUE | Letters, digits, underscores only |
| `email` | `VARCHAR(255)` | NOT NULL, UNIQUE | Lowercased on insert |
| `password_hash` | `VARCHAR(255)` | NOT NULL | BCrypt hash; plain text never stored |
| `first_name` | `VARCHAR(100)` | | |
| `last_name` | `VARCHAR(100)` | | |
| `avatar_url` | `TEXT` | | Profile picture URL |
| `role` | `VARCHAR(20)` | NOT NULL DEFAULT 'USER' | `ADMIN` or `USER` |
| `is_active` | `BOOLEAN` | NOT NULL DEFAULT TRUE | Deactivated users cannot login |
| + audit columns | | | |

**Indexes:**
- `idx_users_email` on `(email)` WHERE `is_deleted = FALSE`
- `idx_users_username` on `(username)` WHERE `is_deleted = FALSE`

---

### 4.2 leagues

An umbrella definition — the named competition that runs across multiple seasons.

| Column | Type | Constraints | Notes |
|--------|------|-------------|-------|
| `id` | `UUID` | PK | |
| `name` | `VARCHAR(100)` | NOT NULL, UNIQUE | e.g. "IPL", "FIFA World Cup" |
| `description` | `TEXT` | | |
| `sport` | `VARCHAR(50)` | NOT NULL | e.g. "CRICKET", "FOOTBALL" |
| `status` | `VARCHAR(20)` | NOT NULL DEFAULT 'ACTIVE' | `ACTIVE`, `INACTIVE` |
| + audit columns | | | |

**Indexes:**
- `idx_leagues_name` on `(name)` WHERE `is_deleted = FALSE`

---

### 4.3 seasons

A specific running instance of a league. A league can have many seasons across years.

> **Decision:** League is the umbrella; Season is the instance. This allows the same team to play "IPL" in 2023 and 2024 without data duplication.

| Column | Type | Constraints | Notes |
|--------|------|-------------|-------|
| `id` | `UUID` | PK | |
| `league_id` | `UUID` | NOT NULL, FK → leagues | |
| `name` | `VARCHAR(150)` | NOT NULL | e.g. "IPL 2024" |
| `description` | `TEXT` | | |
| `status` | `VARCHAR(20)` | NOT NULL DEFAULT 'UPCOMING' | `UPCOMING`, `IN_PROGRESS`, `COMPLETED`, `CLOSED` |
| `start_date` | `DATE` | NOT NULL | |
| `end_date` | `DATE` | | Nullable until known |
| `league_lock_time` | `TIMESTAMPTZ` | | Computed and stored: first match `start_time − 4 hours`. System sets this when the first match is created. |
| + audit columns | | | |

**Business Rules:**
- `CLOSED` seasons are fully immutable — no changes allowed, even by ADMIN.
- `league_lock_time` is calculated and persisted when the first match of the season is saved.

**Indexes:**
- `idx_seasons_league_id` on `(league_id)` WHERE `is_deleted = FALSE`
- `idx_seasons_status` on `(status)` WHERE `is_deleted = FALSE`

---

### 4.4 teams

Master registry of teams. Teams exist independently of any season.

> **Decision:** Teams are not owned by a season. The same "Mumbai Indians" entity can participate in 2023 and 2024 seasons without duplication. The `season_teams` junction table handles participation.

| Column | Type | Constraints | Notes |
|--------|------|-------------|-------|
| `id` | `UUID` | PK | |
| `name` | `VARCHAR(100)` | NOT NULL, UNIQUE | Full official name |
| `short_name` | `VARCHAR(10)` | NOT NULL | e.g. "MI", "CSK" |
| `logo_url` | `TEXT` | | |
| + audit columns | | | |

**Indexes:**
- `idx_teams_name` on `(name)` WHERE `is_deleted = FALSE`

---

### 4.5 players

Players belong to a team. Player records survive across seasons since teams are season-independent.

| Column | Type | Constraints | Notes |
|--------|------|-------------|-------|
| `id` | `UUID` | PK | |
| `team_id` | `UUID` | NOT NULL, FK → teams | |
| `name` | `VARCHAR(150)` | NOT NULL | |
| `jersey_number` | `INT` | | |
| `player_role` | `VARCHAR(30)` | | `BATSMAN`, `BOWLER`, `ALL_ROUNDER`, `WICKET_KEEPER` |
| `avatar_url` | `TEXT` | | |
| `is_active` | `BOOLEAN` | NOT NULL DEFAULT TRUE | Inactive = not available for selection |
| + audit columns | | | |

**Indexes:**
- `idx_players_team_id` on `(team_id)` WHERE `is_deleted = FALSE`

---

### 4.6 season_teams

Resolves the many-to-many relationship between seasons and teams.

| Column | Type | Constraints | Notes |
|--------|------|-------------|-------|
| `id` | `UUID` | PK | |
| `season_id` | `UUID` | NOT NULL, FK → seasons | |
| `team_id` | `UUID` | NOT NULL, FK → teams | |
| + audit columns | | | |

**Constraints:**
- `UNIQUE (season_id, team_id)` — a team can only join a season once.

**Indexes:**
- `idx_season_teams_season_id` on `(season_id)` WHERE `is_deleted = FALSE`
- `idx_season_teams_team_id` on `(team_id)` WHERE `is_deleted = FALSE`

---

### 4.7 matches

A single match scheduled within a season. The `lock_time` enforces prediction closure.

| Column | Type | Constraints | Notes |
|--------|------|-------------|-------|
| `id` | `UUID` | PK | |
| `season_id` | `UUID` | NOT NULL, FK → seasons | |
| `home_team_id` | `UUID` | NOT NULL, FK → teams | |
| `away_team_id` | `UUID` | NOT NULL, FK → teams | |
| `match_number` | `INT` | NOT NULL | Sequential number within the season |
| `venue` | `VARCHAR(200)` | | |
| `start_time` | `TIMESTAMPTZ` | NOT NULL | Actual scheduled start |
| `lock_time` | `TIMESTAMPTZ` | NOT NULL | `start_time − 1 hour`. Stored and enforced. |
| `status` | `VARCHAR(20)` | NOT NULL DEFAULT 'SCHEDULED' | `SCHEDULED`, `LIVE`, `COMPLETED`, `CANCELLED` |
| + audit columns | | | |

**Constraints:**
- `CHECK (home_team_id <> away_team_id)` — a team cannot play itself.
- `CHECK (lock_time = start_time - INTERVAL '1 hour')` — DB-level enforcement of the lock window.
- `UNIQUE (season_id, match_number)` — unique match numbers within a season.

**Indexes:**
- `idx_matches_season_id` on `(season_id)` WHERE `is_deleted = FALSE`
- `idx_matches_start_time` on `(start_time)` WHERE `status = 'SCHEDULED'`
- `idx_matches_lock_time` on `(lock_time)` — used by the scheduler to find matches about to lock

---

### 4.8 match_results

Admin-published result for a completed match. One result per match.

| Column | Type | Constraints | Notes |
|--------|------|-------------|-------|
| `id` | `UUID` | PK | |
| `match_id` | `UUID` | NOT NULL, UNIQUE, FK → matches | One result per match only |
| `winner_team_id` | `UUID` | FK → teams | NULL when `is_tie = TRUE` |
| `toss_winner_team_id` | `UUID` | NOT NULL, FK → teams | |
| `player_of_match_id` | `UUID` | FK → players | |
| `is_tie` | `BOOLEAN` | NOT NULL DEFAULT FALSE | Tie = both teams get 1 point |
| `published_by` | `UUID` | NOT NULL, FK → users | Must be an ADMIN user |
| `published_at` | `TIMESTAMPTZ` | NOT NULL DEFAULT NOW() | |
| + audit columns | | | |

**Constraints:**
- `CHECK (is_tie = TRUE OR winner_team_id IS NOT NULL)` — winner required unless it's a tie.

**Business Rules:**
- Only an ADMIN can insert/update a match result.
- Inserting a result triggers async leaderboard recalculation.
- Points calculation runs server-side; no points can be submitted via API.

---

### 4.9 match_predictions

A user's prediction for all three outcomes of a single match.

> **Decision:** All three sub-predictions (winner, toss, player of match) are stored in one row per user per match rather than a polymorphic design. This avoids unnecessary joins and matches the fixed structure of the domain.

| Column | Type | Constraints | Notes |
|--------|------|-------------|-------|
| `id` | `UUID` | PK | |
| `user_id` | `UUID` | NOT NULL, FK → users | |
| `match_id` | `UUID` | NOT NULL, FK → matches | |
| `predicted_winner_team_id` | `UUID` | FK → teams | Can be NULL (user only predicted some fields) |
| `predicted_toss_winner_id` | `UUID` | FK → teams | |
| `predicted_player_of_match_id` | `UUID` | FK → players | |
| `is_locked` | `BOOLEAN` | NOT NULL DEFAULT FALSE | Set TRUE when `lock_time` passes |
| + audit columns | | | |

**Constraints:**
- `UNIQUE (user_id, match_id)` — one prediction row per user per match.

**DB-Level Lock Enforcement (Trigger):**
```sql
-- Prevents inserts or updates when lock_time has passed
CREATE OR REPLACE FUNCTION prevent_locked_match_prediction()
RETURNS TRIGGER AS $$
BEGIN
  IF (SELECT lock_time FROM matches WHERE id = NEW.match_id) <= NOW() THEN
    RAISE EXCEPTION 'Prediction window is closed for this match';
  END IF;
  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_match_prediction_lock
BEFORE INSERT OR UPDATE ON match_predictions
FOR EACH ROW EXECUTE FUNCTION prevent_locked_match_prediction();
```

**Indexes:**
- `idx_match_predictions_user_match` on `(user_id, match_id)` WHERE `is_deleted = FALSE`
- `idx_match_predictions_match_id` on `(match_id)` WHERE `is_deleted = FALSE`

---

### 4.10 league_predictions

A user's prediction for final team standings across the whole season. Each row represents one position prediction (team X finishes at position Y).

> **Decision:** Stored as one row per user-season-team rather than a JSON array. This enables normalised queries, e.g. "who predicted CSK to finish 1st?" without JSON parsing.

| Column | Type | Constraints | Notes |
|--------|------|-------------|-------|
| `id` | `UUID` | PK | |
| `user_id` | `UUID` | NOT NULL, FK → users | |
| `season_id` | `UUID` | NOT NULL, FK → seasons | |
| `team_id` | `UUID` | NOT NULL, FK → teams | |
| `predicted_position` | `INT` | NOT NULL | 1 = predicted to win, n = predicted last |
| `is_locked` | `BOOLEAN` | NOT NULL DEFAULT FALSE | Set TRUE when `league_lock_time` passes |
| + audit columns | | | |

**Constraints:**
- `UNIQUE (user_id, season_id, team_id)` — one position per team per user per season.
- `UNIQUE (user_id, season_id, predicted_position)` — no two teams at the same predicted position.
- `CHECK (predicted_position >= 1)` — positions start at 1.

**DB-Level Lock Enforcement (Trigger):**
```sql
CREATE OR REPLACE FUNCTION prevent_locked_league_prediction()
RETURNS TRIGGER AS $$
BEGIN
  IF (SELECT league_lock_time FROM seasons WHERE id = NEW.season_id) <= NOW() THEN
    RAISE EXCEPTION 'League prediction window is closed for this season';
  END IF;
  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_league_prediction_lock
BEFORE INSERT OR UPDATE ON league_predictions
FOR EACH ROW EXECUTE FUNCTION prevent_locked_league_prediction();
```

**Indexes:**
- `idx_league_predictions_user_season` on `(user_id, season_id)` WHERE `is_deleted = FALSE`
- `idx_league_predictions_season_id` on `(season_id)` WHERE `is_deleted = FALSE`

---

### 4.11 prediction_scores

Immutable audit log of every point awarded. Written only by the server after a result is published. The API layer has no write access to this table.

> **Decision:** Separate from `user_season_scores` so that individual point awards are fully traceable and re-runnable if a result is corrected. `user_season_scores` is the aggregated view.

| Column | Type | Constraints | Notes |
|--------|------|-------------|-------|
| `id` | `UUID` | PK | |
| `user_id` | `UUID` | NOT NULL, FK → users | |
| `season_id` | `UUID` | NOT NULL, FK → seasons | |
| `match_result_id` | `UUID` | NOT NULL, FK → match_results | Which result triggered this award |
| `prediction_type` | `VARCHAR(30)` | NOT NULL | `MATCH_WINNER`, `TOSS_WINNER`, `PLAYER_OF_MATCH`, `LEAGUE_POSITION` |
| `prediction_ref_id` | `UUID` | NOT NULL | FK to `match_predictions.id` or `league_predictions.id` |
| `points_awarded` | `INT` | NOT NULL DEFAULT 1 | Always 1 per correct prediction |
| `calculated_at` | `TIMESTAMPTZ` | NOT NULL DEFAULT NOW() | |
| `version` | `BIGINT` | NOT NULL DEFAULT 0 | |

> **No soft delete** on this table — point records are immutable financial-like records. If a result is corrected, points are reversed by inserting negative-point rows, not by deleting.

**Indexes:**
- `idx_prediction_scores_user_season` on `(user_id, season_id)`
- `idx_prediction_scores_match_result_id` on `(match_result_id)`

---

### 4.12 user_season_scores

Aggregated leaderboard per season. Recalculated asynchronously after every result is published.

| Column | Type | Constraints | Notes |
|--------|------|-------------|-------|
| `id` | `UUID` | PK | |
| `user_id` | `UUID` | NOT NULL, FK → users | |
| `season_id` | `UUID` | NOT NULL, FK → seasons | |
| `total_points` | `INT` | NOT NULL DEFAULT 0 | Sum of all `prediction_scores.points_awarded` for this user/season |
| `rank` | `INT` | | RANK() OVER (PARTITION BY season_id ORDER BY total_points DESC) |
| `last_calculated_at` | `TIMESTAMPTZ` | NOT NULL | Timestamp of last recalculation |
| + audit columns | | | |

**Constraints:**
- `UNIQUE (user_id, season_id)` — one leaderboard entry per user per season.

**Indexes:**
- `idx_user_season_scores_season_rank` on `(season_id, rank)` WHERE `is_deleted = FALSE`
- `idx_user_season_scores_user_id` on `(user_id)` WHERE `is_deleted = FALSE`

---

### 4.13 email_logs

Full record of every email the system sends or attempts. Satisfies the requirement: "All the emails must be available in data store (When, to whom, for what, timestamp, status)".

| Column | Type | Constraints | Notes |
|--------|------|-------------|-------|
| `id` | `UUID` | PK | |
| `recipient_user_id` | `UUID` | FK → users | NULL for external/admin-overridden recipients |
| `recipient_email` | `VARCHAR(255)` | NOT NULL | Denormalised for delivery even if user is deleted |
| `subject` | `VARCHAR(500)` | NOT NULL | |
| `body` | `TEXT` | NOT NULL | Full rendered HTML/text body |
| `email_type` | `VARCHAR(50)` | NOT NULL | See enum below |
| `status` | `VARCHAR(20)` | NOT NULL DEFAULT 'PENDING' | `PENDING`, `SENT`, `FAILED` |
| `scheduled_at` | `TIMESTAMPTZ` | | When the email was queued |
| `sent_at` | `TIMESTAMPTZ` | | Actual send timestamp |
| `error_message` | `TEXT` | | Populated if status = FAILED |
| `triggered_by` | `UUID` | FK → users | NULL = system-triggered, user ID = admin bulk send |
| + audit columns | | | |

**Email type values:**

| Type | Trigger |
|------|---------|
| `MATCH_REMINDER` | Scheduled: sent before prediction lock if user has not predicted |
| `RESULT_UPDATE` | Admin published a match result |
| `LEAGUE_LOCKED` | League prediction window has closed |
| `LEADERBOARD_UPDATED` | Async notification to admin after recalculation |
| `BULK_COMMUNICATION` | Admin-initiated broadcast to selected users |
| `WELCOME` | New user registration |

**Indexes:**
- `idx_email_logs_recipient_user_id` on `(recipient_user_id)` WHERE `is_deleted = FALSE`
- `idx_email_logs_status_scheduled` on `(status, scheduled_at)` WHERE `status = 'PENDING'`
- `idx_email_logs_email_type` on `(email_type)`

---

## 5. Relationships Summary

| Relationship | Cardinality | Notes |
|---|---|---|
| League → Seasons | 1 : many | One league has many season instances |
| Season → Season_Teams | 1 : many | One season includes many team participations |
| Team → Season_Teams | 1 : many | One team can participate in many seasons |
| Team → Players | 1 : many | One team has many players |
| Season → Matches | 1 : many | One season has many scheduled matches |
| Match → Match_Results | 1 : 0..1 | A result exists only after admin publishes it |
| Match → Match_Predictions | 1 : many | Many users can predict one match |
| User → Match_Predictions | 1 : many | One user predicts many matches |
| Season → League_Predictions | 1 : many | Many league position predictions per season |
| User → League_Predictions | 1 : many | One user predicts positions for many teams |
| Match_Results → Prediction_Scores | 1 : many | One result generates multiple score records |
| User → User_Season_Scores | 1 : many | One user has one score entry per season |
| User → Email_Logs | 1 : many | All emails to a user are recorded |

---

## 6. Status Enumerations

### Season Status

```
UPCOMING     → league has not started yet; predictions open for league-level
IN_PROGRESS  → matches are being played; match predictions open per match
COMPLETED    → all matches done; awaiting admin to verify and close
CLOSED       → admin has closed the season; fully immutable
```

### Match Status

```
SCHEDULED    → match is upcoming; predictions open until lock_time
LIVE         → match is in progress; predictions locked
COMPLETED    → result published; points calculated
CANCELLED    → match cancelled; no points awarded
```

### Prediction Lock States

| Entity | Lock trigger | When it happens |
|--------|-------------|-----------------|
| `match_predictions` | `matches.lock_time` | `match.start_time − 1 hour` |
| `league_predictions` | `seasons.league_lock_time` | First match `start_time − 4 hours` |

---

## 7. Scoring Logic

Scoring is computed server-side only. The API never accepts points as input.

### Match Scoring (per published result)

| Prediction field | Correct? | Points |
|---|---|---|
| `predicted_winner_team_id` | Matches `winner_team_id` OR `is_tie = TRUE` | +1 |
| `predicted_toss_winner_id` | Matches `toss_winner_team_id` | +1 |
| `predicted_player_of_match_id` | Matches `player_of_match_id` | +1 |

**Tie rule:** If the match result is a tie and the user predicted either team as winner, they receive the +1 point.

### League Scoring (on season close)

| Condition | Points |
|---|---|
| `predicted_position` matches the actual final position for that team | +1 per correct position |

### Leaderboard Ranking

- `rank` is derived as `RANK() OVER (PARTITION BY season_id ORDER BY total_points DESC)`.
- Equal points → same rank (standard competition ranking).
- Ranking is recalculated asynchronously after each result and stored in `user_season_scores`.

---

## 8. Indexing Strategy

| Index | Table | Columns | Purpose |
|---|---|---|---|
| Partial unique on active records | All tables | `(email)` WHERE `is_deleted = FALSE` | Soft-delete-aware uniqueness |
| Lock time lookup | `matches` | `(lock_time)` | Scheduler finds matches about to lock |
| Leaderboard retrieval | `user_season_scores` | `(season_id, rank)` | Fast sorted leaderboard queries |
| Pending emails | `email_logs` | `(status, scheduled_at)` WHERE `status = 'PENDING'` | Scheduler polls this efficiently |
| Prediction lookup | `match_predictions` | `(match_id)` WHERE `is_deleted = FALSE` | Head-to-head view after lock |
| Score aggregation | `prediction_scores` | `(user_id, season_id)` | Points summation per user per season |

---

## 9. Decisions Log

| # | Decision | Justification |
|---|---|---|
| 1 | League / Season separation | Requirements explicitly state: "a definition of League as an umbrella and season as an instance of league." One entity would force denormalisation and prevent multi-year tracking. |
| 2 | Teams independent of seasons | The same team entity (with history, players, logos) participates in multiple seasons without duplication. `season_teams` is the participation fact table. |
| 3 | One prediction row per user per match | Fixed three sub-predictions (winner, toss, player) don't warrant polymorphism. Three nullable FKs in one row is simpler, faster, and easier to validate. |
| 4 | League predictions normalised (one row per team) | Enables SQL queries like "who predicted team X at position 1?" without JSON extraction. Supports index-backed uniqueness per position. |
| 5 | Prediction lock enforced via DB trigger | The requirement explicitly states "prediction lock must be enforced at the database level." Application-layer checks can be bypassed; triggers cannot. |
| 6 | `prediction_scores` is immutable | Points are financial-like records. Corrections are handled by inserting negative rows, not by updating or deleting. This creates a full audit trail. |
| 7 | `user_season_scores` is a materialized summary | Recalculating total points and rank on every leaderboard API call is expensive. A cached table updated asynchronously after each result balances performance and consistency. |
| 8 | Soft delete on all tables except `prediction_scores` | Business requirement. `prediction_scores` uses reversal rows instead because deletion would break the audit chain. |
| 9 | `recipient_email` denormalised in `email_logs` | If a user is soft-deleted, their email record must still reflect the actual address used. A FK alone would lose this information after deletion. |
| 10 | `lock_time` stored in `matches` (not computed) | Pre-computing and storing `lock_time` allows DB-level CHECK constraints, trigger comparisons, and scheduler index scans without function calls at query time. |
