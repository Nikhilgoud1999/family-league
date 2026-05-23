# TASK-03 — League & Season Management
**Status:** ⬜ Not Started  
**Sprint:** 2  
**Depends On:** TASK-01, TASK-02  
**Blocks:** TASK-04 (Teams), TASK-05 (Matches), TASK-06, TASK-07, TASK-08, TASK-09

---

## Overview

Implement the umbrella League entity and its Season instances. A League is a named competition (e.g., "IPL"). A Season is one specific running instance of that league (e.g., "IPL 2024"). The season drives the entire prediction lifecycle — its `league_lock_time` gates league-level predictions, and its `status` governs what operations are permitted.

---

## User Stories Covered

| Story | Description |
|-------|-------------|
| US-2.1 | Admin creates a league |
| US-2.2 | Admin creates a season under a league |
| US-2.3 | Admin transitions season status lifecycle |
| US-2.4 | Any user browses leagues and seasons |

---

## Business Rules Applied

- **BR-05** — Season lifecycle: `UPCOMING → IN_PROGRESS → COMPLETED → CLOSED`
- **BR-05** — `CLOSED` season is fully immutable — no writes, even by ADMIN
- **BR-01** — `league_lock_time` = first match `start_time − 4 hours` (set when first match is created, NOT here)
- **BR-07** — Soft delete; full audit trail
- Requirement: "Teams are independent of League season (Each team could play many leagues of Same name)"
- Requirement: "Closed leagues are accessible but without amend capability (not even for Admin)"
- Requirement: "Admin APIs to create entire set of League Information"
- Requirement: "Configurability to the max" — `LEAGUE_LOCK_HOURS` from env

---

## Database Changes

### Migration: `V2__leagues_seasons.sql`

```sql
-- ─── Leagues ─────────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS leagues (
    id          UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    name        VARCHAR(100)  NOT NULL,
    description TEXT,
    sport       VARCHAR(50)   NOT NULL,
    status      VARCHAR(20)   NOT NULL DEFAULT 'ACTIVE',
    is_deleted  BOOLEAN       NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    created_by  VARCHAR(255),
    updated_at  TIMESTAMPTZ,
    updated_by  VARCHAR(255),
    version     BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT uq_leagues_name UNIQUE (name)
);

CREATE INDEX IF NOT EXISTS idx_leagues_name
    ON leagues (name) WHERE is_deleted = FALSE;
CREATE INDEX IF NOT EXISTS idx_leagues_sport
    ON leagues (sport) WHERE is_deleted = FALSE;

-- ─── Seasons ─────────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS seasons (
    id                UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    league_id         UUID         NOT NULL REFERENCES leagues(id),
    name              VARCHAR(150) NOT NULL,
    description       TEXT,
    status            VARCHAR(20)  NOT NULL DEFAULT 'UPCOMING',
    start_date        DATE         NOT NULL,
    end_date          DATE,
    league_lock_time  TIMESTAMPTZ,
    is_deleted        BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by        VARCHAR(255),
    updated_at        TIMESTAMPTZ,
    updated_by        VARCHAR(255),
    version           BIGINT       NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_seasons_league_id
    ON seasons (league_id) WHERE is_deleted = FALSE;
CREATE INDEX IF NOT EXISTS idx_seasons_status
    ON seasons (status) WHERE is_deleted = FALSE;
```

---

## Entities

### `League.java`
```java
@Entity
@Table(name = "leagues")
public class League extends BaseEntity {
    @Column(nullable = false, unique = true)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private String sport;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LeagueStatus status = LeagueStatus.ACTIVE;

    @OneToMany(mappedBy = "league", fetch = FetchType.LAZY)
    private List<Season> seasons;
}
```

### `Season.java`
```java
@Entity
@Table(name = "seasons")
public class Season extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "league_id", nullable = false)
    private League league;

    @Column(nullable = false)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SeasonStatus status = SeasonStatus.UPCOMING;

    @Column(nullable = false)
    private LocalDate startDate;

    private LocalDate endDate;

    private Instant leagueLockTime;   // set when first match is created
}
```

