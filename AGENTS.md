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
5. **The database is owned by Flyway.** `ddl-auto=validate`, never `update/create`. Applied
   migrations are immutable: add a new version instead.
6. **Events, not calls, for side effects.** Order/payment side effects go through domain events
   and the Modulith event publication registry (outbox). Listeners are idempotent.
7. **No secrets in the repo.** Use environment variables; local defaults are clearly marked.
8. **Generated code is read-only.** `apps/frontend/src/app/core/api/schema.d.ts` comes from
   `apps/backend/openapi.json`; regenerate with `pnpm --filter frontend gen:api`.
9. **TDD.** Every change starts with a red test, then green, then refactor. Never weaken or skip
   tests to make a build pass.
10. **No console output in production code.** `src/main/java` must not contain `System.out`,
    `System.err` or `printStackTrace`; use SLF4J logging.
11. **Security surface.** Only the allowlisted public endpoints are `permitAll`; `csrf().disable()`
    is justified by the stateless JWT resource server. Optional MCP endpoint (`/mcp`, Spring AI,
    disabled by default via `shopstack.mcp.enabled`) must require authentication when enabled.
12. **BootUI diagnostic rules.** Optional runtime code analysis activated via system properties:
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

## Workflow for an agent

1. Read `AGENTS.md` (this file), the active spec in `openspec/changes/`, and only the files of the
   module you are changing.
2. If the requirement is ambiguous, add it to the spec before coding.
3. Implement the smallest vertical slice that satisfies one scenario.
4. Run the narrowest relevant test, then the full gate.
5. Update `tasks.md`, and add an ADR when you make an architectural choice with alternatives.
6. Archive the change once all tasks and scenarios are verified.

## Definition of done

- [ ] Spec scenario implemented and covered by a test (unit, module, integration or E2E).
- [ ] `pnpm verify` green (Spotless, Checkstyle, Modulith, Testcontainers, lint, typecheck, build).
- [ ] Contract regenerated (`openapi.json` + `schema.d.ts`) if an endpoint changed.
- [ ] `tasks.md` updated; ADR written for non-trivial decisions.
- [ ] No secrets, no disabled rules, no skipped tests.

## Where to look

- Module details: `apps/backend/AGENTS.md`, `apps/frontend/AGENTS.md`
- Reusable workflows: `.agents/skills/*/SKILL.md`
- Active change: `openspec/changes/001-mvp-ecommerce/`
- Decisions: `docs/adr/`
- Agentic config index: `docs/engineering/agentic-config.md`
- Human onboarding: `README.md`
