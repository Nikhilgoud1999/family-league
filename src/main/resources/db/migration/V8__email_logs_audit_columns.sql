-- Add missing BaseEntity audit columns to email_logs
ALTER TABLE email_logs
    ADD COLUMN IF NOT EXISTS created_by VARCHAR(255),
    ADD COLUMN IF NOT EXISTS updated_by VARCHAR(255),
    ADD COLUMN IF NOT EXISTS version    BIGINT NOT NULL DEFAULT 0;