---

## Enums

### `LeagueStatus.java`
```java
public enum LeagueStatus { ACTIVE, INACTIVE }
```

### `SeasonStatus.java`
```java
public enum SeasonStatus {
    UPCOMING,      // predictions open for league-level
    IN_PROGRESS,   // matches being played; match predictions open per match
    COMPLETED,     // all matches done; admin verifies before closing
    CLOSED         // immutable; no changes allowed
}
```

---

## Repositories

### `LeagueRepository.java`
```java
public interface LeagueRepository extends JpaRepository<League, UUID> {
    boolean existsByNameAndIsDeletedFalse(String name);
    Optional<League> findByIdAndIsDeletedFalse(UUID id);
    Page<League> findAllByIsDeletedFalse(Pageable pageable);
    // search by name or sport
    @Query("SELECT l FROM League l WHERE l.isDeleted = false AND " +
           "(LOWER(l.name) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           " LOWER(l.sport) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<League> searchLeagues(@Param("search") String search, Pageable pageable);
}
```

### `SeasonRepository.java`
```java
public interface SeasonRepository extends JpaRepository<Season, UUID> {
    Optional<Season> findByIdAndIsDeletedFalse(UUID id);
    Page<Season> findAllByLeagueIdAndIsDeletedFalse(UUID leagueId, Pageable pageable);
    Page<Season> findAllByIsDeletedFalse(Pageable pageable);
    // for scheduler: find seasons whose league_lock_time is in the past but predictions not yet locked
    List<Season> findByStatusAndLeagueLockTimeBefore(SeasonStatus status, Instant time);
}
```

---

## Services

### `LeagueService.java` (Interface)
```java
public interface LeagueService {
    LeagueResponse createLeague(CreateLeagueRequest request);
    LeagueResponse getLeagueById(UUID id);
    PagedResponse<LeagueResponse> getAllLeagues(Pageable pageable, String search);
    LeagueResponse updateLeague(UUID id, UpdateLeagueRequest request);
    void deleteLeague(UUID id);
}
```

### `SeasonService.java` (Interface)
```java
public interface SeasonService {
    SeasonResponse createSeason(UUID leagueId, CreateSeasonRequest request);
    SeasonResponse getSeasonById(UUID id);
    PagedResponse<SeasonResponse> getSeasonsByLeague(UUID leagueId, Pageable pageable);
    SeasonResponse updateSeason(UUID id, UpdateSeasonRequest request);
    SeasonResponse transitionStatus(UUID id, SeasonStatus newStatus);
    void deleteSeason(UUID id);
    void assertNotClosed(UUID seasonId);  // throws BusinessException if CLOSED
}
```

### `SeasonServiceImpl.java` — Key Logic
```
transitionStatus():
  UPCOMING → IN_PROGRESS: allowed
  IN_PROGRESS → COMPLETED: allowed
  COMPLETED → CLOSED: allowed (irreversible)
  Any → UPCOMING: not allowed
  CLOSED → anything: not allowed
  Throws BusinessException for invalid transitions

assertNotClosed():
  Called before any write on a season-scoped resource
  If season.status == CLOSED → throw BusinessException(403)
```

---

## Controllers

### `LeagueController.java`
```
GET    /api/v1/leagues                      → getAllLeagues(page, size, sortBy, sortDir, search)
POST   /api/v1/leagues                      → createLeague [ADMIN]
GET    /api/v1/leagues/{id}                 → getLeagueById
PUT    /api/v1/leagues/{id}                 → updateLeague [ADMIN]
DELETE /api/v1/leagues/{id}                 → deleteLeague [ADMIN]
```

