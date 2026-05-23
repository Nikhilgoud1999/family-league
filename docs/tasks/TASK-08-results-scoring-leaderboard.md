# TASK-08 — Results, Scoring & Leaderboard
**Status:** ⬜ Not Started  
**Sprint:** 5  
**Depends On:** TASK-06 (Match Predictions), TASK-07 (League Predictions)  
**Blocks:** TASK-09 (Email Notifications — uses leaderboard events)

---

## Overview

Admin publishes match results. The system then asynchronously calculates points for every prediction, inserts immutable `prediction_scores` records, aggregates totals into `user_season_scores`, and ranks participants. Points are **never accepted via API** — entirely server-calculated. On season close, league prediction scores are also calculated. The admin receives an email after each leaderboard recalculation.

---

## User Stories Covered

| Story | Description |
|-------|-------------|
| US-7.1 | Admin publishes a match result |
| US-7.2 | System calculates match prediction points (async) |
| US-7.3 | System updates leaderboard rankings |
| US-7.4 | User views season leaderboard |
| US-7.5 | User views personal score summary |

---

## Business Rules Applied

- **BR-03** — "Each correct prediction earns exactly 1 point"
- **BR-03** — "Tie rule: if the match ends in a tie, any user who predicted either team as the winner earns the point"
- **BR-03** — "Points are NEVER accepted via API — system calculates exclusively"
- **BR-04** — "Only Admin users can publish match results"
- **BR-04** — "Publishing a result immediately triggers async leaderboard recalculation"
- **BR-04** — "Admin receives email after recalculation completes"
- **BR-05** — League-level scoring calculated when admin closes the season
- Requirement: "Leader board calculations needs to be performed in async mode and informed to admin via email"
- Requirement: "Rankings recalculate after each confirmed result"
- Data Model D-06: "`prediction_scores` is immutable — corrections use negative-row reversal"
- Requirement: "Total points determine rank. Rankings recalculate after each confirmed result."
- Requirement: "Cancelled matches award no points"

---

## Database Changes

### Migration: `V6__results_scores.sql`

```sql
-- ─── Match Results ────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS match_results (
    id                    UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    match_id              UUID        NOT NULL UNIQUE REFERENCES matches(id),
    winner_team_id        UUID        REFERENCES teams(id),
    toss_winner_team_id   UUID        NOT NULL REFERENCES teams(id),
    player_of_match_id    UUID        REFERENCES players(id),
    is_tie                BOOLEAN     NOT NULL DEFAULT FALSE,
    published_by          UUID        NOT NULL REFERENCES users(id),
    published_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    is_deleted            BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by            VARCHAR(255),
    updated_at            TIMESTAMPTZ,
    updated_by            VARCHAR(255),
    version               BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT chk_winner_or_tie CHECK (is_tie = TRUE OR winner_team_id IS NOT NULL)
);

CREATE INDEX IF NOT EXISTS idx_match_results_match_id
    ON match_results (match_id) WHERE is_deleted = FALSE;

-- ─── Prediction Scores (IMMUTABLE — no soft delete) ──────────────────────────
CREATE TABLE IF NOT EXISTS prediction_scores (
    id                UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id           UUID         NOT NULL REFERENCES users(id),
    season_id         UUID         NOT NULL REFERENCES seasons(id),
    match_result_id   UUID         NOT NULL REFERENCES match_results(id),
    prediction_type   VARCHAR(30)  NOT NULL,
    prediction_ref_id UUID         NOT NULL,
    points_awarded    INT          NOT NULL DEFAULT 1,
    calculated_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    version           BIGINT       NOT NULL DEFAULT 0
);
-- NO is_deleted column — immutable records; corrections via negative-point rows

CREATE INDEX IF NOT EXISTS idx_prediction_scores_user_season
    ON prediction_scores (user_id, season_id);
CREATE INDEX IF NOT EXISTS idx_prediction_scores_match_result
    ON prediction_scores (match_result_id);

-- ─── User Season Scores (Aggregated Leaderboard) ─────────────────────────────
CREATE TABLE IF NOT EXISTS user_season_scores (
    id                  UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id             UUID        NOT NULL REFERENCES users(id),
    season_id           UUID        NOT NULL REFERENCES seasons(id),
    total_points        INT         NOT NULL DEFAULT 0,
    rank                INT,
    last_calculated_at  TIMESTAMPTZ NOT NULL,
    is_deleted          BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          VARCHAR(255),
    updated_at          TIMESTAMPTZ,
    updated_by          VARCHAR(255),
    version             BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT uq_user_season_score UNIQUE (user_id, season_id)
);

CREATE INDEX IF NOT EXISTS idx_user_season_scores_season_rank
    ON user_season_scores (season_id, rank) WHERE is_deleted = FALSE;
CREATE INDEX IF NOT EXISTS idx_user_season_scores_user_id
    ON user_season_scores (user_id) WHERE is_deleted = FALSE;
```

