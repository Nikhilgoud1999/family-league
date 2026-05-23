# TASK-07 — League Predictions
**Status:** ⬜ Not Started  
**Sprint:** 4  
**Depends On:** TASK-05 (Match Management — sets league_lock_time)  
**Blocks:** TASK-08 (League scoring on season close), TASK-09 (Notifications)

---

## Overview

Allow users to predict the full final standings of all teams in a season (1st place to nth place, n being the total number of teams). Each user submits one position per team; no two teams can occupy the same predicted position. The prediction window is locked 4 hours before the first match starts (`season.league_lock_time`), enforced at the **database level via a trigger**.

---

## User Stories Covered

| Story | Description |
|-------|-------------|
| US-6.1 | User submits league standings predictions |
| US-6.2 | User edits league predictions before lock |
| US-6.3 | User views all league predictions only after lock |

---

## Business Rules Applied

- **BR-01** — "League predictions must close 4 hrs prior to the first match start time"
- **BR-02** — Users cannot see each other's league predictions until the window closes
- **NFR-04** — "Prediction lock must be enforced at the database level"
- **BR-05** — Prediction window opens when season is created; closes at `league_lock_time`
- Requirement: "Predictions are to be allowed to the full leaderboard (1 to n, n being the number of teams playing)"
- Data Model Decision D-04: "Stored as one row per user-season-team rather than JSON array — enables normalised SQL queries"
- Requirement: "Prediction window is open from the moment League is started until closed by the system"

---

## Database Changes

### Append to Migration: `V5__predictions.sql`

```sql
-- ─── League Predictions ──────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS league_predictions (
    id                  UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id             UUID        NOT NULL REFERENCES users(id),
    season_id           UUID        NOT NULL REFERENCES seasons(id),
    team_id             UUID        NOT NULL REFERENCES teams(id),
    predicted_position  INT         NOT NULL,
    is_locked           BOOLEAN     NOT NULL DEFAULT FALSE,
    is_deleted          BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          VARCHAR(255),
    updated_at          TIMESTAMPTZ,
    updated_by          VARCHAR(255),
    version             BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT uq_user_season_team_prediction  UNIQUE (user_id, season_id, team_id),
    CONSTRAINT uq_user_season_position         UNIQUE (user_id, season_id, predicted_position),
    CONSTRAINT chk_position_positive           CHECK  (predicted_position >= 1)
);

CREATE INDEX IF NOT EXISTS idx_league_predictions_user_season
    ON league_predictions (user_id, season_id) WHERE is_deleted = FALSE;
CREATE INDEX IF NOT EXISTS idx_league_predictions_season_id
    ON league_predictions (season_id) WHERE is_deleted = FALSE;

-- ─── DB-Level Lock Trigger ────────────────────────────────────────────────────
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

---

## Entity

### `LeaguePrediction.java`
```java
@Entity
@Table(name = "league_predictions")
public class LeaguePrediction extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "season_id", nullable = false)
    private Season season;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;

    @Column(name = "predicted_position", nullable = false)
    private Integer predictedPosition;

    @Column(name = "is_locked", nullable = false)
    private boolean isLocked = false;
}
```

---

## Repository

### `LeaguePredictionRepository.java`
```java
public interface LeaguePredictionRepository extends JpaRepository<LeaguePrediction, UUID> {
    List<LeaguePrediction> findAllByUserIdAndSeasonIdAndIsDeletedFalse(UUID userId, UUID seasonId);
    List<LeaguePrediction> findAllBySeasonIdAndIsDeletedFalse(UUID seasonId);
    Optional<LeaguePrediction> findByUserIdAndSeasonIdAndTeamIdAndIsDeletedFalse(
        UUID userId, UUID seasonId, UUID teamId);
    boolean existsByUserIdAndSeasonIdAndIsDeletedFalse(UUID userId, UUID seasonId);
    // users who have not submitted any league prediction for a season (for notifications)
    @Query("SELECT u FROM User u WHERE u.isDeleted = false AND u.isActive = true " +
           "AND u.role = 'USER' " +
           "AND NOT EXISTS (SELECT 1 FROM LeaguePrediction lp " +
           "               WHERE lp.user = u AND lp.season.id = :seasonId " +
           "               AND lp.isDeleted = false)")
    List<User> findUsersWithNoLeaguePrediction(@Param("seasonId") UUID seasonId);
}
```

---

## Services

### `LeaguePredictionService.java` (Interface)
```java
public interface LeaguePredictionService {
    List<LeaguePredictionResponse> submitPredictions(UUID seasonId,
                                                     List<LeaguePredictionItemRequest> predictions);
    List<LeaguePredictionResponse> updatePredictions(UUID seasonId,
                                                     List<LeaguePredictionItemRequest> predictions);
    List<LeaguePredictionResponse> getMyPredictions(UUID seasonId);
    List<UserLeaguePredictionResponse> getAllPredictions(UUID seasonId);  // post-lock only
    List<User> getUsersWithNoLeaguePrediction(UUID seasonId);            // for notifications
}
```

### `LeaguePredictionServiceImpl.java` — Key Logic

```
submitPredictions():
  1. Load season; assert exists and not deleted
  2. APPLICATION-LAYER check: if season.leagueLockTime <= now() → 409
  3. Assert user has no existing predictions for this season → 409 if already submitted
  4. Validate the prediction set:
       - Positions must cover 1 to N (where N = count of teams in season)
       - No duplicate positions → 400
       - No duplicate teams → 400
       - All teamIds must be assigned to the season → 400
  5. Save all LeaguePrediction rows in a single transaction
  6. Return list of saved predictions

