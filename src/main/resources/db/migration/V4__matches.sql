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
    CONSTRAINT chk_different_teams     CHECK (home_team_id <> away_team_id),
    CONSTRAINT uq_season_match_number  UNIQUE (season_id, match_number)
);

CREATE INDEX IF NOT EXISTS idx_matches_season_id
    ON matches (season_id) WHERE is_deleted = FALSE;
CREATE INDEX IF NOT EXISTS idx_matches_start_time
    ON matches (start_time) WHERE status = 'SCHEDULED';
CREATE INDEX IF NOT EXISTS idx_matches_lock_time
    ON matches (lock_time) WHERE is_deleted = FALSE;
CREATE INDEX IF NOT EXISTS idx_matches_status
    ON matches (status) WHERE is_deleted = FALSE;
