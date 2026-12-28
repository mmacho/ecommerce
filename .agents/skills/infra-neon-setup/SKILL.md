---
name: infra-neon-setup
description: Set up and operate Neon for this repo (production PostgreSQL). Use when installing/authenticating Neon CLI, creating/configuring DB/branches, configuring Neon MCP, wiring env vars, or troubleshooting Neon connection/pooling.
---

# Neon Setup (ShopStack) — 10/10 baseline

## Official references (source of truth)
- Neon docs: https://neon.tech/docs
- Neon agent setup: https://neon.com/prompts/agent-setup.md
- Neon connection pooling: https://neon.tech/docs/connect/connection-pooling
- Neon CLI: https://neon.tech/docs/reference/neon-cli
- Neon MCP: https://neon.tech/docs/ai/neon-mcp-server
- Agentic/skills (official): https://github.com/neondatabase/agent-skills (includes `neon-postgres`, `neon-auth`, `neon-functions`, etc.)
- Postgres best-practices skills: https://github.com/neondatabase/postgres-skills

Use system skills when relevant: `neon-postgres` (connections, branching, pooling, perf, roles) and `neon` (overview/selection). For SQL/schema design use `infra-database`.

## Repo context
- Backend: Spring Boot + Flyway + HikariCP (JDBC). Prod DB is Neon Postgres; local dev is Docker Postgres.
- Connection env vars: `DB_URL` (JDBC), `DB_USER`, `DB_PASSWORD`, `DB_POOL_SIZE` (see `apps/backend/src/main/resources/application.yml` and `infra/DEPLOYMENT.md`).
- Neon project (current): `lucky-river-83145190` (MCP project-scoped). Default branch/main DB used by deploy; app expects DB name `shopstack`.

## MCP / agentic config (this repo)
- **Neon MCP** is configured in `.codex/config.toml` (`https://mcp.neon.tech/mcp?projectId=lucky-river-83145190`, currently `enabled = false`). Enable only when needed; OAuth credentials stay outside repo.
- **Postgres MCP (read-only)** is configured locally for dev DB inspection (`shopstack_readonly`); never use it for writes/DDL.
- After enabling/installing Neon MCP, restart the agent so MCP loads.
- Never paste credentials/tokens into chat, logs, or commits. Use Neon CLI/MCP/secret manager.

## Setup (fresh machine)
1. Check CLI: `neon --version`
2. Install if missing: `npm install -g neon@latest` (Node 20.19+ for CLI; Node 22.20+ for skills install flow).
3. Sign in (user completes browser flow): `neon login`
4. Install agent skills/MCP for the agent:
   - Preferred: `neon plugins --agent <agent> -y`
   - Fallback: `neon skills -y --global --agent <agent>` and `neon mcp -y --agent <agent>`
5. Restart agent to load MCP/skills.

## Database/branch workflow
- Prefer Neon branch for risky schema/data experiments; keep prod safe.
- Create project/DB/branch via Neon console, CLI, or MCP (use tool confirmation rules for destructive actions).
- Ensure `shopstack` DB exists if using that name in JDBC URL.
- Flyway owns schema and runs on backend startup (`ddl-auto=validate`); do not hand-apply schema drift.

## Connection best practices (JDBC/Hikari/Neon)
- Use `sslmode=require` in production JDBC URL.
- Keep Hikari pool small on free tiers (`DB_POOL_SIZE`, default small). Avoid exhausting Neon connection limits.
- Prefer direct endpoint or session-safe pooling for JDBC/Hikari. Do not assume transaction-pooler compatibility with server-prepared statements.
- Set `application_name` and sensible timeouts (already configured in app via Hikari init SQL; override with `DB_CONNECTION_INIT_SQL` only when justified).
- Use least-privilege DB roles; separate read-only role for MCP/agents.

## Security / ops checklist
- [ ] Secrets only in env/secret manager (Render/Vercel/Neon), never in repo/chat.
- [ ] `sslmode=require` in prod.
- [ ] `DB_POOL_SIZE` appropriate for tier.
- [ ] Flyway migrations applied on startup (check logs/health).
- [ ] Read-only role for agent DB inspection.
- [ ] Branch/PITR/backup restore path understood before destructive ops.

## Gotchas
- Neon MCP not loaded until agent restart.
- Don't re-introduce local `.env` secrets; `.env` is gitignored.
- For schema/index/EXPLAIN work, use `infra-database` + `neon-postgres` guidance.
