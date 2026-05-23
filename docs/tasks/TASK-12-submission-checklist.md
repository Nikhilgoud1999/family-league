# TASK-12 — Submission Preparation & Checklist
**Status:** ⬜ Not Started  
**Sprint:** 7  
**Depends On:** All previous tasks  
**Blocks:** Nothing (final task)

---

## Overview

Final pre-submission task to verify the project meets every requirement in the submission checklist from the original requirements document. Covers repository hygiene, documentation completeness, clean-clone verification, and creation of the two required documents: `DECISIONS.md` (decision log with justifications) and `AI-PROMPTS.md` (log of all AI tool usage).

---

## Original Submission Checklist Requirements

### Repo Structure Requirements

| Requirement | Status | Notes |
|-------------|--------|-------|
| GitHub repo with Gopal and Rama as moderators | ⬜ | Add collaborators on GitHub |
| `README.md` exists at root and links to all docs | ⬜ | Verify all doc links valid |
| Repo assessed by main branch only | ⬜ | Merge everything to main |
| App starts from clean clone following README steps | ⬜ | Verify on fresh machine |
| All documentation within the repo only | ⬜ | No external links to docs |
| Composition of all AI Prompts (AI tool named clearly) | ⬜ | Create `AI-PROMPTS.md` |
| No hardcoded credentials, API keys, or personal data | ⬜ | Final scan of codebase |

### Must Have Checklist

| Requirement | File(s) | Status |
|-------------|---------|--------|
| Clear logging — Console AND File | `logback-spring.xml`, TASK-11 | ⬜ |
| Inline documentation (Javadoc / `@Operation`) | All service interfaces, controllers | ⬜ |
| Exception handling | `GlobalExceptionHandler.java` | ✅ (foundation done) |
| Consistent API agreements (request/response structures) | All DTOs, TASK-11 | ⬜ |
| Pagination, Search, Sort on all relevant APIs | TASK-11 | ⬜ |
| Interface-driven development | All `*Service.java` interfaces | ✅ (pattern set) |
| API Collection — OpenAPI documentation | SpringDoc Swagger | ⬜ (polish TASK-11) |
| Authentication + Authorization | `SecurityConfig`, JWT | ✅ |
| JWT token management | `JwtTokenProvider` | ✅ |
| Clear data model (very detailed) | `DATA-MODEL.md` | ✅ |
| Decision log with justifications | `DECISIONS.md` | ⬜ (create below) |
| Java / JEE / Spring good practices | Whole codebase | ⬜ (verify in TASK-11) |
| Time-driven notifications via scheduling | TASK-09 schedulers | ⬜ |
| Configurability to the max | `application.yml` + env vars | ✅ (pattern set) |
| Modularity | Package structure | ✅ |
| Normalization | Data model 3NF | ✅ |
| Decision log entries for all decisions | `DECISIONS.md` | ⬜ |
| APIs per business need (not one-API-for-all) | All controllers | ✅ (pattern set) |

### Good to Have Checklist

| Requirement | Status | Notes |
|-------------|--------|-------|
| OAuth authentication (Google/other) | ⬜ Optional | Implement only if time permits |
| Abstracting common ORM attributes | ✅ | `BaseEntity` done |
| Auto-population of audit fields | ✅ | `AuditAwareImpl` done |
| Unit Testing | ✅ (partial) | More tests in each task |
| e2e Testing of APIs | ⬜ | TASK-11 |
| Batch Processing for emails | ⬜ | TASK-10 |
| Caching with eviction policy | ⬜ Optional | TASK-11 (optional) |

---

## Implementation Checklist

### 1. Create `DECISIONS.md`

Create `/docs/DECISIONS.md` with all architectural and design decisions, each with a justification.

Required decisions to document:

| # | Decision | Context |
|---|----------|---------|
| D-01 | PostgreSQL over MySQL | Native UUID, partial indexes, better JSON support |
| D-02 | League / Season separation | "Umbrella + instance" model from requirements |
| D-03 | Teams independent of seasons | Same team in multiple seasons without duplication |
| D-04 | One prediction row per user per match (3 fields in 1 row) | Fixed 3 sub-predictions; avoids polymorphism; simpler queries |
| D-05 | League predictions normalised (1 row per team) | SQL-queryable positions; no JSON extraction |
| D-06 | DB-level prediction lock via triggers | Can't be bypassed; requirement explicitly states DB-level |
| D-07 | Immutable `prediction_scores` | Point records are financial-like; corrections via reversal rows |
| D-08 | Soft delete everywhere (except prediction_scores) | Business requirement; `prediction_scores` uses reversal rows instead |
| D-09 | `recipient_email` denormalised in `email_logs` | Preserves delivery address even after user soft-delete |
| D-10 | `lock_time` stored in `matches` (not computed) | Enables DB CHECK constraint, trigger comparison, and index scan |
| D-11 | Async leaderboard recalculation | Prevents blocking result-publish API on expensive aggregation |
| D-12 | UUID primary keys everywhere | Avoids enumerable IDs in URLs; safe for distributed inserts |
| D-13 | Flyway for migrations | Reproducible schema from clean clone; version-controlled |
| D-14 | Interface-driven services | Mockable for unit tests; swappable implementations |
| D-15 | BCrypt password hashing | Industry standard; configurable work factor |
| D-16 | JWT stateless auth | No session store; horizontally scalable |
| D-17 | League scoring final standings mechanism | Admin submits final standings OR system derives from results — log chosen approach |
| D-18 | Caching decision | Whether used, with what eviction policy, or why not |

