-- Email audit log
CREATE TABLE email_logs (
    id              UUID        NOT NULL DEFAULT gen_random_uuid() PRIMARY KEY,
    recipient_email VARCHAR(255) NOT NULL,
    recipient_user_id UUID       REFERENCES users(id),
    email_type      VARCHAR(50) NOT NULL,
    subject         VARCHAR(500) NOT NULL,
    body            TEXT        NOT NULL,
    status          VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    error_message   TEXT,
    triggered_by    UUID        REFERENCES users(id),
    sent_at         TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    is_deleted      BOOLEAN     NOT NULL DEFAULT FALSE
);

CREATE INDEX idx_email_logs_recipient_user  ON email_logs(recipient_user_id) WHERE is_deleted = FALSE;
CREATE INDEX idx_email_logs_type_status     ON email_logs(email_type, status) WHERE is_deleted = FALSE;
CREATE INDEX idx_email_logs_created_at      ON email_logs(created_at DESC);
