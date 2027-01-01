# OWASP Agentic Security Review — SCA + Secrets (pilot)

## Metadata
- Date: 2026-12-31
- Repo commit (SHA): `b1524874da354b695385dafcde5ec9797d6230f1`
- Branch/worktree: `docs/013-owasp-agentic-security` (temp worktree)
- Reviewer: agent (opencode)
- Playbook: `OWASP/secure-agent-playbook` @ `65d4efd2cd0b081d52101e9708792b944e4ddebb` (v0.2.11 line, 2026-10-15)
- Play(s): `plugins/code-security-skills/plays/sca-audit.md`, `plugins/code-security-skills/plays/secrets-scan.md`
- Scope: tracked config/dependency manifests (`.env.example`, `apps/backend/.env.example`, `package.json`/`pnpm-lock.yaml`, `apps/backend/pom.xml` surface), quick tracked-file secret pattern scan.
- Out of scope: full git history scan, Maven CVE DB scan (`dependency-check`/SBOM pipeline not executed in this pilot), runtime secrets, private remotes.

## Context loaded
- Rules/skills: `AGENTS.md`, `.agents/skills/security-owasp-sca-secrets/SKILL.md`, `docs/security/runbook.md`
- Contracts/config: `.env.example`, `apps/backend/.env.example`, `pnpm-lock.yaml` presence, `.gitignore`
- Notes: piloto ligero para calibrar proceso; no se instalaron herramientas externas nuevas.

## Checks executed
| Check | Command / Method | Result | Notes |
|---|---|---|---|
| Deterministic gate | `pnpm verify` | NOT RUN | Pilot docs/config review only; no runtime/code change. |
| Secret pattern scan (tracked files) | `rg` patterns for private keys/AWS/GitHub/Slack tokens | PASS (no matches) | No obvious private key/token patterns found. |
| Secret/config review | manual review of `.env.example`, `apps/backend/.env.example` | PASS WITH NOTE | Placeholders/dev-only values; one concrete client ID noted below. |
| SCA (Node/pnpm) | `pnpm audit --prod` | PASS | `No known vulnerabilities found`. |
| SCA (Maven) | not executed | NOT RUN | Follow-up: run `./mvnw -B -ntp -Plocal-owasp dependency-check:check` / SBOM+Trivy pipeline. |

## Findings summary
- Confirmed: Critical 0 / High 0 / Medium 0 / Low 1 / Info 1
- Hypotheses (needs evidence): 0
- Not applicable / no evidence: 0

## Findings

### [LOW] Concrete external IdP client ID committed in `.env.example`
- Status: Confirmed
- ID: `OWASP-SCA-SECRETS-001`
- OWASP: A05:2021 Security Misconfiguration / Secrets handling hygiene
- CWE: CWE-312 (Cleartext Storage of Sensitive Information) / exposure risk (identifier)
- OpenCRE: N/A
- Location: `.env.example:15`
- Evidence:
  ```text
  LOGTO_M2M_CLIENT_ID=bhif47j30zkbcm5vxt2yt
  LOGTO_M2M_CLIENT_SECRET=
  ```
- Impact: Client ID is not a secret by itself, but a real environment identifier in a tracked example increases coupling to a real tenant and can encourage accidental reuse/misconfiguration; if paired with leaked secret later, impact grows.
- Remediation: Replace with an obvious placeholder (e.g. `your-logto-m2m-client-id`) and keep real IDs in untracked local env/secret manager. Confirm the value is not sensitive for the target tenant.
- Confidence: High
- Follow-up: small hygiene PR/change; confirm with owner.

### [INFO] Dev-only JWT default present in root `.env.example`
- Status: Confirmed (informational)
- ID: `OWASP-SCA-SECRETS-002`
- OWASP: A07:2021 Identification and Authentication Failures (misuse risk)
- CWE: CWE-798 (Use of Hard-coded Credentials) — dev-example context
- OpenCRE: N/A
- Location: `.env.example:10`
- Evidence:
  ```text
  JWT_SECRET=dev-only-not-for-production-change-me-32chars-minimum
  ```
- Impact: Clearly marked dev-only; low risk in repo, but risky if copied to deployed env. Existing AGENTS/runbook already require env secrets.
- Remediation: Keep placeholder clearly non-production; consider failing startup in non-local profiles when default/weak secret detected (aligns with 011 backlog item already tracked).
- Confidence: High
- Follow-up: covered by hardening backlog/policy; no immediate leak.

## Limitations
- No gitleaks/trufflehog execution in this pilot (tools not invoked).
- No Maven CVE scan executed (`dependency-check`/Trivy SBOM workflow not run locally).
- No git-history secret scan; only tracked working tree patterns/manual review.
- `pnpm audit` covers known advisories, not all supply-chain risks.

## Reproduction notes
- `git rev-parse --short HEAD`
- `rg -n --hidden --glob '!.git' --glob '!pnpm-lock.yaml' "(AKIA...|BEGIN PRIVATE KEY|ghp_|xox...)" .`
- Manual review: `.env.example`, `apps/backend/.env.example`
- `pnpm audit --prod`