# Frontend Agent Guide (Angular 22)

Read the root `AGENTS.md` first. This file adds frontend-specific constraints.

## Official Angular resources

- Angular MCP server: `npx @angular/cli mcp` (registered in `opencode.json` and `.codex/config.toml`).
- Official context: <https://angular.dev/llms.txt> and <https://angular.dev/llms-full.txt>.
- Official agent skills (`angular-developer`, `angular-new-app`) are maintained by the Angular
  team. Install them from Angular's agent-skills distribution instead of vendoring copies here.
  This repo's own equivalent lives in `.agents/skills/angular-modern-feature/`.

## Style rules

- Standalone components, no NgModules. Always `ChangeDetectionStrategy.OnPush`.
- State with signals (`signal`, `computed`). Use `effect` sparingly and never for derived state.
- Reactive reads: `httpResource` / `resource`. One-shot writes: `HttpClient` inside services.
- Templates use `@if`, `@for (item of items; track item.id)`, `@switch`.
- Signal Forms (`@angular/forms/signals`: `form`, `FormField`, `required`, `email`, `submit`)
  for form state. Avoid template-driven forms in new code.
- Inject with `inject()`, not constructor injection, in new code.
- `strict` TypeScript. No `any`; use generated OpenAPI types from `core/api/models.ts`.
- Never edit `core/api/schema.d.ts` by hand: `pnpm --filter frontend gen:api`.

## API contract

The backend's `apps/backend/openapi.json` is the source of truth. Workflow after an endpoint
change:

```bash
# 1. regenerate the contract from the backend tests
cd apps/backend && ./mvnw test -Dtest=OpenApiSnapshotTests
# 2. copy target/openapi.json over openapi.json, then:
pnpm --filter frontend gen:api
```

`scripts/check-openapi-drift.mjs` fails CI when the generated client and the contract differ.

## Accessibility & UX baseline

- Semantic HTML (`nav`, `main`, `section`, `label`, `button`), visible focus states.
- ARIA only when semantics are not enough (`aria-live` for async states, `aria-label` for icon
  buttons). Every async state has a text alternative.
- Stable `data-testid` attributes for E2E selectors; never select by CSS class.

## Budgets & quality gates

`angular.json` budgets are strict (initial 300 kB warn / 450 kB error). Do not raise them to fit
a dependency: prefer lazy routes, tree-shakable imports and smaller libraries.

```bash
pnpm --filter frontend lint
pnpm --filter frontend typecheck
pnpm --filter frontend exec ng test --watch=false
pnpm --filter frontend build
```
