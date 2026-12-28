# Security Policy

## Supported versions

ShopStack is a learning monorepo (not a hardened commercial product). Security fixes are applied on a best-effort basis to:

| Version / branch | Supported |
| --- | --- |
| `main` (latest) | Yes |
| Older commits / forks / deployed demos | No |

Demo deployments may run with demo data and free-tier infrastructure; do not treat them as production systems.

## Reporting a vulnerability

**Do not open a public GitHub issue, discussion, or PR for a suspected vulnerability.**

Report privately using one of these channels:
- GitHub private vulnerability reporting for this repository (preferred, if enabled).
- A private message to the repository maintainer/owner (`@mmacho`) with enough detail to reproduce and assess impact.

Please include:
- affected component/path (backend, frontend, CI, infra, dependency, auth, webhook, etc.)
- reproduction steps or proof of concept
- impact assessment
- affected version/commit or deployment URL
- suggested fix or mitigation (if available)

If the report involves an exposed secret/token, rotate or revoke it immediately when possible and mention whether it was already rotated.

## Response expectations

This is a best-effort maintained learning project. Maintainers will try to:
- acknowledge the report,
- confirm impact and scope,
- prepare a fix/mitigation,
- coordinate disclosure before publishing details.

No bug bounty is offered.

## Scope

Security-relevant areas include:
- authentication/authorization, JWT/session handling, ownership checks
- input validation, injection, SSRF, XSS, CSRF-relevant behavior
- secrets exposure, credential leaks, misconfigured CORS/env vars
- payment/order/cart idempotency or state-manipulation issues
- dependency vulnerabilities and CI/CD supply-chain risks
- Docker/Render/Vercel/Neon configuration that could expose data or admin surfaces

Out of scope (unless they create a real security impact): demo-content bugs, UI typos, non-exploitable crashes, or issues requiring unrealistic attacker control.

## Secrets and credentials

- Never commit credentials, tokens, private keys, or production secrets.
- Use environment variables / platform secret managers / GitHub Secrets.
- Rotate any leaked secret immediately and replace it everywhere it was used.
- Local/demo credentials in docs/compose are for local development only; do not reuse in production.

## Secure development rules

- Keep `pnpm verify` green before merging.
- Do not weaken tests, lint rules, security checks, or CI gates to “make it pass”.
- Validate inputs at boundaries and keep RFC 9457 `ProblemDetail` responses safe (no stack traces/internal leaks).
- Prefer least-privilege permissions in CI and infrastructure.
