-- ─── Match Predictions ───────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS match_predictions (
    id                           UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id                      UUID        NOT NULL REFERENCES users(id),
    match_id                     UUID        NOT NULL REFERENCES matches(id),
    predicted_winner_team_id     UUID        REFERENCES teams(id),
    predicted_toss_winner_id     UUID        REFERENCES teams(id),
    predicted_player_of_match_id UUID        REFERENCES players(id),
    is_locked                    BOOLEAN     NOT NULL DEFAULT FALSE,
    is_deleted                   BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at                   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by                   VARCHAR(255),
    updated_at                   TIMESTAMPTZ,
    updated_by                   VARCHAR(255),
    version                      BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT uq_user_match_prediction UNIQUE (user_id, match_id)
);

CREATE INDEX IF NOT EXISTS idx_match_predictions_user_match
    ON match_predictions (user_id, match_id) WHERE is_deleted = FALSE;
CREATE INDEX IF NOT EXISTS idx_match_predictions_match_id
    ON match_predictions (match_id) WHERE is_deleted = FALSE;

-- ─── DB-Level Lock Trigger for Match Predictions ─────────────────────────────
CREATE OR REPLACE FUNCTION prevent_locked_match_prediction()
RETURNS TRIGGER AS $$
BEGIN
  IF (SELECT lock_time FROM matches WHERE id = NEW.match_id) <= NOW() THEN
    RAISE EXCEPTION 'Prediction window is closed for this match';
  END IF;
  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_match_prediction_lock
BEFORE INSERT OR UPDATE ON match_predictions
FOR EACH ROW EXECUTE FUNCTION prevent_locked_match_prediction();

-- ─── League Predictions ──────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS league_predictions (
    id                  UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id             UUID        NOT NULL REFERENCES users(id),
    season_id           UUID        NOT NULL REFERENCES seasons(id),
    team_id             UUID        NOT NULL REFERENCES teams(id),
    predicted_position  INT         NOT NULL,
    is_locked           BOOLEAN     NOT NULL DEFAULT FALSE,
    is_deleted          BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          VARCHAR(255),
    updated_at          TIMESTAMPTZ,
    updated_by          VARCHAR(255),
    version             BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT uq_user_season_team_prediction  UNIQUE (user_id, season_id, team_id),
    CONSTRAINT uq_user_season_position         UNIQUE (user_id, season_id, predicted_position),
    CONSTRAINT chk_position_positive           CHECK  (predicted_position >= 1)
);

CREATE INDEX IF NOT EXISTS idx_league_predictions_user_season
    ON league_predictions (user_id, season_id) WHERE is_deleted = FALSE;
CREATE INDEX IF NOT EXISTS idx_league_predictions_season_id
    ON league_predictions (season_id) WHERE is_deleted = FALSE;

-- ─── DB-Level Lock Trigger for League Predictions ────────────────────────────
CREATE OR REPLACE FUNCTION prevent_locked_league_prediction()
RETURNS TRIGGER AS $$
BEGIN
  IF (SELECT league_lock_time FROM seasons WHERE id = NEW.season_id) <= NOW() THEN
    RAISE EXCEPTION 'League prediction window is closed for this season';
  END IF;
  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_league_prediction_lock
BEFORE INSERT OR UPDATE ON league_predictions
FOR EACH ROW EXECUTE FUNCTION prevent_locked_league_prediction();
