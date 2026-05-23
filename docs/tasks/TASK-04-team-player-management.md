# TASK-04 — Team & Player Management
**Status:** ⬜ Not Started  
**Sprint:** 2  
**Depends On:** TASK-01, TASK-02, TASK-03  
**Blocks:** TASK-05 (Match Management), TASK-06, TASK-07

---

## Overview

Implement the master team registry and player management. Teams exist independently of any season — the same "Mumbai Indians" entity participates in multiple seasons without duplication. Season participation is managed separately via the `season_teams` junction table. Players belong to teams and are the pool from which "player of the match" predictions are made.

---

## User Stories Covered

| Story | Description |
|-------|-------------|
| US-3.1 | Admin creates a team |
| US-3.2 | Admin manages players (add, update) within a team |
| US-3.3 | Admin assigns teams to a season |
| US-3.4 | Any authenticated user views teams and players |

---

## Business Rules Applied

- **BR-05** — Teams are independent of seasons ("Teams are independent of League season — Each team could play many leagues of the same name")
- **BR-07** — Soft delete everywhere; full audit trail
- Requirement: "Each team consists of n number of players"
- Requirement: "Inactive players excluded from prediction options" (is_active = false)
- Requirement: "Normalization to the best" — `season_teams` is the participation fact table
- Decision D-02: "Same team entity reused across seasons; `season_teams` is the participation fact table"

---

## Database Changes

### Migration: `V3__teams_players.sql`

```sql
-- ─── Teams ───────────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS teams (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    name        VARCHAR(100) NOT NULL,
    short_name  VARCHAR(10)  NOT NULL,
    logo_url    TEXT,
    is_deleted  BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by  VARCHAR(255),
    updated_at  TIMESTAMPTZ,
    updated_by  VARCHAR(255),
    version     BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT uq_teams_name UNIQUE (name)
);

CREATE INDEX IF NOT EXISTS idx_teams_name
    ON teams (name) WHERE is_deleted = FALSE;

-- ─── Players ─────────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS players (
    id            UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    team_id       UUID         NOT NULL REFERENCES teams(id),
    name          VARCHAR(150) NOT NULL,
    jersey_number INT,
    player_role   VARCHAR(30),
    avatar_url    TEXT,
    is_active     BOOLEAN      NOT NULL DEFAULT TRUE,
    is_deleted    BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by    VARCHAR(255),
    updated_at    TIMESTAMPTZ,
    updated_by    VARCHAR(255),
    version       BIGINT       NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_players_team_id
    ON players (team_id) WHERE is_deleted = FALSE;
CREATE INDEX IF NOT EXISTS idx_players_active
    ON players (team_id, is_active) WHERE is_deleted = FALSE;

-- ─── Season Teams ─────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS season_teams (
    id          UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    season_id   UUID        NOT NULL REFERENCES seasons(id),
    team_id     UUID        NOT NULL REFERENCES teams(id),
    is_deleted  BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by  VARCHAR(255),
    updated_at  TIMESTAMPTZ,
    updated_by  VARCHAR(255),
    version     BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT uq_season_team UNIQUE (season_id, team_id)
);

CREATE INDEX IF NOT EXISTS idx_season_teams_season_id
    ON season_teams (season_id) WHERE is_deleted = FALSE;
CREATE INDEX IF NOT EXISTS idx_season_teams_team_id
    ON season_teams (team_id) WHERE is_deleted = FALSE;
```

---

## Entities

### `Team.java`
```java
@Entity
@Table(name = "teams")
public class Team extends BaseEntity {
    @Column(nullable = false, unique = true)
    private String name;

    @Column(name = "short_name", nullable = false, length = 10)
    private String shortName;

    @Column(name = "logo_url", columnDefinition = "TEXT")
    private String logoUrl;

    @OneToMany(mappedBy = "team", fetch = FetchType.LAZY)
    private List<Player> players;
}
```

### `Player.java`
```java
@Entity
@Table(name = "players")
public class Player extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;

    @Column(nullable = false)
    private String name;

    @Column(name = "jersey_number")
    private Integer jerseyNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "player_role")
    private PlayerRole playerRole;

    @Column(name = "avatar_url", columnDefinition = "TEXT")
    private String avatarUrl;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;
}
```

### `SeasonTeam.java`
```java
@Entity
@Table(name = "season_teams")
public class SeasonTeam extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "season_id", nullable = false)
    private Season season;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;
}
```

---

## Enums

### `PlayerRole.java`
```java
public enum PlayerRole {
    BATSMAN,
    BOWLER,
    ALL_ROUNDER,
    WICKET_KEEPER
}
```

