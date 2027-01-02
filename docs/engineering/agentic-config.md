# Agentic config index

This repo uses multiple agent surfaces. Keep them consistent and route detail by topic.

## Config surfaces

- `AGENTS.md` (root): rules, commands, definition of done (source of truth).
- `apps/backend/AGENTS.md`, `apps/frontend/AGENTS.md`: stack-specific constraints.
- `.agents/skills/*/SKILL.md`: reusable workflows (progressive disclosure). Index: `.agents/skills/README.md`.
- `openspec/`: change proposals/specs/design/tasks/archive (spec-first workflow).
- `docs/adr/`: architectural decisions.
- `.github/workflows/`: CI/security gates (backend/frontend/e2e/CodeQL/Gitleaks/SBOM+Trivy/pnpm-audit/dependency-review).
- `docs/security/`: security runbook, OWASP agentic review reports, local DAST (ZAP) guide.
- `REVIEW.md`: PR/agent review checklist.
- `evals/agentic/`: lightweight golden-task eval pack (rubric-based regression data).

## Skills routing (use the nearest one)
- Feature/spec flow: `workflow-openspec-sdd`
- Small non-OpenSpec plan (bugfix/refactor): `workflow-create-plan` (escalate to OpenSpec if contract/DB/security/module boundary/non-trivial)
- Execute one plan phase/task (stop for review): `workflow-implement-plan-phase`
- Commit message (Conventional Commit + co-author): `workflow-git-commit`
- Pull request text/evidence/rollback: `workflow-create-pull-request`
- Turn one convention into deterministic guardrail: `workflow-create-rule`
- Audit/enforce conventions & patterns: `workflow-deterministify`
- Fix PR/CI failures (watch logs, minimal fix, verify, re-watch): `workflow-fix-ci`
- Clean session handoff (verify/PR/CI/worktrees/backlog): `workflow-landing-plane`
- Architecture diagrams/one-page visual summaries: `workflow-architecture-diagrams`
- Frontend Angular/UI: `frontend-angular-feature`
- Frontend unit/component tests (Vitest): `frontend-unit-testing`
- E2E (Playwright): `qa-e2e`
- Backend Spring Boot: `backend-spring-boot`
- Modular architecture (Spring Modulith + ArchUnit): `backend-modular-architecture`
- Security (Spring Security/JWT): `backend-spring-security`
- OWASP security review (agentic, evidence-based): `security-owasp-api-review`, `security-owasp-code-review`, `security-owasp-sca-secrets`, `security-owasp-mcp-agent` (reports in `docs/security/reviews/`)
- Persistence JPA/Specifications: `backend-persistence`
- DB migrations (Flyway): `backend-db-migrations`
- PostgreSQL DBA/ops: `infra-database`
- Backend testing (JUnit/Mockito/Testcontainers): `backend-testing`
- Load/performance smoke (Gatling, optional): `qa-load-gatling`
- Maven/verify gate: `backend-maven-quality-gate`
- Local infra/CI/delivery: `infra-docker-compose`, `infra-github-actions-ci`, `infra-neon-setup`, `infra-vercel-setup`

## Skill naming convention
- Format: `<scope>-<domain/tech>-<purpose>` (kebab-case). Folder name = frontmatter `name`.
- Scopes: `workflow-*`, `frontend-*`, `backend-*`, `qa-*`, `infra-*`.
- Name must be descriptive (no ambiguous names like `testing`); description must state **what + when to use**.
- Prefer stable domain names; include tech when it disambiguates (e.g. `backend-spring-security`, `infra-github-actions-ci`).

