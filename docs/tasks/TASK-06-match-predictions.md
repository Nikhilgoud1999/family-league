# TASK-06 — Match Predictions
**Status:** ⬜ Not Started  
**Sprint:** 4  
**Depends On:** TASK-05 (Match Management)  
**Blocks:** TASK-08 (Results & Scoring)

---

## Overview

Allow users to predict three outcomes per match: match winner, toss winner, and player of the match. Predictions are accepted only until `lock_time` — enforced at the **database level via a trigger** (application-layer checks are secondary). After the prediction window closes, all participants can see each other's predictions for head-to-head comparison. All three prediction fields are optional (partial prediction is allowed).

---

## User Stories Covered

| Story | Description |
|-------|-------------|
| US-5.1 | User submits match prediction (winner, toss, player) |
| US-5.2 | User edits prediction before lock time |
| US-5.3 | User views own prediction at any time |
| US-5.4 | User views all predictions (head-to-head) only after lock |

---

## Business Rules Applied

- **BR-01** — Match prediction window closes 1 hour before start time (stored as `lock_time`)
- **BR-02** — Users cannot view each other's predictions while the window is open
- **BR-02** — Head-to-head becomes available ONLY after `lock_time` has passed
- **NFR-04** — "Prediction lock must be enforced at the database level"
- Requirement: "After lock, no edits are allowed"
- Requirement: "Head-to-head (among the users) becomes available only after lock"
- Requirement: "Points must never be accepted via API, system calculates" — no score fields in prediction DTOs

---

## Database Changes

### Migration: `V5__predictions.sql` (partial — league predictions in TASK-07)

```sql
-- ─── Match Predictions ───────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS match_predictions (
    id                          UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id                     UUID        NOT NULL REFERENCES users(id),
    match_id                    UUID        NOT NULL REFERENCES matches(id),
    predicted_winner_team_id    UUID        REFERENCES teams(id),
    predicted_toss_winner_id    UUID        REFERENCES teams(id),
    predicted_player_of_match_id UUID       REFERENCES players(id),
    is_locked                   BOOLEAN     NOT NULL DEFAULT FALSE,
    is_deleted                  BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at                  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by                  VARCHAR(255),
    updated_at                  TIMESTAMPTZ,
    updated_by                  VARCHAR(255),
    version                     BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT uq_user_match_prediction UNIQUE (user_id, match_id)
);

CREATE INDEX IF NOT EXISTS idx_match_predictions_user_match
    ON match_predictions (user_id, match_id) WHERE is_deleted = FALSE;
CREATE INDEX IF NOT EXISTS idx_match_predictions_match_id
    ON match_predictions (match_id) WHERE is_deleted = FALSE;

-- ─── DB-Level Lock Trigger ───────────────────────────────────────────────────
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

---

## Entity

### `MatchPrediction.java`
```java
@Entity
@Table(name = "match_predictions")
public class MatchPrediction extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "predicted_winner_team_id")
    private Team predictedWinnerTeam;  // nullable

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "predicted_toss_winner_id")
    private Team predictedTossWinner;  // nullable

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "predicted_player_of_match_id")
    private Player predictedPlayerOfMatch;  // nullable

    @Column(name = "is_locked", nullable = false)
    private boolean isLocked = false;
}
```

---

## Repository

### `MatchPredictionRepository.java`
```java
public interface MatchPredictionRepository extends JpaRepository<MatchPrediction, UUID> {
    Optional<MatchPrediction> findByUserIdAndMatchIdAndIsDeletedFalse(UUID userId, UUID matchId);
    List<MatchPrediction> findAllByMatchIdAndIsDeletedFalse(UUID matchId);
    // users who have NOT predicted a match (for reminder emails)
    @Query("SELECT u FROM User u WHERE u.isDeleted = false AND u.isActive = true " +
           "AND u.role = 'USER' " +
           "AND NOT EXISTS (SELECT 1 FROM MatchPrediction mp " +
           "               WHERE mp.user = u AND mp.match.id = :matchId " +
           "               AND mp.isDeleted = false)")
    List<User> findUsersWithNoPredictionForMatch(@Param("matchId") UUID matchId);
    // count of predictions per match (for admin stats)
    long countByMatchIdAndIsDeletedFalse(UUID matchId);
}
```

---

## Services

### `MatchPredictionService.java` (Interface)
```java
public interface MatchPredictionService {
    MatchPredictionResponse submitPrediction(UUID matchId, MatchPredictionRequest request);
    MatchPredictionResponse updatePrediction(UUID matchId, MatchPredictionRequest request);
    MatchPredictionResponse getMyPrediction(UUID matchId);
    List<MatchPredictionResponse> getAllPredictions(UUID matchId);  // post-lock only
    List<User> getUsersWithNoPrediction(UUID matchId);  // for email scheduler
}
```

### `MatchPredictionServiceImpl.java` — Key Logic

```
submitPrediction():
  1. Load match; assert it exists and is not deleted
  2. APPLICATION-LAYER check: if match.lockTime <= now() → throw BusinessException(409)
     (DB trigger is the safety net; application check gives cleaner error message)
  3. Assert no existing prediction for this user+match → 409 if duplicate
  4. Validate predicted teams/players belong to the match's season
  5. Save MatchPrediction
  6. Return response

