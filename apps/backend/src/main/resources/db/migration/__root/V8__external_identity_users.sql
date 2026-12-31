-- V8: external IdP identity mapping for users (Logto POC).
-- Supports linking/syncing Logto-authenticated users to internal business users.
ALTER TABLE users ALTER COLUMN password_hash DROP NOT NULL;

ALTER TABLE users ADD COLUMN IF NOT EXISTS external_issuer VARCHAR(300);
ALTER TABLE users ADD COLUMN IF NOT EXISTS external_subject VARCHAR(300);

COMMENT ON COLUMN users.password_hash IS 'Local password hash (nullable for external IdP users).';
COMMENT ON COLUMN users.external_issuer IS 'External IdP issuer (e.g. Logto OIDC issuer).';
COMMENT ON COLUMN users.external_subject IS 'External IdP subject/user id (stable per issuer).';

CREATE UNIQUE INDEX IF NOT EXISTS ux_users_external_issuer_subject
    ON users (external_issuer, external_subject)
    WHERE external_issuer IS NOT NULL AND external_subject IS NOT NULL;