---

## Entities

### `MatchResult.java`
```java
@Entity
@Table(name = "match_results")
public class MatchResult extends BaseEntity {
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false, unique = true)
    private Match match;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "winner_team_id")
    private Team winnerTeam;      // null if isTie = true

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "toss_winner_team_id", nullable = false)
    private Team tossWinnerTeam;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "player_of_match_id")
    private Player playerOfMatch;

    @Column(name = "is_tie", nullable = false)
    private boolean isTie = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "published_by", nullable = false)
    private User publishedBy;

    @Column(name = "published_at", nullable = false)
    private Instant publishedAt;
}
```

### `PredictionScore.java`
```java
@Entity
@Table(name = "prediction_scores")
// NOTE: Does NOT extend BaseEntity — immutable, no soft delete
public class PredictionScore {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "season_id", nullable = false)
    private Season season;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_result_id", nullable = false)
    private MatchResult matchResult;

    @Enumerated(EnumType.STRING)
    @Column(name = "prediction_type", nullable = false, length = 30)
    private PredictionType predictionType;

    @Column(name = "prediction_ref_id", nullable = false)
    private UUID predictionRefId;

    @Column(name = "points_awarded", nullable = false)
    private int pointsAwarded = 1;  // can be -1 for reversal rows

    @Column(name = "calculated_at", nullable = false)
    private Instant calculatedAt = Instant.now();

    @Version
    private Long version;
}
```

### `UserSeasonScore.java`
```java
@Entity
@Table(name = "user_season_scores")
public class UserSeasonScore extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "season_id", nullable = false)
    private Season season;

    @Column(name = "total_points", nullable = false)
    private int totalPoints = 0;

    @Column(name = "rank")
    private Integer rank;

    @Column(name = "last_calculated_at", nullable = false)
    private Instant lastCalculatedAt;
}
```

---

## Enums

### `PredictionType.java`
```java
public enum PredictionType {
    MATCH_WINNER,
    TOSS_WINNER,
    PLAYER_OF_MATCH,
    LEAGUE_POSITION
}
```

---

## Repositories

### `MatchResultRepository.java`
```java
public interface MatchResultRepository extends JpaRepository<MatchResult, UUID> {
    Optional<MatchResult> findByMatchIdAndIsDeletedFalse(UUID matchId);
    boolean existsByMatchIdAndIsDeletedFalse(UUID matchId);
}
```

### `PredictionScoreRepository.java`
```java
public interface PredictionScoreRepository extends JpaRepository<PredictionScore, UUID> {
    List<PredictionScore> findAllByUserIdAndSeasonId(UUID userId, UUID seasonId);
    // aggregate total points per user in a season
    @Query("SELECT ps.user.id, SUM(ps.pointsAwarded) FROM PredictionScore ps " +
           "WHERE ps.season.id = :seasonId GROUP BY ps.user.id")
    List<Object[]> sumPointsBySeasonId(@Param("seasonId") UUID seasonId);
    // reverse previous scores for a result (correction flow)
    List<PredictionScore> findAllByMatchResultId(UUID matchResultId);
}
```

### `UserSeasonScoreRepository.java`
```java
public interface UserSeasonScoreRepository extends JpaRepository<UserSeasonScore, UUID> {
    Optional<UserSeasonScore> findByUserIdAndSeasonIdAndIsDeletedFalse(UUID userId, UUID seasonId);
    Page<UserSeasonScore> findAllBySeasonIdAndIsDeletedFalseOrderByRankAsc(UUID seasonId, Pageable pageable);
    List<UserSeasonScore> findAllBySeasonIdAndIsDeletedFalse(UUID seasonId);
}
```

---

## Services

