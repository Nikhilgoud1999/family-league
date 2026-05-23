# AI Prompts Log

This file records the significant prompts used with AI assistance during this project's development.

---

## Session 1 — Requirements Analysis & Planning

**Prompt:**
> Based on the requirement files, generate the PRD, BRD, TRS, and user stories for the Family League prediction platform.

**Result:** Generated `docs/PRD.md`, `docs/BRD.md`, `docs/TRS.md`, `docs/USER-STORIES.md`.

---

## Session 2 — Task Breakdown

**Prompt:**
> Based on the user stories, PRD, TRS, and BRD, create a tasks folder under the docs directory with individual task files covering all implementation work.

**Result:** Created `docs/IMPLEMENTATION-TASKS.md` covering TASK-01 through TASK-12 with file lists, acceptance criteria, and dependency ordering.

---

## Session 3 — Initial Application Setup (TASK-01 + TASK-02)

**Prompt:**
> Set up the Spring Boot project with JWT authentication, PostgreSQL, Flyway, and the User entity. Run the application and fix any boot errors.

**Key clarifications made:**
- Flyway `baseline-on-migrate: true` required for existing schema
- `JpaAuditingConfig` must be separate from `SecurityConfig` to avoid circular dependency with `UserDetailsService`
- Soft-delete column named `is_deleted`, field named `deleted` (not `isDeleted`)

---

## Session 4 — Implementation Plan (TASK-03 to TASK-12)

**Prompt:**
> Analyse all tasks and create a comprehensive implementation plan covering all 10 remaining tasks in strict dependency order, noting all naming conventions to avoid common mistakes.

**Key decisions captured in plan:**
- `DeletedFalse` (not `IsDeletedFalse`) in repository method names
- Config keys: `app.prediction.match-lock-hours` and `app.prediction.league-lock-hours`
- Validation errors → 422 UNPROCESSABLE_ENTITY
- `boolean active` not `boolean isActive` for Lombok getter compatibility
- D-17: Season close via dedicated endpoint with final standings

---

## Session 5 — Full Implementation (TASK-03 to TASK-12)

**Prompt:**
> Implement all tasks from TASK-03 to TASK-12 in order: League/Season, Team/Player, Match, Predictions, Results/Scoring/Leaderboard, Email/Scheduling, Bulk Email, Hardening, Documentation.

**Key implementation prompts/decisions:**
- `ResourceNotFoundException` needed a single-string constructor (original only had 3-arg form)
- `@Async` scoring requires `@EnableAsync` in a config class (`AsyncConfig.java`)
- `PredictionScore` for league positions uses the season's first match result as FK placeholder (DB requires NOT NULL FK but league scores have no match context)
- `EmailServiceImpl.sendEmail()` never throws — logs failures as EmailLog with FAILED status
- MDC logging filter adds `requestId` UUID to every request for correlation
- Bulk email processes in configurable batches (default 50) with per-email error isolation

---

## Recurring Guidance Applied

These patterns were consistently applied based on AI analysis of the existing codebase:

1. **Repository naming**: Always `findBy{field}AndDeletedFalse`, never `findBy{field}AndIsDeletedFalse`
2. **ApiResponse wrapping**: Every controller method returns `ResponseEntity<ApiResponse<T>>`
3. **PagedResponse factory**: Always use `PagedResponse.of(page.map(...))`, never manual construction
4. **Lombok on services**: `@RequiredArgsConstructor` + `@Slf4j`, never `@Autowired`
5. **No `@Autowired`**: Dependency injection via constructor (Lombok generates it)
6. **Test pattern**: `@ExtendWith(MockitoExtension.class)` — no Spring context in service unit tests
7. **Enum for status fields**: All status/role fields use Java enums stored as STRING in DB
