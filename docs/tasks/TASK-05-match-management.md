# TASK-05 — Match Management
**Status:** ⬜ Not Started  
**Sprint:** 3  
**Depends On:** TASK-03 (League/Season), TASK-04 (Team/Player)  
**Blocks:** TASK-06 (Match Predictions), TASK-07 (League Predictions lock time), TASK-08 (Results)

---

## Overview

Implement match scheduling within a season. Each match is between two teams with a fixed start time. The system automatically derives `lock_time = start_time − 1 hour` (configurable). When the first match of a season is created, the system also sets `season.league_lock_time = start_time − 4 hours` (configurable). Both lock times are stored as DB columns, enabling index-backed scheduler scans and DB-level trigger enforcement.

---

## User Stories Covered

| Story | Description |
|-------|-------------|
| US-4.1 | Admin creates a match |
| US-4.2 | Admin updates match status |
| US-4.3 | Any user views the match schedule for a season |

---

## Business Rules Applied

- **BR-01** — Match prediction window closes `1 hour before start_time` → stored as `lock_time`
- **BR-01** — League prediction window closes `4 hours before first match` → stored as `season.league_lock_time`
- **BR-05** — Match cannot be created in a CLOSED season
- **BR-07** — Soft delete; full audit trail
- Requirement: "Match is created with schedule and lock time"
- Requirement: "League schedule is exact replica of actual league"
- Requirement: "System enforces lock n hours before the match starts" — lock_time stored and enforced at DB level
- Requirement: "Configurability to the max" — `MATCH_LOCK_HOURS` and `LEAGUE_LOCK_HOURS` from env
- Data Model: `CHECK (home_team_id <> away_team_id)`, `CHECK (lock_time = start_time - INTERVAL '1 hour')`, `UNIQUE (season_id, match_number)`

---

## Database Changes

### Migration: `V4__matches.sql`

```sql
-- ─── Matches ─────────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS matches (
    id             UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    season_id      UUID         NOT NULL REFERENCES seasons(id),
    home_team_id   UUID         NOT NULL REFERENCES teams(id),
    away_team_id   UUID         NOT NULL REFERENCES teams(id),
    match_number   INT          NOT NULL,
    venue          VARCHAR(200),
    start_time     TIMESTAMPTZ  NOT NULL,
    lock_time      TIMESTAMPTZ  NOT NULL,
    status         VARCHAR(20)  NOT NULL DEFAULT 'SCHEDULED',
    is_deleted     BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by     VARCHAR(255),
    updated_at     TIMESTAMPTZ,
    updated_by     VARCHAR(255),
    version        BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT chk_different_teams  CHECK (home_team_id <> away_team_id),
    CONSTRAINT uq_season_match_number UNIQUE (season_id, match_number)
);

CREATE INDEX IF NOT EXISTS idx_matches_season_id
    ON matches (season_id) WHERE is_deleted = FALSE;
CREATE INDEX IF NOT EXISTS idx_matches_start_time
    ON matches (start_time) WHERE status = 'SCHEDULED';
CREATE INDEX IF NOT EXISTS idx_matches_lock_time
    ON matches (lock_time) WHERE is_deleted = FALSE;
CREATE INDEX IF NOT EXISTS idx_matches_status
    ON matches (status) WHERE is_deleted = FALSE;
```

---

## Entities

### `Match.java`
```java
@Entity
@Table(name = "matches")
public class Match extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "season_id", nullable = false)
    private Season season;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "home_team_id", nullable = false)
    private Team homeTeam;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "away_team_id", nullable = false)
    private Team awayTeam;

    @Column(name = "match_number", nullable = false)
    private Integer matchNumber;

    @Column(length = 200)
    private String venue;

    @Column(name = "start_time", nullable = false)
    private Instant startTime;

    @Column(name = "lock_time", nullable = false)
    private Instant lockTime;  // derived: startTime - MATCH_LOCK_HOURS

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MatchStatus status = MatchStatus.SCHEDULED;
}
```

---

## Enums

### `MatchStatus.java`
```java
public enum MatchStatus {
    SCHEDULED,   // upcoming; predictions open until lock_time
    LIVE,        // in progress; predictions locked
    COMPLETED,   // result published; points calculated
    CANCELLED    // no points awarded
}
```

---

## Repositories

### `MatchRepository.java`
```java
public interface MatchRepository extends JpaRepository<Match, UUID> {
    Optional<Match> findByIdAndIsDeletedFalse(UUID id);
    Page<Match> findAllBySeasonIdAndIsDeletedFalse(UUID seasonId, Pageable pageable);

    // find matches whose lock_time is within the next N hours (for scheduler)
    @Query("SELECT m FROM Match m WHERE m.isDeleted = false " +
           "AND m.status = 'SCHEDULED' " +
           "AND m.lockTime BETWEEN :now AND :threshold")
    List<Match> findMatchesAboutToLock(@Param("now") Instant now,
                                       @Param("threshold") Instant threshold);

    // check if this is the first match in the season (for league_lock_time)
    boolean existsBySeasonIdAndIsDeletedFalse(UUID seasonId);

    // earliest match in a season (for league_lock_time calculation)
    Optional<Match> findFirstBySeasonIdAndIsDeletedFalseOrderByStartTimeAsc(UUID seasonId);
}
```

---

## Services

### `MatchService.java` (Interface)
```java
public interface MatchService {
    MatchResponse createMatch(UUID seasonId, CreateMatchRequest request);
    MatchResponse getMatchById(UUID id);
    PagedResponse<MatchResponse> getMatchesBySeason(UUID seasonId, Pageable pageable);
    MatchResponse updateMatch(UUID id, UpdateMatchRequest request);
    MatchResponse updateMatchStatus(UUID id, MatchStatus newStatus);
    void deleteMatch(UUID id);
}
```