updatePredictions():
  1. APPLICATION-LAYER check: if season.leagueLockTime <= now() → 409
  2. Delete existing rows (soft delete) for user+season
  3. Re-validate and re-insert the new set
  (atomic replace of the full prediction set)

getMyPredictions():
  Returns own predictions sorted by predicted_position ascending
  Available at any time (pre and post lock)

getAllPredictions():
  1. Assert season.leagueLockTime <= now() → 403 if still open
  2. Return grouped by user, sorted by position
```

### Validation Helper
```
validatePredictionSet(List<LeaguePredictionItemRequest> items, UUID seasonId):
  1. Get teams assigned to season
  2. Verify all submitted teamIds are in assigned teams
  3. Verify no duplicate positions in submitted list
  4. Verify no duplicate teamIds in submitted list
  5. Verify positions form a contiguous set starting from 1 up to n
     (users must predict ALL teams in the season, not just some)
```

---

## Controllers

### `LeaguePredictionController.java`
```
POST   /api/v1/seasons/{seasonId}/league-predictions        → submitPredictions [USER]
PUT    /api/v1/seasons/{seasonId}/league-predictions        → updatePredictions [USER]
GET    /api/v1/seasons/{seasonId}/league-predictions/me     → getMyPredictions [Authenticated]
GET    /api/v1/seasons/{seasonId}/league-predictions        → getAllPredictions [Authenticated, post-lock]
```

---

## DTOs

### Request DTOs

**`LeaguePredictionRequest`** (top-level)
```json
{
  "predictions": [
    { "teamId": "uuid-mi",  "predictedPosition": 1 },
    { "teamId": "uuid-csk", "predictedPosition": 2 },
    { "teamId": "uuid-rcb", "predictedPosition": 3 },
    { "teamId": "uuid-kkr", "predictedPosition": 4 }
  ]
}
```
Validation:
- `predictions` @NotEmpty
- Each `teamId` @NotNull
- Each `predictedPosition` @NotNull @Min(1)
- All positions contiguous and unique (service-layer validation)
- All teams must be in the season

**`LeaguePredictionItemRequest`**
```json
{
  "teamId": "uuid",
  "predictedPosition": 1
}
```

### Response DTOs

**`LeaguePredictionResponse`** (per-item, for own predictions)
```json
{
  "id": "uuid",
  "seasonId": "uuid",
  "team": {
    "id": "uuid",
    "name": "Mumbai Indians",
    "shortName": "MI"
  },
  "predictedPosition": 1,
  "isLocked": false,
  "submittedAt": "2026-05-23T10:00:00Z"
}
```

**`UserLeaguePredictionResponse`** (grouped by user, for getAllPredictions)
```json
{
  "userId": "uuid",
  "username": "john_doe",
  "predictions": [
    { "team": { "id": "uuid", "name": "Mumbai Indians", "shortName": "MI" }, "predictedPosition": 1 },
    { "team": { "id": "uuid", "name": "Chennai Super Kings", "shortName": "CSK" }, "predictedPosition": 2 }
  ]
}
```

---

## Tests

### Unit Tests: `LeaguePredictionServiceTest.java`
- [ ] Submit predictions — success with full set
- [ ] Submit predictions — window closed → BusinessException 409
- [ ] Submit predictions — duplicate positions → BusinessException 400
- [ ] Submit predictions — team not in season → BusinessException 400
- [ ] Submit predictions — incomplete set (missing teams) → BusinessException 400
- [ ] Submit predictions — duplicate for same user+season → BusinessException 409
- [ ] Update predictions — success (replaces existing set)
- [ ] Update predictions — window closed → BusinessException 409
- [ ] Get own predictions — pre and post lock → success
- [ ] Get all predictions — pre-lock → BusinessException 403
- [ ] Get all predictions — post-lock → returns grouped by user

### Controller Tests: `LeaguePredictionControllerTest.java`
- [ ] `POST` unauthenticated → 401
- [ ] `POST` valid submission → 201
- [ ] `POST` after lock → 409
- [ ] `GET` (all) before lock → 403
- [ ] `GET` (all) after lock → 200

### Integration Test
- [ ] DB trigger blocks insert after `league_lock_time` at database level

---

## Acceptance Criteria

- [ ] User must predict ALL teams (complete standings, 1 to n), not a subset
- [ ] No duplicate positions for the same user/season
- [ ] `POST` returns 409 if window is closed; DB trigger also blocks it independently
- [ ] `PUT` atomically replaces the entire prediction set
- [ ] `GET /league-predictions/me` available at any time
- [ ] `GET /league-predictions` returns 403 before `league_lock_time`; 200 after
- [ ] All predicted teams must belong to the season
- [ ] No score fields in any request or response
