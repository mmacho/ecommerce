-- Local development only (runs once on a fresh volume).
-- Read-only role used by the PostgreSQL MCP configured in opencode.json / .codex/config.toml.
-- Export POSTGRES_READONLY_PASSWORD=readonly in your shell for the MCP client.
CREATE ROLE shopstack_readonly LOGIN PASSWORD 'readonly';
GRANT CONNECT ON DATABASE shopstack TO shopstack_readonly;
GRANT USAGE ON SCHEMA public TO shopstack_readonly;
GRANT SELECT ON ALL TABLES IN SCHEMA public TO shopstack_readonly;
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT SELECT ON TABLES TO shopstack_readonly;