---

## Repositories

### `TeamRepository.java`
```java
public interface TeamRepository extends JpaRepository<Team, UUID> {
    boolean existsByNameAndIsDeletedFalse(String name);
    Optional<Team> findByIdAndIsDeletedFalse(UUID id);
    Page<Team> findAllByIsDeletedFalse(Pageable pageable);
    @Query("SELECT t FROM Team t WHERE t.isDeleted = false AND " +
           "(LOWER(t.name) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           " LOWER(t.shortName) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Team> searchTeams(@Param("search") String search, Pageable pageable);
}
```

### `PlayerRepository.java`
```java
public interface PlayerRepository extends JpaRepository<Player, UUID> {
    Optional<Player> findByIdAndIsDeletedFalse(UUID id);
    Page<Player> findAllByTeamIdAndIsDeletedFalse(UUID teamId, Pageable pageable);
    List<Player> findAllByTeamIdAndIsActiveTrueAndIsDeletedFalse(UUID teamId);
    // active players from teams participating in a season (for prediction dropdowns)
    @Query("SELECT p FROM Player p JOIN p.team t JOIN SeasonTeam st ON st.team = t " +
           "WHERE st.season.id = :seasonId AND p.isActive = true AND p.isDeleted = false " +
           "AND t.isDeleted = false AND st.isDeleted = false")
    List<Player> findActivePlayersBySeasonId(@Param("seasonId") UUID seasonId);
}
```

### `SeasonTeamRepository.java`
```java
public interface SeasonTeamRepository extends JpaRepository<SeasonTeam, UUID> {
    boolean existsBySeasonIdAndTeamIdAndIsDeletedFalse(UUID seasonId, UUID teamId);
    Optional<SeasonTeam> findBySeasonIdAndTeamIdAndIsDeletedFalse(UUID seasonId, UUID teamId);
    List<SeasonTeam> findAllBySeasonIdAndIsDeletedFalse(UUID seasonId);
    List<UUID> findTeamIdsBySeasonIdAndIsDeletedFalse(UUID seasonId);
}
```

---

## Services

### `TeamService.java` (Interface)
```java
public interface TeamService {
    TeamResponse createTeam(CreateTeamRequest request);
    TeamResponse getTeamById(UUID id);
    PagedResponse<TeamResponse> getAllTeams(Pageable pageable, String search);
    TeamResponse updateTeam(UUID id, UpdateTeamRequest request);
    void deleteTeam(UUID id);
}
```

### `PlayerService.java` (Interface)
```java
public interface PlayerService {
    PlayerResponse addPlayer(UUID teamId, CreatePlayerRequest request);
    PlayerResponse getPlayerById(UUID id);
    PagedResponse<PlayerResponse> getPlayersByTeam(UUID teamId, Pageable pageable);
    PlayerResponse updatePlayer(UUID id, UpdatePlayerRequest request);
    void deletePlayer(UUID id);
    List<PlayerResponse> getActivePlayersBySeason(UUID seasonId);
}
```

### `SeasonTeamService.java` (Interface)
```java
public interface SeasonTeamService {
    void assignTeamToSeason(UUID seasonId, UUID teamId);
    void removeTeamFromSeason(UUID seasonId, UUID teamId);
    List<TeamResponse> getTeamsInSeason(UUID seasonId);
    void assertTeamInSeason(UUID seasonId, UUID teamId);  // throws BusinessException if not
}
```

### Key Business Logic
```
SeasonTeamServiceImpl.assignTeamToSeason():
  1. Assert season is not CLOSED
  2. Assert team exists and not deleted
  3. Assert (seasonId, teamId) not already assigned → 409 if duplicate
  4. Insert SeasonTeam row

SeasonTeamServiceImpl.assertTeamInSeason():
  Called by MatchService before creating a match
  Throws BusinessException if team is not in the season

PlayerServiceImpl.deletePlayer():
  Soft delete only (is_deleted = true)
  Inactive players stay in DB for historical predictions
```

---

## Controllers

### `TeamController.java`
```
GET    /api/v1/teams                         → getAllTeams(page, size, sortBy, sortDir, search)
POST   /api/v1/teams                         → createTeam [ADMIN]
GET    /api/v1/teams/{id}                    → getTeamById
PUT    /api/v1/teams/{id}                    → updateTeam [ADMIN]
DELETE /api/v1/teams/{id}                    → deleteTeam [ADMIN]
GET    /api/v1/teams/{id}/players            → getPlayersByTeam(page, size, sortBy, sortDir)
POST   /api/v1/teams/{id}/players            → addPlayer [ADMIN]
GET    /api/v1/players/{id}                  → getPlayerById
PUT    /api/v1/players/{id}                  → updatePlayer [ADMIN]
DELETE /api/v1/players/{id}                  → deletePlayer [ADMIN]
```

