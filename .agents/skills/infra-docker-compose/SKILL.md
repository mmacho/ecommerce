---
name: infra-docker-compose
description: Run and troubleshoot local Docker/Compose infra for this repo. Use when working with Postgres/Mailpit containers, compose files, Dockerfiles, .dockerignore, ports/volumes/networks/env vars, or local dev environment issues.
---

# Docker / Compose Local Infra (ShopStack) — 10/10 baseline

## Official references (source of truth)
- Docker docs: https://docs.docker.com/
- Compose: https://docs.docker.com/compose/
- Compose file reference: https://docs.docker.com/reference/compose-file/
- Dockerfile reference/best practices: https://docs.docker.com/reference/dockerfile/
- Build context / `.dockerignore`: https://docs.docker.com/build/concepts/context/
- Docker security: https://docs.docker.com/engine/security/
- Docker AI overview: https://docs.docker.com/ai-overview/
- Docker AI skills: https://docs.docker.com/ai/skills/

No Docker MCP server is configured in this repo. **MCP not required** for this workflow; use Docker/Compose CLI. (If a team later adopts Docker MCP catalog/tooling, treat it as optional and keep secrets/privileged actions controlled.)

## Repo layout
- `infra/docker-compose.yml`: local stack (`postgres`, `mailpit`, optional `backend` profile `full`).
- `infra/postgres/init/`: init SQL mounted read-only into Postgres (first-run only, fresh volume).
- `infra/backend.Dockerfile`: backend image build (build context = repo root).
- `.dockerignore`: excludes VCS/deps/build outputs/secrets from root build context.
- Root command: `pnpm infra:up`.

## Default local services
- PostgreSQL 17 (`postgres:17-alpine`): `localhost:5432`, db/user/pass `shopstack/shopstack` (local only), volume `postgres-data`, healthcheck `pg_isready`.
- Mailpit (`axllent/mailpit`): SMTP `1025`, UI `http://localhost:8025`.
- Backend (optional profile `full`): `localhost:8080`, depends on healthy Postgres.

## Commands (Windows/PowerShell)
- Start deps: `pnpm infra:up` or `docker compose -f infra/docker-compose.yml up -d`
- Status/logs: `docker compose -f infra/docker-compose.yml ps` / `docker compose -f infra/docker-compose.yml logs -f postgres`
- Stop: `docker compose -f infra/docker-compose.yml down` (add `-v` only when intentionally deleting local DB data)
- Rebuild backend profile: `docker compose -f infra/docker-compose.yml --profile full up -d --build`
- Inspect DB: `docker compose -f infra/docker-compose.yml exec postgres psql -U shopstack -d shopstack`

## Best practices (apply)
### Compose
- Keep config declarative; commit compose file, not runtime state. Use env vars/`.env` for local-only values; never commit real secrets.
- Pin images (tag minimum; digest for reproducible/prod). Avoid floating `latest` except explicit local TODO.
- Use `healthcheck` + `depends_on.condition: service_healthy` for startup ordering (not readiness guarantees for app logic).
- Named volumes for persistent data; bind mounts only when needed and read-only when possible (`:ro`).
- Least privilege: no `privileged`, avoid host networking, expose only needed ports, no Docker socket mount.
- Logs to stdout/stderr; config via env vars.
- `restart` policy only when justified (usually not needed for local-only deps).

### Dockerfile / images
- Multi-stage builds; minimal runtime image (JRE/distroless/alpine as compatible).
- Run as non-root `USER`; set explicit `WORKDIR`; no secrets in ARG/ENV/layers.
- Deterministic deps layer first for cache; copy only required files; keep `.dockerignore` tight.
- Prefer fixed base image tags (and digest pinning for release builds). Track CVEs/updates.
- Add OCI labels when useful (`org.opencontainers.image.*`).
- HEALTHCHECK only when the image has a reliable tool; otherwise healthcheck at orchestrator/compose level.

### Security & ops
- Secrets: local `.env` only for dev, real secrets in secret manager/CI secrets; rotate leaked secrets.
- Supply chain: trusted base images, scan images (`docker scout`/CI scanner) before release.
- Resource awareness: JVM/container memory flags aligned (`MaxRAMPercentage`, GC choice) for small tiers.
- DB changes via Flyway migrations, not manual container SQL (except local debug).

## Troubleshooting
- Port conflict: check `5432/8025/1025/8080`.
- DB reset (destructive local only): `docker compose -f infra/docker-compose.yml down -v` then up.
- "Address pool exhausted": `docker network prune` or create explicit subnet (see `infra/DEPLOYMENT.md`).
- Build context too large / secret leak risk: verify `.dockerignore`.

## Review output
State: compose/Dockerfile impact, security/secrets risk, image pinning, data persistence/volume impact, startup/health behavior, and commands run.