### `MatchServiceImpl.java` — Key Logic

```
createMatch():
  1. Assert season is not CLOSED (seasonService.assertNotClosed)
  2. Assert both teams are assigned to the season (seasonTeamService.assertTeamInSeason)
  3. Assert homeTeam != awayTeam → 400
  4. Assert match_number unique within season → 409
  5. Compute lockTime = startTime - matchLockHours (from config @Value)
  6. Save match
  7. If this is the FIRST match in the season:
       leagueLockTime = startTime - leagueLockHours (from config @Value)
       season.setLeagueLockTime(leagueLockTime)
       seasonRepository.save(season)
  8. Return MatchResponse

updateMatch():
  1. Assert season is not CLOSED
  2. Assert match is not COMPLETED or CANCELLED
  3. Recompute lockTime if startTime changes
  4. If startTime changes AND was the earliest match, recalculate league_lock_time
  5. Save and return

updateMatchStatus():
  Valid transitions:
    SCHEDULED → LIVE
    SCHEDULED → CANCELLED
    LIVE → COMPLETED
    LIVE → CANCELLED
  Invalid → BusinessException

deleteMatch():
  1. Assert season is not CLOSED
  2. Soft delete
  3. If deleted match was the earliest, recalculate league_lock_time for season
```

---

## Configuration Properties
```yaml
app:
  match:
    lock-hours: ${MATCH_LOCK_HOURS:1}
  league:
    lock-hours: ${LEAGUE_LOCK_HOURS:4}
```
Injected via `@Value("${app.match.lock-hours}")` in service.

---

## Controllers

### `MatchController.java`
```
GET    /api/v1/seasons/{seasonId}/matches          → getMatchesBySeason(page, size, sortBy, sortDir)
POST   /api/v1/seasons/{seasonId}/matches          → createMatch [ADMIN]
GET    /api/v1/matches/{id}                        → getMatchById
PUT    /api/v1/matches/{id}                        → updateMatch [ADMIN]
PATCH  /api/v1/matches/{id}/status                 → updateMatchStatus [ADMIN]
DELETE /api/v1/matches/{id}                        → deleteMatch [ADMIN]
```

---

## DTOs

### Request DTOs

**`CreateMatchRequest`**
```json
{
  "homeTeamId": "uuid",
  "awayTeamId": "uuid",
  "matchNumber": 1,
  "venue": "Wankhede Stadium, Mumbai",
  "startTime": "2024-03-22T14:00:00Z"
}
```
Validation:
- `homeTeamId` @NotNull
- `awayTeamId` @NotNull
- `matchNumber` @NotNull @Min(1)
- `startTime` @NotNull @Future

**`UpdateMatchRequest`**
```json
{
  "venue": "Updated Venue",
  "startTime": "2024-03-22T15:00:00Z"
}
```

**`MatchStatusRequest`**
```json
{
  "status": "LIVE"
}
```
Validation: `status` @NotNull, valid MatchStatus enum value

### Response DTO

**`MatchResponse`**
```json
{
  "id": "uuid",
  "seasonId": "uuid",
  "seasonName": "IPL 2024",
  "homeTeam": {
    "id": "uuid",
    "name": "Mumbai Indians",
    "shortName": "MI"
  },
  "awayTeam": {
    "id": "uuid",
    "name": "Chennai Super Kings",
    "shortName": "CSK"
  },
  "matchNumber": 1,
  "venue": "Wankhede Stadium, Mumbai",
  "startTime": "2024-03-22T14:00:00Z",
  "lockTime": "2024-03-22T13:00:00Z",
  "status": "SCHEDULED",
  "isPredictionOpen": true,
  "createdAt": "2026-05-23T10:00:00Z"
}
```
`isPredictionOpen` = `lockTime.isAfter(Instant.now())`

---

## Tests

### Unit Tests: `MatchServiceTest.java`
- [ ] Create match — success; `lock_time = startTime − 1h`
- [ ] Create first match in season — sets `season.league_lock_time = startTime − 4h`
- [ ] Create match — homeTeam == awayTeam → BusinessException
- [ ] Create match — team not in season → BusinessException
- [ ] Create match — duplicate match_number in season → BusinessException
- [ ] Create match — in CLOSED season → BusinessException
- [ ] Update match — changes startTime → lock_time recalculated
- [ ] Update earliest match — league_lock_time recalculated
- [ ] Status transition: SCHEDULED → LIVE → COMPLETED (valid)
- [ ] Status transition: COMPLETED → LIVE (invalid) → BusinessException
- [ ] Delete earliest match — league_lock_time recalculated

### Controller Tests: `MatchControllerTest.java`
- [ ] `POST /seasons/{id}/matches` as USER → 403
- [ ] `POST /seasons/{id}/matches` as ADMIN → 201
- [ ] `POST` with homeTeamId == awayTeamId → 400
- [ ] `POST` with `startTime` in the past → 400
- [ ] `GET /seasons/{id}/matches` — paginated + sorted by startTime

---

## Acceptance Criteria

- [ ] `POST /seasons/{seasonId}/matches` creates match; `lock_time` auto-derived as `startTime − 1h`
- [ ] First match creation sets `season.league_lock_time = startTime − 4h`
- [ ] Match with `homeTeamId == awayTeamId` returns 400
- [ ] Team not assigned to season → 400
- [ ] Duplicate `matchNumber` within season → 409
- [ ] Match created in CLOSED season → 403
- [ ] `GET /seasons/{id}/matches` supports pagination and sort by `startTime`
- [ ] `MatchResponse.isPredictionOpen` computed correctly from `lockTime`
- [ ] CANCELLED matches will award no points (enforced in scoring task)
