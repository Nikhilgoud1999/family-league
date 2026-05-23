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
