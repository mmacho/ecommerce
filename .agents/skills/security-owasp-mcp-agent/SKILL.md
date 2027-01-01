---
name: security-owasp-mcp-agent
description: Run an OWASP security review for ShopStack MCP/agent tooling surface. Use when changing /mcp config, MCP server exposure/auth, agent tool permissions, or agentic workflow/config in the repo. Do not use for normal product API features with no MCP/agent surface.
---

# OWASP MCP / Agent Tooling Review (ShopStack)

## Reference (pinned)
- Playbook: `OWASP/secure-agent-playbook` commit `65d4efd2cd0b081d52101e9708792b944e4ddebb` (2026-10-15).
- Plays: `plugins/ai-security-skills/plays/mcp-server-review.md`, `plugins/ai-security-skills/plays/agent-security-audit.md`.
- Output format: `docs/security/reviews/TEMPLATE-owasp-agentic-review.md`.

## When / triggers
- Changes to MCP endpoint/config (`shopstack.mcp.*`, `/mcp/**`, security allowlist).
- Adding/changing MCP servers, agent skills/permissions, automation with tool access.
- Pre-enable review before exposing MCP beyond local/dev.

## Context to load (minimum)
- `AGENTS.md` + `apps/backend/AGENTS.md` security sections.
- MCP-related code/config only: `SecurityConfig`, MCP properties/controllers/adapters, env/config, docs.
- Repo invariants: MCP disabled by default (`shopstack.mcp.enabled=false`); when enabled `/mcp` and `/mcp/**` require authentication; no secrets/PII in logs.

## Procedure (reproducible)
1. Declare scope, SHAs, play(s), and whether MCP is enabled in target env.
2. Follow `mcp-server-review` play: tool surface, authN/authZ, least privilege, input validation, data exposure, dangerous actions/side effects, auditability.
3. Follow `agent-security-audit` play for agent/tooling config in scope: prompt-injection paths, over-permissioned tools, exfiltration paths, trust boundaries, human approval points.
4. Capture evidence (`file:line`, config, endpoint behavior). No evidence => hypothesis.
5. Write report to `docs/security/reviews/YYYY-MM-DD-mcp-agent-<scope>.md`.

## ShopStack-specific checks
- `/mcp` not in public allowlist; deny-by-default applies.
- Auth required for `/mcp/**` when enabled; no anonymous tool execution.
- Tools/actions exposed by MCP are least-privilege and validated; no arbitrary command/SQL/file exfiltration.
- Logs contain correlation IDs, not secrets/tokens/PII.
- Agent config changes do not weaken AGENTS/OpenSpec/verify gates.

## Guardrails
- Do not enable MCP by default. Do not expose it publicly without explicit auth + review.
- Treat prompt injection/data exfiltration as first-class risks for agentic surfaces.