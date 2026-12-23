---
name: vercel-agent-setup
description: Set up the Vercel CLI, sign in, install the Vercel plugin for the current agent, and deploy the frontend project. Use when the repo needs Vercel access, the first deploy, or when Vercel reports the GitHub repo/project not connected.
---

# Vercel agent setup

Official playbook: https://vercel.com/get-started.md?user=manuelmachodelrio-8014

## When to use

Any task that needs Vercel: first deploy of the storefront, fixing "repo not connected",
installing the plugin/MCP for the current agent, or redeploying after pushing to `main`.

## Steps (already executed in this repo; mirror them for a fresh machine)

1. **Install the CLI** (skip if `vercel --version` works):
   `npm install -g vercel@latest`
2. **Sign in** (the user completes the browser sign-in for the account
   `manuelmachodelrio-8014`):
   `vercel login`
3. **Install the plugin for the current agent** (one step; it bundles the skills and MCP):
   `vercel setup plugin --agent opencode -y`
   If the agent is not detected, list candidates with `vercel setup plugin --dry-run` and
   install only the needed one (e.g. `--agent opencode`).
4. **Link the project** in the repo root:
   `vercel link --yes` (project: `mmacho/ecommerce`).
5. **Deploy**:
   - `vercel deploy` (manual, works even without the Git connection), or
   - push to `main` (the repo is connected to the project; Production Branch is `main`).

## Repo specifics

- `vercel.json`: build `pnpm --filter frontend build`, output
  `apps/frontend/dist/frontend/browser`, SPA fallback rewrite.
- Frontend production env: `apps/frontend/src/environments/environment.production.ts`.
  Set `apiBaseUrl` to the public backend URL (or use a Vercel rewrite to the backend).
- Backend deploy (Render + Neon) is documented in `infra/DEPLOYMENT.md`.
- Deployment Protection was disabled in this project; to re-enable:
  `vercel project protection enable ecommerce --vercel-authentication`.

## Gotchas

- The project must not be re-imported as a new project: GitHub login must be connected
  first (Vercel → account → GitHub → authorize `mmacho` / repo `mmacho/ecommerce`).
- Local `.vercel/` is git-ignored.