### `ResultService.java` (Interface)
```java
public interface ResultService {
    MatchResultResponse publishResult(UUID matchId, PublishResultRequest request);
    MatchResultResponse updateResult(UUID matchId, PublishResultRequest request);
    MatchResultResponse getResult(UUID matchId);
}
```

### `ScoringService.java` (Interface)
```java
public interface ScoringService {
    @Async
    void calculateMatchScores(UUID matchResultId);
    void calculateLeagueScores(UUID seasonId);  // called on season CLOSE
}
```

### `LeaderboardService.java` (Interface)
```java
public interface LeaderboardService {
    @Async
    void recalculateLeaderboard(UUID seasonId);
    PagedResponse<LeaderboardEntryResponse> getLeaderboard(UUID seasonId, Pageable pageable);
    PersonalScoreResponse getMyScore(UUID seasonId);
}
```

### `ResultServiceImpl.java` — Key Logic
```
publishResult():
  1. Assert match exists and status is not CANCELLED
  2. Assert no existing result for this match → 409 if duplicate
  3. Assert current user is ADMIN (double-check beyond SecurityConfig)
  4. Validate: if isTie = false, winnerTeamId must be provided
  5. Validate winnerTeam and tossWinnerTeam are in the match's season
  6. Validate playerOfMatch is active and belongs to a team in the season
  7. Save MatchResult with publishedBy = current authenticated user
  8. Update match.status = COMPLETED
  9. Trigger async: scoringService.calculateMatchScores(matchResult.id)
  10. Send email alert to admin: "Result published for match {matchNumber}"
  11. Return MatchResultResponse

updateResult() (result correction flow):
  1. Assert result already exists
  2. Insert negative-point reversal rows in prediction_scores for prior result
  3. Update the match result record
  4. Trigger async recalculation again
```

### `ScoringServiceImpl.java` — Scoring Logic
```
calculateMatchScores(matchResultId):
  1. Load MatchResult with match, season, all predictions
  2. Load all MatchPredictions for this match (not deleted)
  3. For each prediction:
       a. Check predicted_winner_team_id:
            - if result.is_tie = TRUE and prediction.predictedWinnerTeamId IS NOT NULL → +1
            - else if prediction.predictedWinnerTeamId == result.winnerTeamId → +1
       b. Check predicted_toss_winner_id:
            - if prediction.predictedTossWinnerId == result.tossWinnerTeamId → +1
       c. Check predicted_player_of_match_id:
            - if prediction.predictedPlayerOfMatchId == result.playerOfMatchId → +1
  4. Insert PredictionScore rows (only for points > 0)
  5. Call leaderboardService.recalculateLeaderboard(seasonId)

calculateLeagueScores(seasonId):
  Called when admin closes the season (status → CLOSED)
  1. Get final team positions from actual league (stored in season's match results — 
     derive from team win/loss record, OR admin sets final standings explicitly)
  NOTE: Requires final standings mechanism (see Acceptance Criteria note)
  2. Load all LeaguePredictions for this season
  3. For each row: if prediction.predictedPosition matches actual position → insert PredictionScore (+1)
  4. Call leaderboardService.recalculateLeaderboard(seasonId)
```

### `LeaderboardServiceImpl.java` — Ranking Logic
```
recalculateLeaderboard(seasonId):
  1. Aggregate: SELECT user_id, SUM(points_awarded) FROM prediction_scores 
                WHERE season_id = seasonId GROUP BY user_id
  2. Rank using RANK() logic: sort by total DESC, ties share same rank
  3. Upsert user_season_scores (insert or update via UNIQUE constraint)
  4. Set last_calculated_at = now()
  5. Send admin email: "Leaderboard recalculated for season {seasonName}"
```

---

## Controllers

### `ResultController.java`
```
POST   /api/v1/matches/{matchId}/results    → publishResult [ADMIN]
PUT    /api/v1/matches/{matchId}/results    → updateResult [ADMIN]
GET    /api/v1/matches/{matchId}/results    → getResult [Authenticated]
```

### `LeaderboardController.java`
```
GET    /api/v1/seasons/{seasonId}/leaderboard          → getLeaderboard(page, size) [Authenticated]
GET    /api/v1/seasons/{seasonId}/scores/me            → getMyScore [Authenticated]
GET    /api/v1/seasons/{seasonId}/scores/{userId}      → getUserScore [ADMIN]
```

