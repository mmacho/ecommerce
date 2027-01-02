# ShopStack · Agent Guide

Single source of truth for every coding agent (OpenCode, Codex CLI, Claude Code, …) working in
this repository. Read this file first, then the nearest `AGENTS.md` and the active OpenSpec change.

## What this repository is

A learning monorepo for a modular e-commerce system:

| Path | Stack | Responsibility |
| --- | --- | --- |
| `apps/backend` | Java 25, Maven, Spring Boot 4, Spring Modulith 2, PostgreSQL | Modular monolith: catalog, cart, orders, payments, notifications, identity |
| `apps/frontend` | Angular 22 (standalone, signals, OnPush, httpResource, Signal Forms) | Storefront + checkout simulator + notification center |
| `e2e` | Playwright (Page Object Model) | Critical user journeys against a real stack |
| `openspec` | OpenSpec (SDD) | Proposals, specs, design, tasks, archive |
| `docs/adr` | ADR log | Decisions, alternatives and trade-offs |
| `infra` | Docker Compose, Dockerfile | Local PostgreSQL + Mailpit, deploy notes |
| `.agents/skills` | Agent Skills standard | Reusable workflows for agents |

## Non-negotiable rules (fail-closed)

1. **Spec first.** No feature without an OpenSpec change: `proposal.md` → `specs/` → `design.md`
   → `tasks.md` → implementation → verification → archive. If the spec is missing, write it first.
2. **Never weaken the harness.** Do not delete, skip or `@Disabled` tests to make CI pass. Do not
   disable lint/checkstyle/spotless rules. Do not use `any` in TypeScript without an explicit,
   reviewed justification (and prefer `unknown` + narrowing).
3. **Respect module boundaries.** Cross-module use goes through `module.api` or `module.events`
   only. Never import another module's `internal` packages. `ApplicationModules.verify()` must
   stay green.
4. **No entity leaks.** Controllers return DTOs/records, never JPA entities. Controllers contain
   no business logic: `controller → service → repository`.
4b. **Use-case oriented.** Code and naming are organized around business use cases (e.g. `CreateProduct`, `PlaceOrder`), not generic technical services with mixed methods. Each use case has one clear responsibility/entry point; shared helpers are only for real cross-cutting duplication. Use guard clauses first (fail fast with domain/ApiException), keep the happy path linear (no pyramid if/else).
5. **The database is owned by Flyway.** `ddl-auto=validate`, never `update/create`. Applied
   migrations are immutable: add a new version instead. Schema-per-module: each module owns a DB schema (`identity/catalog/cart/orders/payments/notifications`) plus `events` for Modulith outbox; entities declare `@Table(schema="...")` and new migrations go in `db/migration/<module>/` (or `__root/`); legacy V1?V11 live in `__root/` (Modulith Flyway root/module history enabled).
6. **Events, not calls, for side effects.** Order/payment side effects go through domain events
   and the Modulith event publication registry (outbox). Listeners are idempotent.
7. **No secrets in the repo.** Use environment variables; local defaults are clearly marked.
8. **Generated code is read-only.** `apps/frontend/src/app/core/api/schema.d.ts` comes from
   `apps/backend/openapi.json`; regenerate with `pnpm --filter frontend gen:api`.
8b. **Contract change flow (backend first).** When an API endpoint/DTO changes: update backend + OpenAPI annotations/tests, regenerate `apps/backend/openapi.json` (and commit it), then regenerate frontend types (`pnpm --filter frontend gen:api`) and adapt frontend code to the new contract. Never hand-edit `schema.d.ts`; keep OpenAPI drift check green.
9. **TDD.** Every change starts with a red test, then green, then refactor. Never weaken or skip
   tests to make a build pass.
10. **No console output in production code.** `src/main/java` must not contain `System.out`,
    `System.err` or `printStackTrace`; use SLF4J logging.
11. **Lombok limited**. Allowed: `@Slf4j`, `@RequiredArgsConstructor` (simple DI only), `@Getter`,
    `@NoArgsConstructor(access = PROTECTED)` for JPA, and `@UtilityClass` for stateless utility/constants classes.
    Avoid class-wide `@Setter` on entities (prefer domain methods). Forbidden on JPA entities: `@Data`,
    Lombok `@Value`, `@Builder`, `@AllArgsConstructor`, `@EqualsAndHashCode`, `@ToString`.
12. **Security surface.** Only the allowlisted public endpoints are `permitAll`; `csrf().disable()`
    is justified by the stateless JWT resource server. Optional MCP endpoint (`/mcp`, Spring AI,
    disabled by default via `shopstack.mcp.enabled`) must require authentication when enabled.
