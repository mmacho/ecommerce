---
name: neon-agent-setup
description: Set up the Neon CLI, sign in, and install the Neon skills and MCP server for the current agent. Use when the repo needs Neon access, when creating the production database, or when Neon MCP tools are required.
---

# Neon agent setup

Official instructions: https://neon.com/prompts/agent-setup.md

## When to use

Any task that needs Neon: creating the production PostgreSQL database for the deployed
backend (Render + Neon), using Neon MCP tools, or setting up Neon access on a fresh
machine.

## Steps (already executed in this repo; mirror them for a fresh machine)

1. **Check for an existing installation**:
   `neon --version`
2. **Install the CLI** (skip if `neon` is on PATH):
   `npm install -g neon@latest`
   Note: the CLI itself runs on Node 20.19+; installing the Neon skills later in this
   setup needs Node 22.20+.
3. **Sign in** (the user completes the browser sign-in; do not handle credentials):
   `neon login`
4. **Install the skills and MCP server** for the current agent:
   - Preferred: `neon plugins --agent <agent> -y`
   - If the agent is not supported: `neon skills -y --global --agent <agent>` and
     `neon mcp -y --agent <agent>`
5. **Restart the agent** to load the skills/MCP (the MCP server does not load until then).

## Project creation

Create the project in the Neon dashboard (account → project → create project / database).
The connection details (host, port, database, user, password) are then used for the
`DB_URL`, `DB_USER` and `DB_PASSWORD` variables of the backend (see
`infra/DEPLOYMENT.md`).

## Gotchas

- The Neon MCP server is not loaded until the agent is restarted.
- Never paste credentials into chat; use the CLI / MCP tools.