---

## DTOs

### Request DTO

**`PublishResultRequest`**
```json
{
  "winnerTeamId": "uuid",
  "tossWinnerTeamId": "uuid",
  "playerOfMatchId": "uuid",
  "isTie": false
}
```
Validation:
- `tossWinnerTeamId` @NotNull
- `isTie` @NotNull
- If `isTie = false`, `winnerTeamId` must be present

### Response DTOs

**`MatchResultResponse`**
```json
{
  "id": "uuid",
  "matchId": "uuid",
  "matchNumber": 1,
  "winnerTeam": { "id": "uuid", "name": "Mumbai Indians", "shortName": "MI" },
  "tossWinnerTeam": { "id": "uuid", "name": "Chennai Super Kings", "shortName": "CSK" },
  "playerOfMatch": { "id": "uuid", "name": "Rohit Sharma" },
  "isTie": false,
  "publishedBy": "admin_user",
  "publishedAt": "2026-05-23T18:00:00Z"
}
```

**`LeaderboardEntryResponse`**
```json
{
  "rank": 1,
  "userId": "uuid",
  "username": "john_doe",
  "avatarUrl": "https://...",
  "totalPoints": 15,
  "lastCalculatedAt": "2026-05-23T18:05:00Z"
}
```

**`PersonalScoreResponse`**
```json
{
  "userId": "uuid",
  "seasonId": "uuid",
  "seasonName": "IPL 2024",
  "totalPoints": 12,
  "rank": 3,
  "breakdown": [
    {
      "matchId": "uuid",
      "matchNumber": 1,
      "pointsEarned": 3,
      "details": [
        { "predictionType": "MATCH_WINNER", "points": 1 },
        { "predictionType": "TOSS_WINNER", "points": 1 },
        { "predictionType": "PLAYER_OF_MATCH", "points": 1 }
      ]
    }
  ]
}
```

---

## Tests

### Unit Tests: `ResultServiceTest.java`
- [ ] Publish result — success
- [ ] Publish result — match already has result → 409
- [ ] Publish result — `isTie = false` and `winnerTeamId` null → 400
- [ ] Publish result — CANCELLED match → 400
- [ ] Update result — inserts reversal rows

### Unit Tests: `ScoringServiceTest.java`
- [ ] MATCH_WINNER correct → 1 point
- [ ] MATCH_WINNER incorrect → 0 points
- [ ] TIE rule — user predicted either team → 1 point
- [ ] TIE rule — user predicted null winner → 0 points
- [ ] TOSS_WINNER correct → 1 point
- [ ] PLAYER_OF_MATCH correct → 1 point
- [ ] No prediction made (null field) → 0 points for that type
- [ ] CANCELLED match → no scores inserted

### Unit Tests: `LeaderboardServiceTest.java`
- [ ] Equal points → same rank (standard competition ranking)
- [ ] Ranks assigned in descending points order
- [ ] User with no predictions → 0 points, ranked last

### Controller Tests
- [ ] `POST /matches/{id}/results` as USER → 403
- [ ] `POST /matches/{id}/results` as ADMIN → 201
- [ ] `POST /matches/{id}/results` duplicate → 409
- [ ] `GET /seasons/{id}/leaderboard` paginated → 200

---

## Acceptance Criteria

- [ ] `POST .../results` only accessible by ADMIN
- [ ] One result per match; second POST returns 409
- [ ] Tie rule: any non-null winner prediction earns the point when `isTie = true`
- [ ] No API can submit or modify scores (no `points` field anywhere in request DTOs)
- [ ] Scoring runs `@Async` — result publish returns immediately
- [ ] Leaderboard reflects updated scores after async job completes
- [ ] Equal-points users share the same rank
- [ ] Admin receives email after leaderboard recalculation (covered in TASK-09)
- [ ] CANCELLED matches produce no `prediction_scores` rows
- [ ] Result correction flow inserts negative reversal rows, never deletes scores

> **Note on League Scoring:** Admin closing the season (COMPLETED → CLOSED transition in `SeasonService`) should trigger `scoringService.calculateLeagueScores(seasonId)`. The "final standings" input (actual team positions) must either be explicitly submitted by admin via a separate `POST /seasons/{id}/final-standings` endpoint, or derived from match results. A decision must be logged in DECISIONS.md.