13. **BootUI diagnostic rules.** Optional runtime code analysis activated via system properties:
    `bootui.enabled=true` + `bootui.rule.duplicated.beans=true` detects duplicate Spring beans,
    `bootui.rule.circular.dependencies=true` finds circular dependencies. Disabled by default
    (`off`) to avoid impacting build/performance; can be enabled during development to improve
    code quality, similarly to how a maven plugin detects and helps fix errors.

## Commands

```bash
# infrastructure (PostgreSQL 5432, Mailpit SMTP 1025 / UI 8025)
pnpm infra:up

# backend (local profile seeds demo users)
cd apps/backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=local

# frontend
pnpm frontend:start                 # http://localhost:4200

# full deterministic gate (backend + frontend + OpenAPI drift)
pnpm verify

# e2e (backend + database must be running)
pnpm e2e
```

On Windows use `mvnw.cmd` and quote Maven `-D` arguments.

## Unique verification command

The single command that must stay green is `pnpm verify` (Spotless, Checkstyle, Modulith, JaCoCo
80% line coverage, SpotBugs+FindSecBugs, ArchUnit, backend tests, frontend lint/typecheck/build, OpenAPI drift).

The backend-only equivalent is:

```bash
cd apps/backend
./mvnw -B -ntp test-compile spotless:check checkstyle:check verify
```

## Task routing (index)

| Si la tarea es... | Lee primero |
| --- | --- |
| Cambio funcional / nueva feature | `openspec/changes/<active>/proposal.md` + `specs/` + `design.md` + `tasks.md` |
| Bugfix/refactor pequeño (no OpenSpec) | `workflow-create-plan` (si cruza contrato/DB/seguridad/módulos => OpenSpec) |
| Ejecutar una fase del plan/tasks | `workflow-implement-plan-phase` (1 fase, stop, sin commit automático) |
| Backend endpoint/use case (Spring) | `apps/backend/AGENTS.md` + skill `backend-spring-boot` |
| Seguridad/JWT/MCP auth | `apps/backend/AGENTS.md` + skill `backend-spring-security` |
| Revisi�n seguridad OWASP (API/code/SCA-secrets/MCP) | skills `security-owasp-api-review` / `security-owasp-code-review` / `security-owasp-sca-secrets` / `security-owasp-mcp-agent` + `docs/security/runbook.md` |
| DAST local (ZAP baseline/API/full) | `docs/security/dast-zap.md` + `scripts/zap-scan.mjs` (solo local/staging, nunca prod) |
| Persistencia/Flyway/JPA | skills `backend-persistence` + `backend-db-migrations` |
| Arquitectura de módulos/eventos | skill `backend-modular-architecture` (diseño + ArchUnit/Modulith) |
| Frontend Angular | `apps/frontend/AGENTS.md` + skill `frontend-angular-feature` |
| Tests | `backend-testing` / `frontend-unit-testing` / `qa-e2e` (según capa) |
| CI/verify/build | `scripts/verify-all.mjs` + skill `backend-maven-quality-gate` |
| Commit / PR | skills `workflow-git-commit` / `workflow-create-pull-request` |
| PR CI roja / checks fallando | skill `workflow-fix-ci` (watch logs, fix root cause, verify, push, re-watch) |
| Cierre de sesión / handoff | skill `workflow-landing-plane` (verify, PR/CI, worktrees, notas) |
| Convertir convención en regla/check | skills `workflow-create-rule` / `workflow-deterministify` |
| Specs ↔ GitHub issues | `docs/engineering/spec-issue-linking.md` |

## Workflow for an agent

1. Read `AGENTS.md` (this file), the active spec in `openspec/changes/`, and only the files of the
   module you are changing.
2. If the requirement is ambiguous, add it to the spec before coding.
3. Create/switch to a short-lived feature branch from `main` (e.g. `feat/006-m2m-client-credentials`). Do not develop non-trivial changes directly on `main`.
   - **Parallel agents/sessions (recommended):** use one git worktree per task/agent to isolate the working tree and index: `git fetch origin main && git worktree add -b <branch> ../ecommerce-<task> origin/main`. Do not reuse the same branch in two worktrees; keep PRs small; clean up with `git worktree remove <path>` after merge.
4. Implement the smallest vertical slice that satisfies one scenario (one phase/task at a time; for planned work use `workflow-implement-plan-phase` and stop for review).
5. Apply formatters before committing (auto-fix), run the narrowest relevant test, then the full gate.
   - Backend (Java/POM): `cd apps/backend && ./mvnw spring-javaformat:apply spotless:apply`
   - Frontend: `pnpm --filter frontend format`
   - Then fix any remaining Checkstyle issues (e.g. unused imports) and rerun.
   - When deleting/renaming/moving a type or endpoint, search for stale references/tests (`rg`/IDE refs) and remove or update them.
   - Run the gate on the **final working tree** (after the last edit). **Before every push/PR update run `pnpm verify` and confirm exit code 0** (targeted tests are not enough; they do not replace the global JaCoCo/SpotBugs/PMD/CI gates). Never claim "green" unless the command actually exited with code 0; paste/summarize the real result.