updatePrediction():
  1. Load existing prediction; assert it exists → 404 if not
  2. APPLICATION-LAYER check: if match.lockTime <= now() → throw BusinessException(409)
  3. Update fields (all three nullable — user can clear a prediction)
  4. Save and return

getMyPrediction():
  Returns own prediction (available pre and post lock)
  Adds correctness flags from MatchResult if result is published

getAllPredictions():
  1. Load match
  2. Assert match.lockTime <= now() → throw 403 if prediction window still open
  3. Return all predictions with correctness indicators (if result published)
```

### Correctness Logic (applied in responses after result published)
```
For each prediction row when returning:
  isWinnerCorrect    = result.winnerTeamId == prediction.predictedWinnerTeamId
                       OR (result.isTie && prediction.predictedWinnerTeamId != null)
  isTossCorrect      = result.tossWinnerTeamId == prediction.predictedTossWinnerId
  isPlayerCorrect    = result.playerOfMatchId == prediction.predictedPlayerOfMatchId
```

---

## Controllers

### `MatchPredictionController.java`
```
POST   /api/v1/matches/{matchId}/predictions        → submitPrediction [USER]
PUT    /api/v1/matches/{matchId}/predictions        → updatePrediction [USER]
GET    /api/v1/matches/{matchId}/predictions/me     → getMyPrediction [Authenticated]
GET    /api/v1/matches/{matchId}/predictions        → getAllPredictions [Authenticated, post-lock only]
```

---

## DTOs

### Request DTO

**`MatchPredictionRequest`**
```json
{
  "predictedWinnerTeamId": "uuid",
  "predictedTossWinnerId": "uuid",
  "predictedPlayerOfMatchId": "uuid"
}
```
- All fields are optional (partial prediction allowed)
- If a UUID is provided, it must be a valid team/player in this season

### Response DTO

**`MatchPredictionResponse`**
```json
{
  "id": "uuid",
  "matchId": "uuid",
  "userId": "uuid",
  "username": "john_doe",
  "predictedWinnerTeam": {
    "id": "uuid",
    "name": "Mumbai Indians",
    "shortName": "MI"
  },
  "predictedTossWinner": {
    "id": "uuid",
    "name": "Chennai Super Kings",
    "shortName": "CSK"
  },
  "predictedPlayerOfMatch": {
    "id": "uuid",
    "name": "Rohit Sharma"
  },
  "isLocked": false,
  "correctness": {
    "isWinnerCorrect": null,
    "isTossCorrect": null,
    "isPlayerCorrect": null
  },
  "submittedAt": "2026-05-23T10:00:00Z"
}
```
- `correctness` fields are `null` until match result is published
- In `getAllPredictions`, hide `username` and details while window is open (security — but this endpoint already blocks pre-lock calls)

---

## Tests

### Unit Tests: `MatchPredictionServiceTest.java`
- [ ] Submit prediction — success
- [ ] Submit prediction — after lock time (app-layer) → BusinessException 409
- [ ] Submit prediction — duplicate for same user+match → BusinessException 409
- [ ] Submit prediction — predicted team not in season → BusinessException 400
- [ ] Update prediction — success (before lock)
- [ ] Update prediction — after lock → BusinessException 409
- [ ] Get own prediction — returns own record pre and post lock
- [ ] Get all predictions — before lock → BusinessException 403
- [ ] Get all predictions — after lock → returns all records
- [ ] Correctness flags populated when result is published

### Controller Tests: `MatchPredictionControllerTest.java`
- [ ] `POST /matches/{id}/predictions` unauthenticated → 401
- [ ] `POST /matches/{id}/predictions` valid → 201
- [ ] `POST /matches/{id}/predictions` duplicate → 409
- [ ] `GET /matches/{id}/predictions` before lock → 403
- [ ] `GET /matches/{id}/predictions` after lock → 200 with all predictions

### Integration Test
- [ ] DB trigger blocks insert after lock_time at database level
- [ ] DB trigger blocks update after lock_time at database level

---

## Acceptance Criteria

- [ ] `POST .../predictions` creates prediction; returns 409 if window closed
- [ ] `PUT .../predictions` updates prediction; returns 409 if window closed
- [ ] DB trigger independently blocks inserts/updates after `lock_time` (failsafe)
- [ ] `GET .../predictions/me` returns own prediction at any time
- [ ] `GET .../predictions` returns 403 before `lock_time` passes; 200 after
- [ ] All three prediction fields optional — user can predict any subset
- [ ] Predicted teams/players validated to belong to the match's season
- [ ] Correctness indicators appear in response only after result is published
- [ ] No score fields ever appear in prediction request or response
- [ ] Predictions for CANCELLED matches still stored but score = 0 (no points)
