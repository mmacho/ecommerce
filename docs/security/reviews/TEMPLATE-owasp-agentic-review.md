# OWASP Agentic Security Review — <SCOPE>

## Metadata
- Date: YYYY-MM-DD
- Repo commit (SHA): `<git-sha>`
- Branch/worktree: `<branch>`
- Reviewer: `<human/agent>`
- Playbook: `OWASP/secure-agent-playbook` @ `<commit-sha>` (version/tag: `<if known>`)
- Play(s): `<play paths>`
- Scope: `<modules/paths/endpoints>`
- Out of scope: `<explicitly not reviewed>`

## Context loaded
- Rules/skills: `AGENTS.md`, `<area AGENTS>`, `<skill wrapper>`
- Contracts/config: `<openapi, security config, env, etc.>`
- Notes: `<only scoped files loaded / constraints>`

## Checks executed
| Check | Command / Method | Result | Notes |
|---|---|---|---|
| Deterministic gate | `pnpm verify` / scoped test | PASS/FAIL/NOT RUN | |
| OWASP play procedure | manual/agentic per play | DONE/PARTIAL | |
| Tooling (if any) | `<tool + version + command>` | PASS/FAIL/N/A | |

## Findings summary
- Confirmed: Critical X / High X / Medium X / Low X / Info X
- Hypotheses (needs evidence): X
- Not applicable / no evidence: X

## Findings

### [SEVERITY] <Title>
- Status: Confirmed | Hypothesis
- ID: `OWASP-<scope>-NNN`
- OWASP: `<A0X / APIx / MCP/Agent ref>`
- CWE: `<CWE-xxx or N/A>`
- OpenCRE: `<id/link or N/A>`
- Location: `<file:line or endpoint>`
- Evidence:
  ```text
  <redacted snippet / observed behavior / command output>
  ```
- Impact: `<what can go wrong>`
- Remediation: `<specific fix>`
- Confidence: High | Medium | Low
- Follow-up: `<issue/change/task>`

## Limitations
- `<what was not reviewed, runtime limits, missing env/tooling, assumptions>`

## Reproduction notes
- `<exact commands, inputs, or steps needed to reproduce the review>`