## Language policy (agentic/context/harness)
- **Operational agentic layer in English**: AGENTS.md*, .agents/skills/*/SKILL.md, .github/copilot-instructions.md, REVIEW.md, and agent/workflow instructions/checklists.
- **Domain/decision human layer may be Spanish**: docs/adr/*, domain/process docs, and OpenSpec spec content when domain clarity benefits. This is an explicit exception for openspec/project.md and OpenSpec specs: they may contain Spanish by domain convention, but operational agentic instructions remain English.
- Avoid mixed-language prose inside the same operational artifact; keep canonical technical terms in English when needed (If-Match, ETag, ProblemDetail, etc.).
## Maintenance rules

- Prefer updating the nearest `AGENTS.md` or skill over adding global prompt text.
- Skills must keep valid YAML frontmatter (`name`, `description`) and match folder name. Format aligned with Agent Skills spec: https://agentskills.io/specification (validated by `scripts/check-agent-skills.mjs`).
- Do not duplicate policy across files; link to the source of truth.
- When adding a new guardrail, also add: spec/task, test/check, and doc note.
- No `memory.md` file: persistent context lives in `AGENTS.md`, `openspec/`, `docs/adr/`, and skills.
- Visual regression (UI): Playwright snapshots in `e2e/tests/visual.spec.ts` gated by `VISUAL_SNAPSHOTS=1`; baselines in `e2e/tests/visual.spec.ts-snapshots/`. CI compares on deterministic Linux; baselines update only on-demand (`--update-snapshots`) with human review (never auto-update in normal CI).

## Harness phases (OpenSpec 002)

- Phase A: Maven/verify hardening (enforcer, surefire/failsafe, SpotBugs/FindSecBugs, PMD, JaCoCo).
- Phase B: Spring Java Format + no-`var` guard.
- Phase C: Lombok limited policy + JPA static metamodel.
- Phase D: agent config/skills/docs alignment.
- Phase E: frontend/Angular equivalent guardrails.
- Phase V2: behavior/security tests, mutation testing, SBOM/SCA, frontend coverage/a11y smoke.

## Official skills baseline
- Custom skills in `.agents/skills` are the repo delta (rules/conventions specific to ShopStack).
- Official Angular skills (angular-developer, ngular-new-app) and Playwright best-practices are external baselines: install/use them in the agent environment when needed, but do not duplicate their generic content in custom skills.
- SivaLabs agent skills (external, optional): `spring-boot`, `spring-modulith-verifier`, `java-code-review` from https://github.com/sivaprasadreddy/sivalabs-agent-skills. Useful as portable Spring/Modulith baselines; install on demand (`npx skills add https://github.com/sivaprasadreddy/sivalabs-agent-skills --skill spring-boot`). Keep ShopStack rules as the source of truth when they differ.
- References: https://angular.dev/ai/develop-with-ai, https://angular.dev/assets/context/best-practices.md, https://angular.dev/ai/agent-skills, https://playwright.dev/docs/test-agents.

## External best-practice baselines (skills/docs)
- Angular: https://angular.dev/ai/develop-with-ai | https://angular.dev/assets/context/best-practices.md | https://angular.dev/ai/agent-skills
- Playwright: https://playwright.dev/docs/test-agents | https://github.com/currents-dev/playwright-best-practices-skill
- Spring Boot: https://spring.io/projects/spring-boot | https://docs.spring.io/spring-boot/
- Rule: install/use official skills as external baseline when useful; keep custom skills as ShopStack-specific delta (no duplication).

## UB-mode mapping (adopted)
- Source: https://github.com/unclebob/ub-mode (discipline/baseline)
- CRAP (practical) -> JaCoCo coverage gate + PMD Cyclomatic/Cognitive complexity rules
- Dryer -> PMD CPD (`cpd-check`)
- Mutator -> PIT (`pitest-maven`, mutation profile)
- Methodology -> `.agents/skills/workflow-ub-discipline/SKILL.md` (adapted to Java/Maven/Spring Boot/Angular)

## Lombok convention (Java)
- Allowed: `@Slf4j`, `@RequiredArgsConstructor` (simple DI only), `@Getter`.
- JPA entities: use `@Getter` + `@NoArgsConstructor(access = AccessLevel.PROTECTED)`; keep domain methods for mutations (no class-wide `@Setter`).
- Forbidden on JPA entities: `@Data`, `@Value` (Lombok), `@Builder`, `@AllArgsConstructor`, `@EqualsAndHashCode`, `@ToString`.
- Do not use Lombok when constructor has `@Value`/custom logic.

## Load/performance (optional standard)
- Tool: Gatling (Java DSL) in `gatling-tests/` (separate Maven module).
- Status: optional, **not** part of `pnpm verify` / PR gate; accepted pre-release smoke standard.
- Example: `com.shopstack.perf.CatalogBrowseSimulation` (login + catalog browse + detail + cart).
- Skill: `.agents/skills/qa-load-gatling/SKILL.md` (repo delta).
- Official baseline: https://github.com/gatling/gatling-ai-extensions (bootstrap/detect/build-tools skills) + Gatling docs.

## Test naming policy (Maven Surefire/Failsafe)
- `*Test` / `*Tests`: unit tests and fast Spring slice tests (`@WebMvcTest`, plain JUnit/Mockito) -> **Surefire** (`mvn test`).
- `*IT` / `*ITCase`: integration tests with Spring context + external infra/Testcontainers (`@SpringBootTest`, `@ApplicationModuleTest`, `@DataJpaTest`, security/MCP context tests) -> **Failsafe** (`mvn verify`).
- Do not name integration-context tests `*Test`; do not name pure unit tests `*IT`.

## Identifiers
- Use UUIDv7 (RFC 9562, time-ordered) for new entity IDs via `com.shopstack.shared.util.Uuids.v7()`.
- Do not use `UUID.randomUUID()` (v4) for persisted identifiers; v7 improves index locality/sortability.

## Persistence / audit
- Entities extend `com.shopstack.shared.domain.BaseEntity` (createdAt/updatedAt/createdBy/updatedBy + `@Version`).
- JPA auditing is enabled via `PersistenceConfig` (`AuditorAware<UUID>` from SecurityContext; fallback `SystemActors.SYSTEM_USER_ID` when no authenticated user).
- Do not use manual `@PrePersist/@PreUpdate` timestamp code for BaseEntity fields.
- Schema-per-module: DB schemas `identity/catalog/cart/orders/payments/notifications` + `events` (Modulith outbox). Entities use `@Table(name=..., schema="<module>")`. Flyway owns DDL (V1-V9 legacy root + V10 move + new migrations in `db/migration/<module>/` or `__root/`; versions globally unique). `spring.modulith.events.jdbc.schema=events`, schema-init disabled.

## Security
- Role hierarchy enabled: `ROLE_ADMIN > ROLE_USER` (`RoleHierarchy` bean, `UserRole.roleHierarchy()`).
- Controllers may use `ResponseEntity` when needed (Location/headers/status control); otherwise DTO is fine.

## Format convention (single source)
- Java: Spring Java Format via Spotless (`spotless:check` / `spotless:apply`).
- Maven POM: Spotless `sortPom`.
- Frontend: Prettier (`format:check` / `format`).
- Gate: `pnpm verify` runs backend Spotless+Checkstyle and frontend `format:check`.

## Mapping convention
- Default: manual mappers (pure, explicit, in application layer) for Entity <-> DTO/snapshot.
- If the agent detects mapping volume/complexity is high (many DTOs, nested mappings, repetitive update/patch mapping), propose adopting MapStruct (annotation processor, generated mappers) instead of continuing manual boilerplate.



## Pre-push / PR gate (agent harness)

- Before every push or PR update run `pnpm verify` on the final working tree and confirm exit code 0. Targeted tests are useful but **do not replace** the full gate (global JaCoCo/SpotBugs/PMD/Checkstyle/OpenAPI drift/frontend build).
- If CI fails, inspect logs (`gh run view --log-failed <run-id>`), fix root cause, rerun `pnpm verify`, then push.
- For production/runtime bugs, reproduce locally first when feasible (same env vars/profile/token shape/request path) before guessing; once the root cause is clear, add a regression test and rerun the gate.
- Do not bump GitHub Actions major versions manually from ad-hoc API lookups during a feature PR. Prefer Dependabot PRs for routine action bumps; if a manual bump is required (e.g. Node runtime deprecation), pick the minimal compatible version, pin by full SHA, review release notes, and run CI.
- Commits: use `workflow-git-commit` (Conventional Commit + Co-Authored-By when an agent participated). PRs: use `workflow-create-pull-request` (evidence/verification/rollback). Execute work one phase at a time with `workflow-implement-plan-phase` (OpenSpec `tasks.md` first). Fix red PR checks with `workflow-fix-ci`; close sessions with `workflow-landing-plane`.

### PR CI loop (deterministic)

After every push/PR update, run this loop until all required checks are green:

1. `git push` (or update PR) only after local `pnpm verify` exits 0.
2. Watch checks: `node scripts/pr-watch.mjs <pr>` (or `gh pr checks <pr> --watch --interval 15`).
3. If a check fails: fetch logs (`node scripts/pr-watch.mjs <pr> --logs` or `gh run view <run-id> --log-failed`), identify root cause, fix code/config (no gate weakening), rerun `pnpm verify` (exit 0), commit, push.
4. Repeat from step 2 until all required checks pass. Do not merge with red/pending required checks.
5. For Sonar quality-gate failures, inspect PR issues (`SonarCloud/SonarQube MCP`) and fix the reported issues before re-pushing.

### Auth/session regression rule (learned)

- Do not accept mocked-only coverage for auth flows that cross security filter chain + persistence + HTTP. Add a real integration test (`@SpringBootTest` + `@AutoConfigureMockMvc` + Testcontainers) using the real auth mechanism (JWT/cookie/session/OIDC callback path as applicable).
- Per-request auth/session DB lookups must be read-only. Never mutate a versioned entity on the hot auth path (e.g. `touch()` on `@Version` `web_sessions`) because parallel SPA requests will conflict with optimistic locking.
- For any new session/cookie auth, include a parallel-request regression test with the same credential/session.

## SonarQube (MCP + CI/CLI)

Project decision (ShopStack): **MCP for agent queries + CI/CLI for analysis**.
- **MCP (agent runtime, default for reading Sonar data):** `sonarqube-mcp-server` configured in project `opencode.json` and `.codex/config.toml` (`enabled: false` by default; enable per session when needed). Use it to read issues, quality gate, measures, hotspots, and rule details for the bound project.
  - Auth: provide `SONARQUBE_TOKEN` via environment (never commit tokens/values). Optional `SONARQUBE_ORG`/URL are already pinned for this project.
  - Project binding: SonarCloud org `mmacho`, project key `mmacho_ecommerce` (`https://sonarcloud.io`).
  - Agent workflow: after a PR/push, check SonarCloud/Sonar MCP issues for the analyzed branch/PR; fix root cause; rerun local gate; only treat as resolved after a new scan reports it clean.
- **CI/CLI (source of truth for analysis):** GitHub Actions Sonar workflow (`.github/workflows/sonar.yml`) runs analysis; local/manual runs use `pnpm sonar:hosted` (or `pnpm sonar:local`) with env token. Do not replace scans with MCP.
- **Agent plugins/skills (best-practice layer):** SonarSource `sonarqube-agent-plugins`/SonarQube MCP docs can inform agent prompts/skills, but do not install or trust plugins blindly. Keep project instructions minimal: no secrets, fixed project key, confirm issue status after scan, avoid noisy bulk refactors unrelated to the reported rule.

## CodeGraph

- Purpose: local code-intelligence graph (symbols/call paths/impact) for faster, evidence-based navigation.
- MCP/config: `codegraph` is configured in `opencode.json` and `.codex/config.toml` (`codegraph serve --mcp`).
- Local setup (maintainer action): `codegraph init .` (first time) or `codegraph index .` (refresh). `.codegraph/` is gitignored.
- Agent usage: when `.codegraph/` exists, prefer `codegraph explore "<symbol or question>"` / `codegraph node "<symbol|file>"` before broad grep/read loops. If missing, use normal search/read tools (do not guess).
- Source: https://github.com/colbymchenry/codegraph

## Agentic evals (minimal)

- Deterministic smoke check: `node scripts/check-agentic-config.mjs` (config/docs/gitignore/golden-pack invariants). Runs in `pnpm verify` and in `ci-agentic.yml` when agentic config/docs/evals change.
- Golden tasks: `evals/agentic/golden-tasks.json` (representative tasks + pass/fail rubrics). Use for regression when changing AGENTS/skills/MCP config; convert real failures into deterministic guardrails (test/script/rule), not prompt bloat.
- Scope rule: keep evals small and signal-rich; avoid LLM-judge/benchmark infrastructure unless a real repeated failure justifies it.

## Behavior harness (critical flows)

- Pattern (Fowler/Jain): independent oracle (OpenSpec/contract/examples) + executable sensor (test/gate) + no gate weakening.
- For critical flows (auth, cart/checkout, payments/webhooks, MCP), add real-chain `*IT` (HTTP + security + DB/Testcontainers) with happy path + negative matrix (`400/401/403/404/409/412/428` as applicable).
- Do not let the implementing agent redefine the oracle to fit the code; spec/expectation changes require explicit justification.
- Active F1: `openspec/changes/2027-01-02-014-behavior-harness-cart-checkout/` (Cart/Checkout first, Auth/session next).

## Chrome DevTools MCP (browser debugging)
- MCP: chrome-devtools-mcp (`npx -y chrome-devtools-mcp@latest`), configured per-project in opencode.json and .codex/config.toml (do not install globally unless requested).
- Use for: reproducing UI bugs, inspecting network/console, checking 401/CORS/preflight, verifying deployed flows, taking snapshots/screenshots.
- Safety: never paste or log secrets/tokens/passwords. When login is required, let the human complete credentials in the controlled browser; inspect only non-sensitive claims (iss/aud/exp/scope) when debugging JWT issues.
- Prefer `take_snapshot` for structure, `list_network_requests`/`get_network_request` for API debugging (avoid exposing Authorization headers in shared logs), and `list_console_messages` for runtime errors.
- Source: https://github.com/ChromeDevTools/chrome-devtools-mcp
