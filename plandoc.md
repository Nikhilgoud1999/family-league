
 Ready to code?                                                                                               

 Here is Claude's plan:                                                                                                                                            
╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌
 Implementation Plan — Family League Backend (TASK-03 to TASK-12)                                                                                                  
                                                           
 Date: 2026-05-23
 Project: /Users/nikhil/Desktop/session/technical/family-league

 ---
 Context

 Sprint 1 (TASK-01 + TASK-02) is fully complete and running. The app boots on port 8080 with Flyway V1 applied (users table). Tasks 03–12 implement the entire
 prediction platform: league/season/team/match management, predictions, result publishing, async scoring, email notifications, and submission prep. All 10
 remaining tasks must be implemented in strict dependency order.

 ---
 Critical Conventions from Existing Code (must be followed exactly)

 ┌───────────────────────────────┬─────────────────────────────────────────────────────────┬─────────────────────────────────────────────────────────────┐
 │             Item              │                      Actual value                       │                   Common mistake to avoid                   │
 ├───────────────────────────────┼─────────────────────────────────────────────────────────┼─────────────────────────────────────────────────────────────┤
 │ Soft-delete field             │ deleted (private boolean, column is_deleted)            │ Don't use isDeleted in repo method names — use DeletedFalse │
 ├───────────────────────────────┼─────────────────────────────────────────────────────────┼─────────────────────────────────────────────────────────────┤
 │ Config key for match lock     │ app.prediction.match-lock-hours                         │ Not app.match.lock-hours                                    │
 ├───────────────────────────────┼─────────────────────────────────────────────────────────┼─────────────────────────────────────────────────────────────┤
 │ Config key for league lock    │ app.prediction.league-lock-hours                        │ Not app.league.lock-hours                                   │
 ├───────────────────────────────┼─────────────────────────────────────────────────────────┼─────────────────────────────────────────────────────────────┤
 │ Validation error HTTP status  │ 422 UNPROCESSABLE_ENTITY                                │ Not 400 (see GlobalExceptionHandler)                        │
 ├───────────────────────────────┼─────────────────────────────────────────────────────────┼─────────────────────────────────────────────────────────────┤
 │ BusinessException HTTP status │ Carried inside exception (ex.getStatus())               │ Pass HttpStatus into constructor                            │
 ├───────────────────────────────┼─────────────────────────────────────────────────────────┼─────────────────────────────────────────────────────────────┤
 │ ApiResponse pattern           │ ApiResponse.ok("msg", data) or ApiResponse.error("msg") │ Always wrap all responses                                   │
 ├───────────────────────────────┼─────────────────────────────────────────────────────────┼─────────────────────────────────────────────────────────────┤
 │ PagedResponse factory         │ PagedResponse.of(page)                                  │ Don't construct manually                                    │
 ├───────────────────────────────┼─────────────────────────────────────────────────────────┼─────────────────────────────────────────────────────────────┤
 │ Lombok on services            │ @RequiredArgsConstructor + @Slf4j                       │ No @Autowired                                               │
 ├───────────────────────────────┼─────────────────────────────────────────────────────────┼─────────────────────────────────────────────────────────────┤
 │ Test pattern                  │ @ExtendWith(MockitoExtension.class) for units           │ No full context in service tests                            │
 ├───────────────────────────────┼─────────────────────────────────────────────────────────┼─────────────────────────────────────────────────────────────┤
 │ JPA DDL                       │ validate — app fails if tables missing                  │ Every entity needs a Flyway migration first                 │
 └───────────────────────────────┴─────────────────────────────────────────────────────────┴─────────────────────────────────────────────────────────────┘

 ---
 Pre-Implementation Fix Required (Before TASK-03)

 Add DataIntegrityViolationException handler to GlobalExceptionHandler.java — DB triggers raise SQL exceptions that Spring wraps in this. Without it, trigger
 violations return 500 instead of 409.

 File: src/main/java/com/familyleague/exception/GlobalExceptionHandler.java

 Add after the BusinessException handler:
 @ExceptionHandler(org.springframework.dao.DataIntegrityViolationException.class)
 public ResponseEntity<ApiResponse<Void>> handleDataIntegrity(
         org.springframework.dao.DataIntegrityViolationException ex) {
     log.warn("Data integrity violation: {}", ex.getMostSpecificCause().getMessage());
     String msg = ex.getMostSpecificCause().getMessage();
     if (msg != null && msg.contains("Prediction window is closed")) {
         return ResponseEntity.status(HttpStatus.CONFLICT)
                 .body(ApiResponse.error("Prediction window is closed"));
     }
     return ResponseEntity.status(HttpStatus.CONFLICT)
             .body(ApiResponse.error("Data integrity violation"));
 }

 Also add scheduler config keys to application.yml under app::
   scheduler:
     match-reminder-cron: ${MATCH_REMINDER_CRON:0 */30 * * * *}
     league-lock-cron: ${LEAGUE_LOCK_CRON:0 0 * * * *}
     match-reminder-lead-hours: ${MATCH_REMINDER_LEAD_HOURS:2}
   email:
     bulk-batch-size: ${BULK_EMAIL_BATCH_SIZE:50}

 ---
 Implementation Order

 Pre-fix (GlobalExceptionHandler + application.yml)
   └─► TASK-03 (League + Season)
         └─► TASK-04 (Team + Player + SeasonTeam)
               └─► TASK-05 (Match)
                     ├─► TASK-06 (Match Predictions)
                     └─► TASK-07 (League Predictions)
                           └─► TASK-08 (Results + Scoring + Leaderboard)
                                 └─► TASK-09 (Email + Scheduling)
                                       └─► TASK-10 (Admin Bulk Communication)
                                             └─► TASK-11 (Hardening)
                                                   └─► TASK-12 (Submission)

 ---
 TASK-03: League & Season Management

 Migration file: src/main/resources/db/migration/V2__leagues_seasons.sql
 Tables: leagues, seasons (with all audit columns + indexes from spec)

 New files to create:

 ┌──────────────────────────┬───────────────┐
 │           File           │    Package    │
 ├──────────────────────────┼───────────────┤
 │ League.java              │ entity/       │
 ├──────────────────────────┼───────────────┤
 │ Season.java              │ entity/       │
 ├──────────────────────────┼───────────────┤
 │ LeagueStatus.java        │ enums/        │
 ├──────────────────────────┼───────────────┤
 │ SeasonStatus.java        │ enums/        │
 ├──────────────────────────┼───────────────┤
 │ LeagueRepository.java    │ repository/   │
 ├──────────────────────────┼───────────────┤
 │ SeasonRepository.java    │ repository/   │
 ├──────────────────────────┼───────────────┤
 │ LeagueService.java       │ service/      │
 ├──────────────────────────┼───────────────┤
 │ LeagueServiceImpl.java   │ service/impl/ │
 ├──────────────────────────┼───────────────┤
 │ SeasonService.java       │ service/      │
 ├──────────────────────────┼───────────────┤
 │ SeasonServiceImpl.java   │ service/impl/ │
 ├──────────────────────────┼───────────────┤
 │ LeagueController.java    │ controller/   │
 ├──────────────────────────┼───────────────┤
 │ SeasonController.java    │ controller/   │
 ├──────────────────────────┼───────────────┤
 │ CreateLeagueRequest.java │ dto/request/  │
 ├──────────────────────────┼───────────────┤
 │ UpdateLeagueRequest.java │ dto/request/  │
 ├──────────────────────────┼───────────────┤
 │ CreateSeasonRequest.java │ dto/request/  │
 ├──────────────────────────┼───────────────┤
 │ UpdateSeasonRequest.java │ dto/request/  │
 ├──────────────────────────┼───────────────┤
 │ SeasonStatusRequest.java │ dto/request/  │
 ├──────────────────────────┼───────────────┤
 │ LeagueResponse.java      │ dto/response/ │
 ├──────────────────────────┼───────────────┤
 │ SeasonResponse.java      │ dto/response/ │
 ├──────────────────────────┼───────────────┤
 │ LeagueServiceTest.java   │ test/service/ │
 ├──────────────────────────┼───────────────┤
 │ SeasonServiceTest.java   │ test/service/ │
 └──────────────────────────┴───────────────┘

 Key implementation notes:
 - Season.leagueLockTime starts null — set by MatchService when first match is created
 - SeasonService.assertNotClosed(UUID seasonId) — called by every subsequent write operation; throws BusinessException(HttpStatus.FORBIDDEN, "Season is closed")
 - Status transition guard in SeasonServiceImpl.transitionStatus(): only allow UPCOMING→IN_PROGRESS, IN_PROGRESS→COMPLETED, COMPLETED→CLOSED; any other →
 BusinessException(HttpStatus.BAD_REQUEST, "Invalid status transition")
 - league_lock_time null at season creation (NOT set here — set in TASK-05 MatchService)
 - Repository method naming follows DeletedFalse pattern (BaseEntity field is deleted)
 - searchLeagues uses @Query with LOWER(CONCAT('%',:search,'%')) pattern (see UserRepository)
 - SecurityConfig update required: add league/season route rules

 ---
 TASK-04: Team, Player & Season-Team Management

 Migration file: src/main/resources/db/migration/V3__teams_players.sql
 Tables: teams, players, season_teams (with UNIQUE constraint on season_teams)

 New files to create:

 ┌────────────────────────────┬───────────────┐
 │            File            │    Package    │
 ├────────────────────────────┼───────────────┤
 │ Team.java                  │ entity/       │
 ├────────────────────────────┼───────────────┤
 │ Player.java                │ entity/       │
 ├────────────────────────────┼───────────────┤
 │ SeasonTeam.java            │ entity/       │
 ├────────────────────────────┼───────────────┤
 │ PlayerRole.java            │ enums/        │
 ├────────────────────────────┼───────────────┤
 │ TeamRepository.java        │ repository/   │
 ├────────────────────────────┼───────────────┤
 │ PlayerRepository.java      │ repository/   │
 ├────────────────────────────┼───────────────┤
 │ SeasonTeamRepository.java  │ repository/   │
 ├────────────────────────────┼───────────────┤
 │ TeamService.java           │ service/      │
 ├────────────────────────────┼───────────────┤
 │ TeamServiceImpl.java       │ service/impl/ │
 ├────────────────────────────┼───────────────┤
 │ PlayerService.java         │ service/      │
 ├────────────────────────────┼───────────────┤
 │ PlayerServiceImpl.java     │ service/impl/ │
 ├────────────────────────────┼───────────────┤
 │ SeasonTeamService.java     │ service/      │
 ├────────────────────────────┼───────────────┤
 │ SeasonTeamServiceImpl.java │ service/impl/ │
 ├────────────────────────────┼───────────────┤
 │ TeamController.java        │ controller/   │
 ├────────────────────────────┼───────────────┤
 │ SeasonTeamController.java  │ controller/   │
 ├────────────────────────────┼───────────────┤
 │ CreateTeamRequest.java     │ dto/request/  │
 ├────────────────────────────┼───────────────┤
 │ UpdateTeamRequest.java     │ dto/request/  │
 ├────────────────────────────┼───────────────┤
 │ CreatePlayerRequest.java   │ dto/request/  │
 ├────────────────────────────┼───────────────┤
 │ UpdatePlayerRequest.java   │ dto/request/  │
 ├────────────────────────────┼───────────────┤
 │ TeamResponse.java          │ dto/response/ │
 ├────────────────────────────┼───────────────┤
 │ PlayerResponse.java        │ dto/response/ │
 ├────────────────────────────┼───────────────┤
 │ TeamServiceTest.java       │ test/service/ │
 ├────────────────────────────┼───────────────┤
 │ PlayerServiceTest.java     │ test/service/ │
 ├────────────────────────────┼───────────────┤
 │ SeasonTeamServiceTest.java │ test/service/ │
 └────────────────────────────┴───────────────┘

 Key implementation notes:
 - SeasonTeamService.assertTeamInSeason(seasonId, teamId) — called by MatchService; throws BusinessException(BAD_REQUEST, "Team is not assigned to this season")
 - PlayerRepository.findActivePlayersBySeasonId() — joins through season_teams to return only active, non-deleted players in a season
 - SeasonTeamServiceImpl.assignTeamToSeason(): (1) assertNotClosed, (2) assert team exists, (3) check unique constraint → 409 if duplicate
 - Player soft-delete: only sets deleted=true; inactive players stay for historical prediction references
 - TeamController handles player sub-resource under /api/v1/teams/{id}/players
 - SecurityConfig update: add team/player route rules

 ---
 TASK-05: Match Management

 Migration file: src/main/resources/db/migration/V4__matches.sql
 Tables: matches with CHECK constraints: home_team_id <> away_team_id, UNIQUE (season_id, match_number)

 New files to create:

 ┌─────────────────────────┬───────────────┐
 │          File           │    Package    │
 ├─────────────────────────┼───────────────┤
 │ Match.java              │ entity/       │
 ├─────────────────────────┼───────────────┤
 │ MatchStatus.java        │ enums/        │
 ├─────────────────────────┼───────────────┤
 │ MatchRepository.java    │ repository/   │
 ├─────────────────────────┼───────────────┤
 │ MatchService.java       │ service/      │
 ├─────────────────────────┼───────────────┤
 │ MatchServiceImpl.java   │ service/impl/ │
 ├─────────────────────────┼───────────────┤
 │ MatchController.java    │ controller/   │
 ├─────────────────────────┼───────────────┤
 │ CreateMatchRequest.java │ dto/request/  │
 ├─────────────────────────┼───────────────┤
 │ UpdateMatchRequest.java │ dto/request/  │
 ├─────────────────────────┼───────────────┤
 │ MatchStatusRequest.java │ dto/request/  │
 ├─────────────────────────┼───────────────┤
 │ MatchResponse.java      │ dto/response/ │
 ├─────────────────────────┼───────────────┤
 │ MatchServiceTest.java   │ test/service/ │
 └─────────────────────────┴───────────────┘

 Key implementation notes:
 - Config injection: @Value("${app.prediction.match-lock-hours:1}") int matchLockHours and @Value("${app.prediction.league-lock-hours:4}") int leagueLockHours
 - createMatch() step 7: if !matchRepository.existsBySeasonIdAndDeletedFalse(seasonId) before save → set season.leagueLockTime = startTime.minus(leagueLockHours,
 HOURS) and save season
 - MatchResponse.isPredictionOpen computed at response build time: match.getLockTime().isAfter(Instant.now())
 - MatchRepository.findMatchesAboutToLock(now, threshold) — used by scheduler in TASK-09
 - MatchRepository.findFirstBySeasonIdAndDeletedFalseOrderByStartTimeAsc() — used when recalculating league_lock_time after update/delete
 - Status transition guard: SCHEDULED→LIVE✓, SCHEDULED→CANCELLED✓, LIVE→COMPLETED✓, LIVE→CANCELLED✓, all others throw BusinessException
 - SecurityConfig update: add match route rules

 ---
 TASK-06: Match Predictions

 Migration file: src/main/resources/db/migration/V5__predictions.sql
 Tables: match_predictions + DB trigger trg_match_prediction_lock + function prevent_locked_match_prediction()

 New files to create:

 ┌─────────────────────────────────┬───────────────┐
 │              File               │    Package    │
 ├─────────────────────────────────┼───────────────┤
 │ MatchPrediction.java            │ entity/       │
 ├─────────────────────────────────┼───────────────┤
 │ MatchPredictionRepository.java  │ repository/   │
 ├─────────────────────────────────┼───────────────┤
 │ MatchPredictionService.java     │ service/      │
 ├─────────────────────────────────┼───────────────┤
 │ MatchPredictionServiceImpl.java │ service/impl/ │
 ├─────────────────────────────────┼───────────────┤
 │ MatchPredictionController.java  │ controller/   │
 ├─────────────────────────────────┼───────────────┤
 │ MatchPredictionRequest.java     │ dto/request/  │
 ├─────────────────────────────────┼───────────────┤
 │ MatchPredictionResponse.java    │ dto/response/ │
 ├─────────────────────────────────┼───────────────┤
 │ PredictionCorrectnessDto.java   │ dto/response/ │
 ├─────────────────────────────────┼───────────────┤
 │ MatchPredictionServiceTest.java │ test/service/ │
 └─────────────────────────────────┴───────────────┘

 Key implementation notes:
 - Application-layer lock check before DB trigger (gives a cleaner error message): if (match.getLockTime().isBefore(Instant.now())) throw new
 BusinessException(HttpStatus.CONFLICT, "Prediction window is closed")
 - All three prediction fields are nullable — partial prediction allowed
 - getAllPredictions() — check match.getLockTime().isAfter(Instant.now()) → throw BusinessException(HttpStatus.FORBIDDEN, "Predictions not visible until window
 closes")
 - Correctness flags set to null if no MatchResult yet; populated from MatchResult when available
 - findUsersWithNoPredictionForMatch() — @Query for use by email scheduler in TASK-09
 - SecurityConfig update: prediction routes accessible to USER role (not just any authenticated)

 ---
 TASK-07: League Predictions

 Migration file: Append to V5__predictions.sql
 Tables: league_predictions + DB trigger trg_league_prediction_lock + function prevent_locked_league_prediction()

 New files to create:

 ┌───────────────────────────────────┬───────────────┐
 │               File                │    Package    │
 ├───────────────────────────────────┼───────────────┤
 │ LeaguePrediction.java             │ entity/       │
 ├───────────────────────────────────┼───────────────┤
 │ LeaguePredictionRepository.java   │ repository/   │
 ├───────────────────────────────────┼───────────────┤
 │ LeaguePredictionService.java      │ service/      │
 ├───────────────────────────────────┼───────────────┤
 │ LeaguePredictionServiceImpl.java  │ service/impl/ │
 ├───────────────────────────────────┼───────────────┤
 │ LeaguePredictionController.java   │ controller/   │
 ├───────────────────────────────────┼───────────────┤
 │ LeaguePredictionRequest.java      │ dto/request/  │
 ├───────────────────────────────────┼───────────────┤
 │ LeaguePredictionItemRequest.java  │ dto/request/  │
 ├───────────────────────────────────┼───────────────┤
 │ LeaguePredictionResponse.java     │ dto/response/ │
 ├───────────────────────────────────┼───────────────┤
 │ UserLeaguePredictionResponse.java │ dto/response/ │
 ├───────────────────────────────────┼───────────────┤
 │ LeaguePredictionServiceTest.java  │ test/service/ │
 └───────────────────────────────────┴───────────────┘

 Key implementation notes:
 - submitPredictions() validates: all teamIds in season, positions contiguous 1..N (where N = total teams in season), no duplicates — throws 400 for each
 - updatePredictions() atomically replaces: soft-delete all existing rows for user+season then re-insert in same transaction (@Transactional)
 - Application-layer league lock check: if (season.getLeagueLockTime() == null || season.getLeagueLockTime().isBefore(Instant.now())) → 409
 - Handle null league_lock_time (first match not created yet): predictions are open if null
 - getAllPredictions() groups results by user in service layer (no extra DB query needed — loop over flat list)

 ---
 TASK-08: Results, Scoring & Leaderboard

 Migration file: src/main/resources/db/migration/V6__results_scores.sql
 Tables: match_results, prediction_scores (no is_deleted), user_season_scores

 New files to create:

 ┌────────────────────────────────┬──────────────────────────────────────┐
 │              File              │               Package                │
 ├────────────────────────────────┼──────────────────────────────────────┤
 │ MatchResult.java               │ entity/                              │
 ├────────────────────────────────┼──────────────────────────────────────┤
 │ PredictionScore.java           │ entity/ (does NOT extend BaseEntity) │
 ├────────────────────────────────┼──────────────────────────────────────┤
 │ UserSeasonScore.java           │ entity/                              │
 ├────────────────────────────────┼──────────────────────────────────────┤
 │ PredictionType.java            │ enums/                               │
 ├────────────────────────────────┼──────────────────────────────────────┤
 │ MatchResultRepository.java     │ repository/                          │
 ├────────────────────────────────┼──────────────────────────────────────┤
 │ PredictionScoreRepository.java │ repository/                          │
 ├────────────────────────────────┼──────────────────────────────────────┤
 │ UserSeasonScoreRepository.java │ repository/                          │
 ├────────────────────────────────┼──────────────────────────────────────┤
 │ ResultService.java             │ service/                             │
 ├────────────────────────────────┼──────────────────────────────────────┤
 │ ResultServiceImpl.java         │ service/impl/                        │
 ├────────────────────────────────┼──────────────────────────────────────┤
 │ ScoringService.java            │ service/                             │
 ├────────────────────────────────┼──────────────────────────────────────┤
 │ ScoringServiceImpl.java        │ service/impl/                        │
 ├────────────────────────────────┼──────────────────────────────────────┤
 │ LeaderboardService.java        │ service/                             │
 ├────────────────────────────────┼──────────────────────────────────────┤
 │ LeaderboardServiceImpl.java    │ service/impl/                        │
 ├────────────────────────────────┼──────────────────────────────────────┤
 │ ResultController.java          │ controller/                          │
 ├────────────────────────────────┼──────────────────────────────────────┤
 │ LeaderboardController.java     │ controller/                          │
 ├────────────────────────────────┼──────────────────────────────────────┤
 │ PublishResultRequest.java      │ dto/request/                         │
 ├────────────────────────────────┼──────────────────────────────────────┤
 │ FinalStandingsRequest.java     │ dto/request/                         │
 ├────────────────────────────────┼──────────────────────────────────────┤
 │ FinalStandingItemRequest.java  │ dto/request/                         │
 ├────────────────────────────────┼──────────────────────────────────────┤
 │ MatchResultResponse.java       │ dto/response/                        │
 ├────────────────────────────────┼──────────────────────────────────────┤
 │ LeaderboardEntryResponse.java  │ dto/response/                        │
 ├────────────────────────────────┼──────────────────────────────────────┤
 │ PersonalScoreResponse.java     │ dto/response/                        │
 ├────────────────────────────────┼──────────────────────────────────────┤
 │ ScoreBreakdownDto.java         │ dto/response/                        │
 ├────────────────────────────────┼──────────────────────────────────────┤
 │ ResultServiceTest.java         │ test/service/                        │
 ├────────────────────────────────┼──────────────────────────────────────┤
 │ ScoringServiceTest.java        │ test/service/                        │
 ├────────────────────────────────┼──────────────────────────────────────┤
 │ LeaderboardServiceTest.java    │ test/service/                        │
 └────────────────────────────────┴──────────────────────────────────────┘

 Key implementation notes:
 - PredictionScore does NOT extend BaseEntity — it's immutable, no is_deleted, no audit fields
 - ScoringService and LeaderboardService methods annotated @Async — requires @EnableAsync in a config class
 - Async requires a separate config: add AsyncConfig.java with @EnableAsync and a ThreadPoolTaskExecutor bean
 - Tie rule: if (result.isTie() && prediction.getPredictedWinnerTeam() != null) → +1
 - Scoring inserts into prediction_scores only when pointsAwarded > 0
 - Leaderboard upsert: try findByUserIdAndSeasonId → if found update, else create new UserSeasonScore
 - Ranking: collect all scores for season, sort descending, assign rank with ties (same rank for same points)
 - League scoring decision: Admin must explicitly submit final standings when closing a season. Add POST /api/v1/seasons/{id}/close endpoint that accepts
 FinalStandingsRequest (list of {teamId, finalPosition}) and transitions season to CLOSED + triggers calculateLeagueScores(). This replaces the plain PATCH
 /seasons/{id}/status for COMPLETED→CLOSED transition.
 - Add DataIntegrityViolationException handler (already done in pre-fix) so DB trigger violations → 409

 ---
 TASK-09: Email Notifications & Scheduling

 Migration file: src/main/resources/db/migration/V7__email_logs.sql
 Tables: email_logs (with all indexes)

 New files to create:

 ┌─────────────────────────────────┬─────────────────┐
 │              File               │     Package     │
 ├─────────────────────────────────┼─────────────────┤
 │ EmailLog.java                   │ entity/         │
 ├─────────────────────────────────┼─────────────────┤
 │ EmailType.java                  │ enums/          │
 ├─────────────────────────────────┼─────────────────┤
 │ EmailStatus.java                │ enums/          │
 ├─────────────────────────────────┼─────────────────┤
 │ EmailLogRepository.java         │ repository/     │
 ├─────────────────────────────────┼─────────────────┤
 │ EmailService.java               │ service/        │
 ├─────────────────────────────────┼─────────────────┤
 │ EmailServiceImpl.java           │ service/impl/   │
 ├─────────────────────────────────┼─────────────────┤
 │ MatchReminderScheduler.java     │ scheduler/      │
 ├─────────────────────────────────┼─────────────────┤
 │ LeagueLockScheduler.java        │ scheduler/      │
 ├─────────────────────────────────┼─────────────────┤
 │ AdminEmailController.java       │ controller/     │
 ├─────────────────────────────────┼─────────────────┤
 │ EmailLogResponse.java           │ dto/response/   │
 ├─────────────────────────────────┼─────────────────┤
 │ EmailServiceTest.java           │ test/service/   │
 ├─────────────────────────────────┼─────────────────┤
 │ MatchReminderSchedulerTest.java │ test/scheduler/ │
 └─────────────────────────────────┴─────────────────┘

 Key implementation notes:
 - Add @EnableScheduling to a config class (reuse AsyncConfig or create SchedulerConfig.java)
 - EmailServiceImpl.sendEmail() flow: create EmailLog (PENDING) → save → try JavaMailSender.send() → update status to SENT/FAILED → save again
 - On failure: log at ERROR level, set errorMessage, never throw (so processing continues)
 - MatchReminderScheduler: uses matchRepository.findMatchesAboutToLock(now, now + leadHours) — only SCHEDULED matches
 - LeagueLockScheduler: seasonRepository.findByStatusInAndLeagueLockTimeBefore(List.of(UPCOMING, IN_PROGRESS), now) — send LEAGUE_LOCKED to all active users
 - Wire into existing services: add emailService.sendWelcomeEmail(user) in AuthServiceImpl.register(), emailService.sendResultUpdateAlert() in
 ResultServiceImpl.publishResult(), emailService.sendLeaderboardUpdatedAlert() in LeaderboardServiceImpl.recalculateLeaderboard()
 - AdminEmailController only exposes log view here (bulk send in TASK-10)
 - Use @Value("${app.admin.email}") to find admin users (or query users with ADMIN role)

 ---
 TASK-10: Admin Bulk Communication

 No new migration (reuses email_logs).

 New files to create:

 ┌───────────────────────────┬───────────────┐
 │           File            │    Package    │
 ├───────────────────────────┼───────────────┤
 │ BulkEmailService.java     │ service/      │
 ├───────────────────────────┼───────────────┤
 │ BulkEmailServiceImpl.java │ service/impl/ │
 ├───────────────────────────┼───────────────┤
 │ BulkEmailRequest.java     │ dto/request/  │
 ├───────────────────────────┼───────────────┤
 │ BulkEmailResponse.java    │ dto/response/ │
 ├───────────────────────────┼───────────────┤
 │ BulkEmailServiceTest.java │ test/service/ │
 └───────────────────────────┴───────────────┘

 Add to AdminEmailController.java:
 - POST /api/v1/admin/emails/bulk endpoint

 Key implementation notes:
 - Process in batches: @Value("${app.email.bulk-batch-size:50}") int batchSize
 - Partial failures don't stop the batch — catch per-email exceptions
 - triggered_by field in EmailLog set to the admin's UUID
 - Validation: sendToAll=true OR recipientUserIds non-empty — use custom @AssertTrue validator or service-level check → 400

 ---
 TASK-11: Cross-Cutting Hardening

 Files to modify (not create new ones):

 1. GlobalExceptionHandler.java — add ConstraintViolationException handler (→ 422)
 2. SecurityConfig.java — full route table covering all new endpoints
 3. application.yml — scheduler + email config (done in pre-fix)
 4. All repository files — verify DeletedFalse pattern consistently applied
 5. All controller files — verify @Tag, @Operation, @SecurityRequirement on every endpoint
 6. All service interface files — verify Javadoc on every method
 7. Add logback-spring.xml to src/main/resources/ — MDC requestId filter, rolling file config
 8. Add MdcLoggingFilter.java to config/ — sets MDC.put("requestId", UUID.randomUUID()) per request

 SecurityConfig final route table:
 /v1/auth/** → permitAll
 /v1/leagues/** GET → authenticated
 /v1/leagues/** POST/PUT/DELETE → ADMIN
 /v1/seasons/** GET → authenticated
 /v1/seasons/** POST/PUT/PATCH/DELETE → ADMIN
 /v1/seasons/*/close → ADMIN
 /v1/teams/** GET → authenticated
 /v1/teams/** POST/PUT/DELETE → ADMIN
 /v1/players/** GET → authenticated
 /v1/players/** PUT/DELETE → ADMIN
 /v1/matches/** GET → authenticated
 /v1/matches/** POST/PUT/PATCH/DELETE → ADMIN
 /v1/matches/*/results POST/PUT → ADMIN
 /v1/matches/*/predictions POST/PUT → USER
 /v1/matches/*/predictions GET → authenticated
 /v1/seasons/*/league-predictions POST/PUT → USER
 /v1/seasons/*/league-predictions GET → authenticated
 /v1/seasons/*/leaderboard → authenticated
 /v1/seasons/*/scores/** → authenticated
 /v1/admin/** → ADMIN

 ---
 TASK-12: Submission Preparation

 New files to create:

 ┌───────────────┬────────────────────────────┐
 │     File      │          Location          │
 ├───────────────┼────────────────────────────┤
 │ DECISIONS.md  │ docs/DECISIONS.md          │
 ├───────────────┼────────────────────────────┤
 │ AI-PROMPTS.md │ /AI-PROMPTS.md (repo root) │
 └───────────────┴────────────────────────────┘

 Update README.md: Add links to DECISIONS.md, AI-PROMPTS.md, full API endpoint table covering all routes.

 No code changes — purely documentation + verification.

 ---
 File Count Summary

 ┌─────────┬────────────────┬───────────────┬─────────────────────────────────────────────┐
 │  Task   │ New Java Files │ New SQL Files │               Modified Files                │
 ├─────────┼────────────────┼───────────────┼─────────────────────────────────────────────┤
 │ Pre-fix │ 0              │ 0             │ 2                                           │
 ├─────────┼────────────────┼───────────────┼─────────────────────────────────────────────┤
 │ 03      │ 20             │ 1             │ 1 (SecurityConfig)                          │
 ├─────────┼────────────────┼───────────────┼─────────────────────────────────────────────┤
 │ 04      │ 23             │ 1             │ 1 (SecurityConfig)                          │
 ├─────────┼────────────────┼───────────────┼─────────────────────────────────────────────┤
 │ 05      │ 11             │ 1             │ 1 (SecurityConfig)                          │
 ├─────────┼────────────────┼───────────────┼─────────────────────────────────────────────┤
 │ 06      │ 9              │ 1             │ 1 (SecurityConfig)                          │
 ├─────────┼────────────────┼───────────────┼─────────────────────────────────────────────┤
 │ 07      │ 10             │ 0 (append V5) │ 1 (SecurityConfig)                          │
 ├─────────┼────────────────┼───────────────┼─────────────────────────────────────────────┤
 │ 08      │ 24             │ 1             │ 1 (SeasonServiceImpl)                       │
 ├─────────┼────────────────┼───────────────┼─────────────────────────────────────────────┤
 │ 09      │ 12             │ 1             │ 3 (Auth+Result+Leaderboard services)        │
 ├─────────┼────────────────┼───────────────┼─────────────────────────────────────────────┤
 │ 10      │ 5              │ 0             │ 1 (AdminEmailController)                    │
 ├─────────┼────────────────┼───────────────┼─────────────────────────────────────────────┤
 │ 11      │ 2              │ 0             │ 8 (all controllers, config, SecurityConfig) │
 ├─────────┼────────────────┼───────────────┼─────────────────────────────────────────────┤
 │ 12      │ 0              │ 0             │ 3 (DECISIONS, AI-PROMPTS, README)           │
 ├─────────┼────────────────┼───────────────┼─────────────────────────────────────────────┤
 │ Total   │ ~116           │ 6             │ ~23                                         │
 └─────────┴────────────────┴───────────────┴─────────────────────────────────────────────┘

 ---
 Verification Plan (How to Test Each Task)

 After each task, run:
 export JAVA_HOME=/opt/homebrew/Cellar/openjdk@21/21.0.11/libexec/openjdk.jdk/Contents/Home
 export $(grep -v '^#' .env | xargs)
 /opt/homebrew/bin/mvn spring-boot:run

 Then verify:
 - TASK-03: POST /api/v1/leagues, POST /api/v1/leagues/{id}/seasons, PATCH /api/v1/seasons/{id}/status → CLOSED transition blocks update
 - TASK-04: POST /api/v1/teams, POST /api/v1/teams/{id}/players, POST /api/v1/seasons/{id}/teams/{teamId} duplicate → 409
 - TASK-05: POST /api/v1/seasons/{id}/matches → verify lock_time = startTime − 1h; first match sets season.league_lock_time
 - TASK-06: POST /api/v1/matches/{id}/predictions → verify 409 after lock_time passes
 - TASK-07: POST /api/v1/seasons/{id}/league-predictions → verify 409 after league_lock_time; incomplete set → 400
 - TASK-08: POST /api/v1/matches/{id}/results [ADMIN] → leaderboard updated async; verify GET /api/v1/seasons/{id}/leaderboard
 - TASK-09: check email_logs table after register, result publish; verify scheduler logs in file
 - TASK-10: POST /api/v1/admin/emails/bulk with sendToAll: true → verify email_log rows
 - TASK-11: Run mvn test → all unit tests pass; check Swagger UI covers all 40+ endpoints
 - TASK-12: mvn clean install from scratch; verify app boots and README links work

 ---
 Open Decision Logged
     │ 08      │ 24             │ 1             │ 1 (SeasonServiceImpl)                       │
     ├─────────┼────────────────┼───────────────┼─────────────────────────────────────────────┤
     │ 09      │ 12             │ 1             │ 3 (Auth+Result+Leaderboard services)        │
     ├─────────┼────────────────┼───────────────┼─────────────────────────────────────────────┤
     │ 10      │ 5              │ 0             │ 1 (AdminEmailController)                    │
     ├─────────┼────────────────┼───────────────┼─────────────────────────────────────────────┤
     │ 11      │ 2              │ 0             │ 8 (all controllers, config, SecurityConfig) │
     ├─────────┼────────────────┼───────────────┼─────────────────────────────────────────────┤
     │ 12      │ 0              │ 0             │ 3 (DECISIONS, AI-PROMPTS, README)           │
     ├─────────┼────────────────┼───────────────┼─────────────────────────────────────────────┤
     │ Total   │ ~116           │ 6             │ ~23                                         │
     └─────────┴────────────────┴───────────────┴─────────────────────────────────────────────┘

     ---
     Verification Plan (How to Test Each Task)

     After each task, run:
     export JAVA_HOME=/opt/homebrew/Cellar/openjdk@21/21.0.11/libexec/openjdk.jdk/Contents/Home
     export $(grep -v '^#' .env | xargs)
     /opt/homebrew/bin/mvn spring-boot:run

     Then verify:
     - TASK-03: POST /api/v1/leagues, POST /api/v1/leagues/{id}/seasons, PATCH /api/v1/seasons/{id}/status → CLOSED transition blocks update
     - TASK-04: POST /api/v1/teams, POST /api/v1/teams/{id}/players, POST /api/v1/seasons/{id}/teams/{teamId} duplicate → 409
     - TASK-05: POST /api/v1/seasons/{id}/matches → verify lock_time = startTime − 1h; first match sets season.league_lock_time
     - TASK-06: POST /api/v1/matches/{id}/predictions → verify 409 after lock_time passes
     - TASK-07: POST /api/v1/seasons/{id}/league-predictions → verify 409 after league_lock_time; incomplete set → 400
     - TASK-08: POST /api/v1/matches/{id}/results [ADMIN] → leaderboard updated async; verify GET /api/v1/seasons/{id}/leaderboard
     - TASK-09: check email_logs table after register, result publish; verify scheduler logs in file
     - TASK-10: POST /api/v1/admin/emails/bulk with sendToAll: true → verify email_log rows
     - TASK-11: Run mvn test → all unit tests pass; check Swagger UI covers all 40+ endpoints
     - TASK-12: mvn clean install from scratch; verify app boots and README links work

     ---
     Open Decision Logged

     D-17 (League Scoring Mechanism): Admin submits final team standings explicitly via POST /api/v1/seasons/{id}/close with a FinalStandingsRequest body. This is
     the clearest admin workflow — no ambiguity about deriving positions from match results. Transition COMPLETED→CLOSED is handled by this endpoint (not by PATCH
     /seasons/{id}/status).