### `SeasonController.java`
```
GET    /api/v1/leagues/{leagueId}/seasons   → getSeasonsByLeague(page, size, sortBy, sortDir)
POST   /api/v1/leagues/{leagueId}/seasons   → createSeason [ADMIN]
GET    /api/v1/seasons/{id}                 → getSeasonById
PUT    /api/v1/seasons/{id}                 → updateSeason [ADMIN] (blocked if CLOSED)
PATCH  /api/v1/seasons/{id}/status          → transitionStatus [ADMIN]
DELETE /api/v1/seasons/{id}                 → deleteSeason [ADMIN] (blocked if CLOSED)
```

---

## DTOs

### Request DTOs

**`CreateLeagueRequest`**
```json
{
  "name": "IPL",
  "description": "Indian Premier League",
  "sport": "CRICKET"
}
```
Validation: `name` @NotBlank, `sport` @NotBlank

**`UpdateLeagueRequest`**
```json
{
  "description": "Updated description",
  "sport": "CRICKET"
}
```

**`CreateSeasonRequest`**
```json
{
  "name": "IPL 2024",
  "description": "17th edition",
  "startDate": "2024-03-22",
  "endDate": "2024-05-26"
}
```
Validation: `name` @NotBlank, `startDate` @NotNull, endDate >= startDate

**`UpdateSeasonRequest`**
```json
{
  "name": "IPL 2024",
  "description": "Updated description",
  "endDate": "2024-05-30"
}
```

**`SeasonStatusRequest`**
```json
{
  "status": "IN_PROGRESS"
}
```
Validation: `status` @NotNull, must be a valid SeasonStatus

### Response DTOs

**`LeagueResponse`**
```json
{
  "id": "uuid",
  "name": "IPL",
  "description": "Indian Premier League",
  "sport": "CRICKET",
  "status": "ACTIVE",
  "createdAt": "2026-05-23T10:00:00Z",
  "createdBy": "admin"
}
```

**`SeasonResponse`**
```json
{
  "id": "uuid",
  "leagueId": "uuid",
  "leagueName": "IPL",
  "name": "IPL 2024",
  "description": "17th edition",
  "status": "UPCOMING",
  "startDate": "2024-03-22",
  "endDate": "2024-05-26",
  "leagueLockTime": null,
  "createdAt": "2026-05-23T10:00:00Z",
  "createdBy": "admin"
}
```

---

## Tests

### Unit Tests: `LeagueServiceTest.java`
- [ ] Create league — success
- [ ] Create league — duplicate name → 409
- [ ] Delete league — sets `is_deleted = true`
- [ ] Search leagues — returns filtered results

### Unit Tests: `SeasonServiceTest.java`
- [ ] Create season — success
- [ ] Update season — blocked when CLOSED → BusinessException
- [ ] Delete season — blocked when CLOSED → BusinessException
- [ ] Status transition: UPCOMING → IN_PROGRESS → COMPLETED → CLOSED (valid)
- [ ] Status transition: CLOSED → anything → BusinessException
- [ ] Status transition: invalid path → BusinessException

### Controller Tests: `LeagueControllerTest.java`
- [ ] POST `/leagues` as USER → 403
- [ ] POST `/leagues` as ADMIN → 201
- [ ] POST `/leagues` duplicate name → 409
- [ ] GET `/leagues` with search param → 200 filtered list

### Controller Tests: `SeasonControllerTest.java`
- [ ] PATCH `/seasons/{id}/status` with invalid transition → 400
- [ ] PUT `/seasons/{id}` on CLOSED season → 403
- [ ] GET `/leagues/{id}/seasons` paginated → 200

---

## Acceptance Criteria

- [ ] `POST /leagues` creates league; duplicate name returns 409
- [ ] `POST /leagues/{id}/seasons` creates season under a league
- [ ] `PATCH /seasons/{id}/status` transitions correctly; CLOSED is irreversible
- [ ] Any write to a CLOSED season returns 403
- [ ] `GET /leagues` supports `page`, `size`, `sortBy`, `sortDir`, `search`
- [ ] ADMIN-only routes return 403 for USER role
- [ ] All responses wrapped in `ApiResponse<T>`
- [ ] Audit fields auto-populated on create and update
- [ ] `league_lock_time` is null at season creation (set later by Match creation)
