# Logto MCP (optional, local-only)

Logto provides a remote MCP server (`https://mcp.logto.io`) that can help bootstrap Logto app configuration from OpenCode.

## Recommended use
- Use it only for local developer setup (create/configure Logto app, redirect URIs, integration scaffolding).
- Do not commit personal MCP auth state or tenant secrets.
- Do not store client secrets/tokens in the repo.

## OpenCode (per developer machine)
Add to local OpenCode config:

```json
{
  "mcp": {
    "Logto": {
      "enabled": true,
      "type": "remote",
      "url": "https://mcp.logto.io"
    }
  }
}
```

Then authenticate locally:

```bash
opencode mcp auth Logto
```

## BFF note (this repo)
This project uses backend BFF cookie auth (`/api/auth/login` -> `/api/auth/callback`).
Configure a Logto **Traditional Web** (confidential) app with redirect URI matching `BFF_LOGTO_REDIRECT_URI` (for prod same-origin proxy: `https://<vercel-domain>/api/auth/callback`). Keep secrets in env vars only.