### `SeasonTeamController.java`
```
GET    /api/v1/seasons/{seasonId}/teams             → getTeamsInSeason
POST   /api/v1/seasons/{seasonId}/teams/{teamId}    → assignTeamToSeason [ADMIN]
DELETE /api/v1/seasons/{seasonId}/teams/{teamId}    → removeTeamFromSeason [ADMIN]
GET    /api/v1/seasons/{seasonId}/players           → getActivePlayersBySeason
```

---

## DTOs

### Request DTOs

**`CreateTeamRequest`**
```json
{
  "name": "Mumbai Indians",
  "shortName": "MI",
  "logoUrl": "https://example.com/mi.png"
}
```
Validation: `name` @NotBlank, `shortName` @NotBlank @Size(max=10)

**`UpdateTeamRequest`**
```json
{
  "shortName": "MI",
  "logoUrl": "https://example.com/mi-new.png"
}
```

**`CreatePlayerRequest`**
```json
{
  "name": "Rohit Sharma",
  "jerseyNumber": 45,
  "playerRole": "BATSMAN",
  "avatarUrl": "https://example.com/rohit.jpg"
}
```
Validation: `name` @NotBlank, `playerRole` valid enum value

**`UpdatePlayerRequest`**
```json
{
  "jerseyNumber": 45,
  "playerRole": "BATSMAN",
  "avatarUrl": "https://example.com/rohit.jpg",
  "isActive": true
}
```

### Response DTOs

**`TeamResponse`**
```json
{
  "id": "uuid",
  "name": "Mumbai Indians",
  "shortName": "MI",
  "logoUrl": "https://example.com/mi.png",
  "playerCount": 15,
  "createdAt": "2026-05-23T10:00:00Z"
}
```

**`PlayerResponse`**
```json
{
  "id": "uuid",
  "teamId": "uuid",
  "teamName": "Mumbai Indians",
  "name": "Rohit Sharma",
  "jerseyNumber": 45,
  "playerRole": "BATSMAN",
  "avatarUrl": "https://example.com/rohit.jpg",
  "isActive": true,
  "createdAt": "2026-05-23T10:00:00Z"
}
```

**`SeasonTeamResponse`**
```json
{
  "seasonId": "uuid",
  "teamId": "uuid",
  "teamName": "Mumbai Indians",
  "shortName": "MI",
  "logoUrl": "https://example.com/mi.png"
}
```

---

## Tests

### Unit Tests: `TeamServiceTest.java`
- [ ] Create team — success
- [ ] Create team — duplicate name → 409
- [ ] Delete team — soft delete sets `is_deleted = true`
- [ ] Search teams — filters by name or shortName

### Unit Tests: `PlayerServiceTest.java`
- [ ] Add player to team — success
- [ ] Get players by team — excludes deleted players
- [ ] Deactivate player — `is_active = false`

### Unit Tests: `SeasonTeamServiceTest.java`
- [ ] Assign team to season — success
- [ ] Assign team to season — duplicate → 409
- [ ] Assign team to CLOSED season → BusinessException
- [ ] Remove team from season — soft delete
- [ ] `assertTeamInSeason` — team not in season → BusinessException

### Controller Tests
- [ ] `POST /teams` as USER → 403
- [ ] `POST /teams` as ADMIN → 201
- [ ] `POST /teams` duplicate name → 409
- [ ] `POST /seasons/{id}/teams/{teamId}` — assigns team to season
- [ ] `GET /seasons/{id}/players` — returns active players only

---

## Acceptance Criteria

- [ ] `POST /teams` creates team; duplicate name returns 409
- [ ] `POST /teams/{id}/players` adds player to team
- [ ] `GET /seasons/{seasonId}/players` returns only `is_active = true` players
- [ ] `POST /seasons/{seasonId}/teams/{teamId}` assigns team; second call returns 409
- [ ] Write to a CLOSED season returns 403 (leverages `SeasonService.assertNotClosed`)
- [ ] `GET /teams` supports pagination, sort, search
- [ ] All responses use `ApiResponse<T>` or `PagedResponse<T>`
- [ ] Soft-deleted teams/players excluded from all list responses
- [ ] Audit fields auto-populated