6. Commit with a clear message (use `workflow-git-commit`: Conventional Commit + Co-Authored-By when an agent participated), push the branch, and open a PR to `main` (`gh pr create` / web, use `workflow-create-pull-request`). Then run the PR CI loop until green: `node scripts/pr-watch.mjs <pr>` (or `gh pr checks <n> --watch`); if any check fails, inspect logs (`gh run view <run-id> --log-failed`), fix, rerun `pnpm verify` (exit 0), commit, push, and watch again. Do not merge until all required checks are green (and review passes). Prefer **Squash and merge** (manual/confirmed): `gh pr merge <n> --squash --delete-branch`.
7. Update `tasks.md`, and add an ADR when you make an architectural choice with alternatives.
8. Archive the change once all tasks and scenarios are verified.

## CodeGraph (navigation)

- If `.codegraph/` exists, use CodeGraph before broad grep/read loops for code understanding: `codegraph explore "<symbol or question>"` (or MCP `codegraph_codegraph_explore`) for relevant source + call paths/impact; `codegraph node "<symbol|file>"` for focused symbol/file context.
- If `.codegraph/` is missing, do not guess/index blindly; use normal search/read tools. Indexing is a local maintainer action (`codegraph init .` / `codegraph index .`), and `.codegraph/` is gitignored.

## Definition of done

- [ ] Spec scenario implemented and covered by a test (unit, module, integration or E2E).
- [ ] New backend flow uses command/query + handler (no generic application service bucket).
- [ ] `pnpm verify` green (Spotless, Checkstyle, Modulith, JaCoCo, SpotBugs/PMD, tests, frontend lint/typecheck/build, OpenAPI drift).
- [ ] Contract regenerated (`openapi.json` + `schema.d.ts`) if an endpoint changed.
- [ ] `tasks.md` updated; ADR written for non-trivial decisions.
- [ ] No secrets, no disabled rules, no skipped tests.

## Where to look

- Module details: `apps/backend/AGENTS.md`, `apps/frontend/AGENTS.md`
- Skills index (use before coding): `.agents/skills/README.md`
- Agentic config index: `docs/engineering/agentic-config.md`
- Active changes/specs: `openspec/changes/`
- Decisions: `docs/adr/`
- Human onboarding: `README.md`

## Skills routing

Load the nearest skill when the task matches:

| Need | Skill |
|---|---|
| Spec/change workflow | `workflow-openspec-sdd` |
| Small non-OpenSpec plan (bugfix/refactor) | `workflow-create-plan` |
| Execute one plan phase/task (stop for review) | `workflow-implement-plan-phase` |
| Git commit (Conventional Commit + co-author) | `workflow-git-commit` |
| Pull request (evidence/verification/rollback) | `workflow-create-pull-request` |
| Fix CI / PR checks rojos | `workflow-fix-ci` |
| Cierre de sesión / handoff limpio | `workflow-landing-plane` |
| Convert convention into deterministic rule/check | `workflow-create-rule` |
| Audit/enforce conventions & patterns | `workflow-deterministify` |
| Architecture diagrams / visual summaries (Modulith/Archify) | `workflow-architecture-diagrams` |
| TDD/refactor/quality discipline (ub-mode) | `workflow-ub-discipline` |
| Angular feature/UI | `frontend-angular-feature` |
| Frontend unit/component tests (Vitest) | `frontend-unit-testing` |
| E2E tests (Playwright) | `qa-e2e` |
| Load/performance smoke (Gatling, optional) | `qa-load-gatling` |
| Spring Boot endpoint/service/config | `backend-spring-boot` |
| Modular architecture/boundaries/events + ArchUnit | `backend-modular-architecture` |
| Security/auth/authZ/JWT | `backend-spring-security` |
| OWASP security review (API/code/SCA-secrets/MCP/agent) | `security-owasp-api-review` / `security-owasp-code-review` / `security-owasp-sca-secrets` / `security-owasp-mcp-agent` |
| JPA persistence/Specifications | `backend-persistence` |
| Flyway DB migrations | `backend-db-migrations` |
| PostgreSQL DBA/ops/EXPLAIN | `infra-database` |
| Backend tests (JUnit/Mockito/Testcontainers) | `backend-testing` |
| Maven/verify gate | `backend-maven-quality-gate` |
| Local Docker/Postgres/Mailpit | `infra-docker-compose` |
| GitHub Actions CI/CD | `infra-github-actions-ci` |
| Neon setup | `infra-neon-setup` |
| Vercel setup | `infra-vercel-setup` |
