# Family League – Backend

Spring Boot backend for the Family League prediction platform.

## Documentation

| Document | Description |
|----------|-------------|
| [BRD](docs/BRD.md) | Business Requirements Document — business objectives, rules, stakeholders |
| [PRD](docs/PRD.md) | Product Requirements Document — features, acceptance criteria, API design |
| [TRS](docs/TRS.md) | Technical Requirements Specification — stack, DB schema, API contracts, security |
| [User Stories](docs/USER-STORIES.md) | All user stories broken down by module |
| [Implementation Tasks](docs/IMPLEMENTATION-TASKS.md) | Sprint-by-sprint task breakdown with completion status |
| [Task Specs](docs/tasks/README.md) | Detailed per-feature task files (user story + DB + API + tests) |
| [Architecture Decisions](docs/DECISIONS.md) | 18 design decisions with rationale |
| [AI Prompts Log](AI-PROMPTS.md) | Prompts used with AI assistance during development |

## Quick Start

### Prerequisites
- Java 17+
- Maven 3.9+
- PostgreSQL 14+

### 1. Clone and configure

```bash
git clone <repo-url>
cd family-league
cp .env.example .env
# Edit .env with your database credentials and JWT secret
```

### 2. Create the database

```sql
CREATE DATABASE familyleague;
```

### 3. Run

```bash
# Load .env variables (Linux/macOS)
export $(grep -v '^#' .env | xargs)

mvn spring-boot:run
```

The app starts on `http://localhost:8080/api`.

### API Docs (Swagger UI)

```
http://localhost:8080/api/swagger-ui.html
```

---

## Project Structure

```
src/main/java/com/familyleague/
├── audit/          # AuditAwareImpl – auto-fills createdBy/updatedBy
├── config/         # SecurityConfig, OpenApiConfig
├── controller/     # AuthController, UserController
├── dto/
│   ├── request/    # CreateUserRequest, UpdateUserRequest, LoginRequest
│   └── response/   # ApiResponse<T>, PagedResponse<T>, UserResponse, AuthResponse
├── entity/         # BaseEntity (audit+soft-delete), User
├── enums/          # Role (ADMIN, USER)
├── exception/      # GlobalExceptionHandler, ResourceNotFoundException, BusinessException
├── repository/     # UserRepository (JPA + search query)
├── security/       # JwtTokenProvider, JwtAuthenticationFilter, UserDetailsServiceImpl
└── service/
    ├── AuthService / impl/AuthServiceImpl
    └── UserService  / impl/UserServiceImpl
```

---

## Environment Variables

| Variable | Default | Description |
|---|---|---|
| `SERVER_PORT` | `8080` | HTTP port |
| `DB_URL` | `jdbc:postgresql://localhost:5432/familyleague` | JDBC URL |
| `DB_USERNAME` | `postgres` | DB user |
| `DB_PASSWORD` | `postgres` | DB password |
| `DB_POOL_SIZE` | `10` | HikariCP pool size |
| `JWT_SECRET` | *(must set)* | 256-bit signing secret |
| `JWT_EXPIRATION_MS` | `86400000` | Token TTL (24 h) |
| `MAIL_HOST` | `smtp.gmail.com` | SMTP host |
| `MAIL_USERNAME` | — | SMTP login |
| `MAIL_PASSWORD` | — | SMTP password |
| `MATCH_LOCK_HOURS` | `1` | Hours before match to lock predictions |
| `LEAGUE_LOCK_HOURS` | `4` | Hours before first match to lock league predictions |
| `LOG_LEVEL` | `INFO` | Root log level for `com.familyleague` |
| `LOG_FILE` | `logs/family-league.log` | Log file path |

---

## Full API Reference

All endpoints are prefixed with `/api/v1`.

### Auth
| Method | Path | Role | Description |
|--------|------|------|-------------|
| `POST` | `/auth/register` | Public | Self-register as USER |
| `POST` | `/auth/login` | Public | Login → JWT |

### Users
| Method | Path | Role | Description |
|--------|------|------|-------------|
| `POST` | `/users` | ADMIN | Create user (any role) |
| `GET` | `/users` | ADMIN | Paginated user list |
| `GET` | `/users/me` | Authenticated | Own profile |
| `GET` | `/users/{id}` | ADMIN or owner | Get by ID |
| `PUT` | `/users/{id}` | ADMIN or owner | Update profile |
| `DELETE` | `/users/{id}` | ADMIN | Soft-delete |

### Leagues
| Method | Path | Role | Description |
|--------|------|------|-------------|
| `POST` | `/leagues` | ADMIN | Create league |
| `GET` | `/leagues` | Authenticated | List leagues |
| `GET` | `/leagues/{id}` | Authenticated | Get league |
| `PUT` | `/leagues/{id}` | ADMIN | Update league |
| `DELETE` | `/leagues/{id}` | ADMIN | Soft-delete league |

