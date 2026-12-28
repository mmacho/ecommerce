---
name: infra-vercel-setup
description: Set up and operate Vercel for this repo (Angular SPA frontend). Use when linking/deploying, configuring Vercel CLI/plugin/MCP, env vars, domains, SPA rewrites, or fixing project/repo connection issues.
---

# Vercel Setup (ShopStack) — 10/10 baseline

## Official references (source of truth)
- Vercel docs: https://vercel.com/docs
- Vercel CLI: https://vercel.com/docs/cli
- Project config (`vercel.json`): https://vercel.com/docs/project-configuration
- SPA rewrites: https://vercel.com/docs/rewrites
- Env vars: https://vercel.com/docs/projects/environment-variables
- Vercel MCP: https://vercel.com/docs/agent-resources/vercel-mcp
- Vercel agentic setup/playbook: https://vercel.com/get-started.md?user=manuelmachodelrio-8014
- Official agent skills: https://github.com/vercel-labs/agent-skills (includes `deploy-to-vercel`, `vercel-optimize`, React/Next skills; use only what applies)

Use system Vercel skills when relevant (`deployments-cicd`, `vercel-cli`, `vercel-storage`, `bootstrap`, `verification`).

## Repo context
- Frontend: Angular SPA in `apps/frontend` (pnpm workspace). Backend is separate (Render) with Neon Postgres.
- `vercel.json`: build `pnpm --filter frontend build`, output `apps/frontend/dist/frontend/browser`, SPA fallback rewrite to `/index.html`.
- Production API base URL: `apps/frontend/src/environments/environment.production.ts` (`apiBaseUrl` must point to public backend; CORS must allow Vercel origin).
- `.vercel/` is gitignored.

## MCP / agentic config (this repo)
- **Vercel MCP** is configured in `.codex/config.toml` (`https://mcp.vercel.com`, enabled). Use it for project/deploy/env inspection/actions through approved tooling.
- Prefer MCP/CLI for evidence; never guess project IDs/team scope.
- Never expose tokens/secrets in chat or logs. Use Vercel env vars/dashboard/CLI.

## Setup / deploy (fresh machine)
1. Check CLI: `vercel --version`
2. Install if missing: `npm install -g vercel@latest`
3. Sign in (user completes browser flow): `vercel login`
4. Install agent plugin for your agent (bundles skills + MCP where supported): `vercel setup plugin --agent <agent> -y` (or `--dry-run` to list agents).
5. Link repo root to existing project (do not create duplicate project): `vercel link --yes` (project `mmacho/ecommerce`).
6. Deploy:
   - `vercel deploy` (manual/preview) or `vercel deploy --prod` when intended
   - push to `main` for Git-connected production deploy.

## Environment / SPA rules
- Set backend URL/CORS consistently (`apiBaseUrl` + backend `CORS_ORIGINS`).
- Keep SPA rewrite (`/(.*) -> /index.html`) unless routing strategy changes.
- Store secrets/config in Vercel env vars per environment (Preview/Production/Development), not in repo.
- Before production build, confirm `environment.production.ts` points to the real backend.

## Security / ops checklist
- [ ] Project linked to correct repo (`mmacho/ecommerce`), not a duplicate.
- [ ] Production branch is `main`.
- [ ] `.vercel/` not committed.
- [ ] No secrets in repo/logs.
- [ ] CORS backend allows exact Vercel origin.
- [ ] `environment.production.ts` apiBaseUrl is https/same-origin (guard: `scripts/check-frontend-prod-api.mjs`).
- [ ] Deployment Protection setting intentional (re-enable with `vercel project protection enable ecommerce --vercel-authentication` if needed).
- [ ] Build uses `pnpm` and repo-root config.

## Gotchas
- If GitHub connection is broken, fix Vercel GitHub authorization before re-importing.
- `vercel.json` is for this SPA shape; review before adding backend/runtime config.
- For deploy/debug, collect evidence (deploy logs/status) via Vercel MCP/CLI.
