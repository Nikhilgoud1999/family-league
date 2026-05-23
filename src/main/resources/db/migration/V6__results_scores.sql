-- ─── Match Results ────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS match_results (
    id                    UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    match_id              UUID        NOT NULL UNIQUE REFERENCES matches(id),
    winner_team_id        UUID        REFERENCES teams(id),
    toss_winner_team_id   UUID        NOT NULL REFERENCES teams(id),
    player_of_match_id    UUID        REFERENCES players(id),
    is_tie                BOOLEAN     NOT NULL DEFAULT FALSE,
    published_by          UUID        NOT NULL REFERENCES users(id),
    published_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    is_deleted            BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by            VARCHAR(255),
    updated_at            TIMESTAMPTZ,
    updated_by            VARCHAR(255),
    version               BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT chk_winner_or_tie CHECK (is_tie = TRUE OR winner_team_id IS NOT NULL)
);

CREATE INDEX IF NOT EXISTS idx_match_results_match_id
    ON match_results (match_id) WHERE is_deleted = FALSE;

-- ─── Prediction Scores (IMMUTABLE — no soft delete) ──────────────────────────
CREATE TABLE IF NOT EXISTS prediction_scores (
    id                UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id           UUID         NOT NULL REFERENCES users(id),
    season_id         UUID         NOT NULL REFERENCES seasons(id),
    match_result_id   UUID         NOT NULL REFERENCES match_results(id),
    prediction_type   VARCHAR(30)  NOT NULL,
    prediction_ref_id UUID         NOT NULL,
    points_awarded    INT          NOT NULL DEFAULT 1,
    calculated_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    version           BIGINT       NOT NULL DEFAULT 0
);
-- NO is_deleted — immutable; corrections via negative-point rows

CREATE INDEX IF NOT EXISTS idx_prediction_scores_user_season
    ON prediction_scores (user_id, season_id);
CREATE INDEX IF NOT EXISTS idx_prediction_scores_match_result
    ON prediction_scores (match_result_id);

-- ─── User Season Scores (Aggregated Leaderboard) ─────────────────────────────
CREATE TABLE IF NOT EXISTS user_season_scores (
    id                  UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id             UUID        NOT NULL REFERENCES users(id),
    season_id           UUID        NOT NULL REFERENCES seasons(id),
    total_points        INT         NOT NULL DEFAULT 0,
    rank                INT,
    last_calculated_at  TIMESTAMPTZ NOT NULL,
    is_deleted          BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          VARCHAR(255),
    updated_at          TIMESTAMPTZ,
    updated_by          VARCHAR(255),
    version             BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT uq_user_season_score UNIQUE (user_id, season_id)
);

CREATE INDEX IF NOT EXISTS idx_user_season_scores_season_rank
    ON user_season_scores (season_id, rank) WHERE is_deleted = FALSE;
CREATE INDEX IF NOT EXISTS idx_user_season_scores_user_id
    ON user_season_scores (user_id) WHERE is_deleted = FALSE;
