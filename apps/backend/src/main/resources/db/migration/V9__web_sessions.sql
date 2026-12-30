-- V9: server-side web sessions for BFF cookie auth (Logto confidential flow).
CREATE TABLE IF NOT EXISTS web_sessions (
    id              UUID PRIMARY KEY,
    user_id         UUID NOT NULL REFERENCES users(id),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      UUID NULL,
    updated_by      UUID NULL,
    version         BIGINT NOT NULL DEFAULT 0,
    expires_at      TIMESTAMPTZ NOT NULL,
    revoked_at      TIMESTAMPTZ NULL,
    last_seen_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    ip_address      VARCHAR(64) NULL,
    user_agent      VARCHAR(512) NULL
);

COMMENT ON TABLE web_sessions IS 'Server-side browser sessions (BFF). Cookie contains opaque session id only.';
COMMENT ON COLUMN web_sessions.user_id IS 'Internal ShopStack user owning the session.';
COMMENT ON COLUMN web_sessions.expires_at IS 'Session absolute expiration.';
COMMENT ON COLUMN web_sessions.revoked_at IS 'Revocation timestamp (logout/admin revoke).';

CREATE INDEX IF NOT EXISTS ix_web_sessions_user_id ON web_sessions (user_id);
CREATE INDEX IF NOT EXISTS ix_web_sessions_expires_at ON web_sessions (expires_at);
