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
