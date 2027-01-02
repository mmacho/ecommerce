# Skills Index (ShopStack)

Source of truth for rules: `../../AGENTS.md`. Skills are reusable workflows (progressive disclosure).

External baselines (optional, not duplicated here): SivaLabs `spring-boot` / `spring-modulith-verifier` / `java-code-review` skills (https://github.com/sivaprasadreddy/sivalabs-agent-skills). Install on demand; ShopStack skills/AGENTS win on conflicts.

## Workflow / process
- `workflow-openspec-sdd` — Spec-first OpenSpec flow (proposal/spec/design/tasks/verify/archive).
- `workflow-create-plan` — Lightweight phased plan for small non-OpenSpec work (escalate to OpenSpec when non-trivial).
- `workflow-implement-plan-phase` — Execute exactly one next phase/task (OpenSpec `tasks.md` first), then stop for review (no auto-commit).
- `workflow-git-commit` — Conventional Commit message + agent Co-Authored-By trailer; no unrelated files.
- `workflow-create-pull-request` — PR description with evidence, honest verification, and risk/rollback/deploy notes.
- `workflow-create-rule` — Convert one convention into a deterministic rule/check or minimal "not automatable" doc.
- `workflow-deterministify` — Audit docs/code patterns and enforce automatable conventions with red-green proof.
- `workflow-fix-ci` — Watch PR/CI failures, fix root cause, rerun verify, push, re-watch until green.
- `workflow-landing-plane` — Clean session handoff (verify, PR/CI status, worktree cleanup, backlog/notes).

## Frontend
- `frontend-angular-feature` — Angular 22 feature work (standalone, signals, httpResource, Signal Forms, OpenAPI types).
- `frontend-unit-testing` — Vitest unit/component tests for Angular/frontend.

## QA
- `backend-testing` — Backend test strategy + implementation (JUnit/Mockito/AssertJ/Spring Test/Testcontainers, slice selection).
- `qa-e2e` — Playwright E2E for critical UI flows.
- `qa-load-gatling` — Optional Gatling load/performance smoke (not a CI/verify gate).

## Backend
- `backend-spring-boot` — Spring Boot 4.2/Java 25 conventions (controllers/services/DTOs/errors/config).
- `backend-modular-architecture` — Modular boundaries, events, verification (Spring Modulith + ArchUnit).
- `backend-spring-security` — Security/authN/authZ (Spring Security, stateless JWT).
- `backend-persistence` — JPA/Hibernate entities, repositories, Specifications, locking.
- `backend-db-migrations` — Flyway SQL migrations and schema evolution.
- `backend-maven-quality-gate` — Maven verify gate (Spotless/Checkstyle/JaCoCo/SpotBugs/PMD/Surefire/Failsafe).

## Security (OWASP agentic, reproducible)
- `security-owasp-api-review` � OWASP API Security Top 10 review for ShopStack REST/OpenAPI (authZ/BOLA, validation, rate limits, webhooks). Use on API/auth/payment changes.
- `security-owasp-code-review` � OWASP Top 10 code/web review (Spring Boot + Angular). Use for risky code changes/pre-release review.
- `security-owasp-sca-secrets` � SCA CVE + secrets exposure review (Maven/pnpm/CI/env). Use on dependency/config/secret-surface changes.
- `security-owasp-mcp-agent` � MCP server + agent-tooling security review. Use only when `/mcp` or agent/MCP config/permissions change.

## Infra / delivery
- `infra-database` — PostgreSQL DBA/ops (schema/index/EXPLAIN/roles/extensions).
- `infra-docker-compose` — Local Docker Compose (Postgres/Mailpit), env/volumes/debug.
- `infra-github-actions-ci` — GitHub Actions workflows/gates/caches/artifacts/security.
- `infra-neon-setup` — Neon CLI/MCP setup.
- `infra-vercel-setup` — Vercel CLI/plugin setup.

## Conventions
- Folder name = `name` in frontmatter.
- Description states what + **when to use** (trigger keywords).
- Keep skills short; link to AGENTS/docs, do not duplicate policy.
- Add a skill only for repeated patterns with real repo examples.