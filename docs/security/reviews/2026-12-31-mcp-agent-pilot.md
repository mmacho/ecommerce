# OWASP Agentic Security Review — MCP/Agent pilot

## Metadata
- Date: 2026-12-31
- Repo commit (SHA): `b1524874da354b695385dafcde5ec9797d6230f1`
- Branch/worktree: `docs/013-owasp-agentic-security` (temp worktree)
- Reviewer: agent (opencode)
- Playbook: `OWASP/secure-agent-playbook` @ `65d4efd2cd0b081d52101e9708792b944e4ddebb` (v0.2.11 line, 2026-10-15)
- Play(s): `plugins/ai-security-skills/plays/mcp-server-review.md`, `plugins/ai-security-skills/plays/agent-security-audit.md`
- Scope: MCP server config/exposure in backend (`application.yml`, `SecurityConfig`, catalog MCP tools). Agent-tooling config review limited to repo MCP/skills surface.
- Out of scope: runtime MCP penetration test, full agent prompt-injection exercise, non-repo MCP servers.

## Context loaded
- Rules/skills: `AGENTS.md`, `apps/backend/AGENTS.md`, `.agents/skills/security-owasp-mcp-agent/SKILL.md`
- Contracts/config: `apps/backend/src/main/resources/application.yml`, `identity/internal/config/SecurityConfig.java`, `catalog/internal/mcp/*`
- Notes: static config/code review.

## Checks executed
| Check | Command / Method | Result | Notes |
|---|---|---|---|
| Deterministic gate | `pnpm verify` | NOT RUN | Pilot review only. |
| MCP exposure/config review | `rg` + code read | PASS (sampled) | Disabled by default; auth required when enabled. |
| Agent/tooling config review | manual review of repo skill/AGENTS surface | PARTIAL | Focused on MCP surface only. |

## Findings summary
- Confirmed: Critical 0 / High 0 / Medium 0 / Low 0 / Info 2
- Hypotheses (needs evidence): 0
- Not applicable / no evidence: 0

## Findings

### [INFO] MCP endpoint is deny-by-default and authenticated when enabled
- Status: Confirmed (positive control)
- ID: `OWASP-MCP-PILOT-001`
- OWASP: MCP/Agent access control (least privilege)
- CWE: CWE-306 mitigation observed
- OpenCRE: N/A
- Location: `apps/backend/src/main/resources/application.yml:83`, `apps/backend/src/main/java/com/shopstack/identity/internal/config/SecurityConfig.java:288`, `apps/backend/src/main/java/com/shopstack/catalog/internal/mcp/CatalogMcpToolsConfig.java:18`
- Evidence:
  ```text
  application.yml: spring.ai.mcp.server.enabled: ${shopstack.mcp.enabled:false}
  SecurityConfig: .requestMatchers("/mcp", "/mcp/**").authenticated()
  CatalogMcpToolsConfig: @ConditionalOnProperty(name="shopstack.mcp.enabled", havingValue="true")
  ```
- Impact: Reduces accidental public exposure of MCP tools.
- Remediation: Keep default false; require explicit env enablement + review before exposing in non-local envs.
- Confidence: High
- Follow-up: none.

### [INFO] MCP tool surface currently limited to read-only catalog queries
- Status: Confirmed (positive control)
- ID: `OWASP-MCP-PILOT-002`
- OWASP: MCP tool over-permissioning / excessive agency
- CWE: CWE-250 mitigation observed
- OpenCRE: N/A
- Location: `apps/backend/src/main/java/com/shopstack/catalog/internal/mcp/CatalogMcpToolsConfig.java:22`
- Evidence:
  ```text
  CatalogMcpTools exposes searchProducts/findProduct (query handlers only).
  ```
- Impact: Limited blast radius compared with mutating/admin tools.
- Remediation: For any new MCP tool, require authZ, input validation, audit logging, and least-privilege review before enablement.
- Confidence: Medium
- Follow-up: re-review when MCP tools expand beyond read-only catalog.

## Limitations
- No runtime MCP authentication/authorization test executed.
- No prompt-injection or tool-abuse simulation performed.
- No review of external MCP server configurations outside this repo.

## Reproduction notes
- `rg -n "shopstack.mcp|/mcp|Mcp" apps/backend/src/main/java/com/shopstack --glob '*.java'`
- Inspect `application.yml`, `SecurityConfig.java`, `catalog/internal/mcp/*`