### Seasons
| Method | Path | Role | Description |
|--------|------|------|-------------|
| `POST` | `/leagues/{leagueId}/seasons` | ADMIN | Create season |
| `GET` | `/leagues/{leagueId}/seasons` | Authenticated | List seasons in league |
| `GET` | `/seasons/{id}` | Authenticated | Get season |
| `PUT` | `/seasons/{id}` | ADMIN | Update season metadata |
| `PATCH` | `/seasons/{id}/status` | ADMIN | Transition season status |
| `POST` | `/seasons/{id}/close` | ADMIN | Close season with final standings (triggers league scoring) |
| `DELETE` | `/seasons/{id}` | ADMIN | Soft-delete season |

### Teams & Players
| Method | Path | Role | Description |
|--------|------|------|-------------|
| `POST` | `/teams` | ADMIN | Create team |
| `GET` | `/teams` | Authenticated | List teams |
| `GET` | `/teams/{id}` | Authenticated | Get team |
| `PUT` | `/teams/{id}` | ADMIN | Update team |
| `DELETE` | `/teams/{id}` | ADMIN | Soft-delete team |
| `POST` | `/teams/{id}/players` | ADMIN | Add player to team |
| `GET` | `/teams/{id}/players` | Authenticated | List players on team |
| `PUT` | `/players/{id}` | ADMIN | Update player |
| `DELETE` | `/players/{id}` | ADMIN | Soft-delete player |

### Season Teams
| Method | Path | Role | Description |
|--------|------|------|-------------|
| `POST` | `/seasons/{seasonId}/teams/{teamId}` | ADMIN | Assign team to season |
| `GET` | `/seasons/{seasonId}/teams` | Authenticated | List teams in season |
| `DELETE` | `/seasons/{seasonId}/teams/{teamId}` | ADMIN | Remove team from season |

### Matches
| Method | Path | Role | Description |
|--------|------|------|-------------|
| `POST` | `/seasons/{seasonId}/matches` | ADMIN | Create match |
| `GET` | `/seasons/{seasonId}/matches` | Authenticated | List matches in season |
| `GET` | `/matches/{id}` | Authenticated | Get match |
| `PUT` | `/matches/{id}` | ADMIN | Update match |
| `PATCH` | `/matches/{id}/status` | ADMIN | Transition match status |
| `DELETE` | `/matches/{id}` | ADMIN | Soft-delete match |

### Match Predictions
| Method | Path | Role | Description |
|--------|------|------|-------------|
| `POST` | `/matches/{matchId}/predictions` | USER | Submit prediction |
| `PUT` | `/matches/{matchId}/predictions` | USER | Update prediction |
| `GET` | `/matches/{matchId}/predictions/me` | Authenticated | Get own prediction |
| `GET` | `/matches/{matchId}/predictions` | Authenticated | Get all predictions (post-lock only) |

### League Predictions
| Method | Path | Role | Description |
|--------|------|------|-------------|
| `POST` | `/seasons/{seasonId}/league-predictions` | USER | Submit league predictions |
| `PUT` | `/seasons/{seasonId}/league-predictions` | USER | Update league predictions (atomic replace) |
| `GET` | `/seasons/{seasonId}/league-predictions/me` | Authenticated | Get own league prediction |
| `GET` | `/seasons/{seasonId}/league-predictions` | Authenticated | Get all league predictions (post-lock only) |

### Results
| Method | Path | Role | Description |
|--------|------|------|-------------|
| `POST` | `/matches/{matchId}/results` | ADMIN | Publish match result |
| `PUT` | `/matches/{matchId}/results` | ADMIN | Update match result |
| `GET` | `/matches/{matchId}/results` | Authenticated | Get match result |

### Leaderboard & Scores
| Method | Path | Role | Description |
|--------|------|------|-------------|
| `GET` | `/seasons/{seasonId}/leaderboard` | Authenticated | Paginated leaderboard |
| `GET` | `/seasons/{seasonId}/scores/me` | Authenticated | Own score + breakdown |
| `GET` | `/seasons/{seasonId}/scores/{userId}` | Authenticated | Any user's score |

### Admin — Email
| Method | Path | Role | Description |
|--------|------|------|-------------|
| `GET` | `/admin/emails` | ADMIN | List email logs |
| `POST` | `/admin/emails/bulk` | ADMIN | Send bulk email |

---

## Running Tests

```bash
mvn test
```

---

## Decision Log

See [docs/DECISIONS.md](docs/DECISIONS.md) for all 18 architectural decisions with full rationale.

| Key | Decision |
|-----|----------|
| D-06 | DB triggers enforce prediction lock (defence in depth) |
| D-08 | Async scoring via `@Async` — result publish returns immediately |
| D-09 | Immutable prediction score rows — corrections use negative points |
| D-17 | Season close via `POST /seasons/{id}/close` with explicit final standings |