```markdown
# DECISIONS.md — Format per entry

## D-01: PostgreSQL over MySQL

**Decision:** Use PostgreSQL as the primary data store.

**Justification:**
- Native UUID type with `gen_random_uuid()` removes need for application-side UUID generation.
- Partial indexes (`WHERE is_deleted = FALSE`) keep soft-delete queries performant without full-table scans.
- Native JSONB for future extensibility (e.g., match metadata).
- Better support for window functions (`RANK() OVER`) used in leaderboard calculation.
- Strong ecosystem with Spring Data JPA / Hibernate.

**Alternatives Considered:** MySQL — does not natively support partial indexes or UUID type.
```

### 2. Create `AI-PROMPTS.md`

Create `/AI-PROMPTS.md` at the repo root documenting all AI tool usage.

Required format:
```markdown
# AI Prompts — Family League Backend

## Tool: Claude Code (Anthropic)

### Prompt 1 — PRD, BRD, TRS, User Stories, Task Breakdown
**Date:** 2026-05-23
**Tool:** Claude Code
**Prompt:**
> Based on the family-league-requirements.md doc, generate the PRD, BRD, TRS, 
> user stories, divide the tasks properly so that we need to implement them...

**Output:** Generated docs/BRD.md, docs/PRD.md, docs/TRS.md, docs/USER-STORIES.md,
           docs/IMPLEMENTATION-TASKS.md, docs/tasks/TASK-01 through TASK-12

---

### Prompt 2 — [Title of next prompt]
**Date:**
**Tool:**
**Prompt:**
> [exact prompt text]

**Output:** [files created or modified]
```

### 3. Final README Review

Verify `/README.md`:
- [ ] Links to `DATA-MODEL.md`
- [ ] Links to `docs/BRD.md`, `docs/PRD.md`, `docs/TRS.md`
- [ ] Links to `docs/USER-STORIES.md`, `docs/IMPLEMENTATION-TASKS.md`
- [ ] Links to `AI-PROMPTS.md`
- [ ] Links to `DECISIONS.md`
- [ ] Lists all API endpoints with method, path, role, description
- [ ] Clean-start instructions verified step by step
- [ ] Environment variable table complete

### 4. No-Hardcoded-Credentials Scan

Run the following checks:
```bash
# Search for any hardcoded passwords, secrets, API keys
grep -r "password" src/ --include="*.java" | grep -v "passwordHash\|passwordEncoder\|getPassword\|setPassword\|//\|*"
grep -r "secret" src/ --include="*.java" | grep -v "@Value\|//\|*"
grep -r "api.key\|apiKey\|API_KEY" src/ --include="*.java"
# Check .env is in .gitignore
cat .gitignore | grep .env
```

- [ ] No plain text secrets in Java source
- [ ] `.env` is in `.gitignore`
- [ ] Only `.env.example` (with placeholder values) is committed
- [ ] No personal emails, phone numbers, or test data hardcoded

### 5. Clean-Clone Verification

Perform a fresh test from scratch:
```bash
git clone <repo-url> family-league-test
cd family-league-test
cp .env.example .env
# Edit .env with test DB credentials
createdb familyleague
export $(grep -v '^#' .env | xargs)
mvn clean install -DskipTests
mvn spring-boot:run
# Verify: app starts, Flyway runs, Swagger accessible
curl http://localhost:8080/api/swagger-ui.html  # should redirect to Swagger UI
```

- [ ] App starts with no errors from a fresh clone
- [ ] All 7 Flyway migrations run cleanly
- [ ] Swagger UI loads all endpoints
- [ ] At least one API call works end-to-end

### 6. GitHub Repository Setup

- [ ] Create GitHub repository (if not already done)
- [ ] Push `main` branch with all code and docs
- [ ] Add `gopal` and `rama` (exact usernames) as collaborators with **read** access
- [ ] Verify repo is assessable from `main` branch
- [ ] Repository README is the first thing visible

---

## Files to Create in This Task

| File | Location | Description |
|------|----------|-------------|
| `DECISIONS.md` | `/docs/DECISIONS.md` | All 18 architectural decisions with justifications |
| `AI-PROMPTS.md` | `/AI-PROMPTS.md` | Log of all AI tool usage during development |

---

## Acceptance Criteria

- [ ] `DECISIONS.md` exists with at minimum 15 decision entries, each with justification
- [ ] `AI-PROMPTS.md` exists at repo root listing every AI tool prompt used
- [ ] `README.md` links to all documentation files
- [ ] App starts cleanly from a fresh clone
- [ ] No hardcoded credentials anywhere in source code
- [ ] `.env` excluded from git; `.env.example` committed with placeholders
- [ ] Gopal and Rama added as GitHub collaborators
- [ ] All code and docs on `main` branch
