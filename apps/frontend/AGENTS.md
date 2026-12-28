# Frontend Agent Guide (Angular 22)

Read the root `AGENTS.md` first. This file adds frontend-specific constraints.

## Project structure

```text
src/app/
  core/      # app-wide infrastructure: api client/types, auth, http interceptors, config, shared stores
  features/  # route-level features/pages (catalog, cart, checkout, orders, notifications, auth, etc.)
  shared/    # reusable UI/pipes/helpers with no feature ownership
```

- Keep HTTP calls in `core/*` services/stores, not inside page templates.
- Feature folders own route/page behavior; move only truly reusable pieces to `shared/`.

## Angular conventions

- Standalone components only (no NgModules). Use Angular 22 control flow (`@if`, `@for`, `@switch`).
- State is signal-first: `signal`, `computed`, `input`, `output`. Use `effect` sparingly and never for derived state.
- Reads: prefer `httpResource` / `resource` for reactive data loading. Writes: `HttpClient` in `core` services, returning `Observable` and updating signal state on success.
- Inject dependencies with `inject()` in new code (no constructor injection).
- Use `@Service()` for singleton services when appropriate; keep services small and focused.
- Keep change detection predictable (signals + Angular 22 defaults). Do not add redundant `ChangeDetectionStrategy.OnPush` boilerplate unless there is a measured/specific reason.
- Prefer typed reactive forms / Signal Forms (`@angular/forms/signals`: `form`, `FormField`, validators, `submit`) for new forms. Avoid template-driven forms in new code.
- TypeScript is `strict`. No `any`; use `unknown` + narrowing when needed.

## API contract and generated types

- Backend OpenAPI is the source of truth: `apps/backend/openapi.json`.
- `src/app/core/api/schema.d.ts` is generated — never edit it by hand.
- `src/app/core/api/models.ts` contains intentional aliases/helpers over generated schemas (including `ProblemDetail`); edit it only when the API contract changes.
- Regenerate after backend contract changes:

```bash
# 1) regenerate backend OpenAPI snapshot
cd apps/backend && ./mvnw.cmd -B -ntp verify -Dit.test=OpenApiSnapshotIT -Dsurefire.skip=true -Djacoco.skip=true
# 2) copy target/openapi.json over apps/backend/openapi.json, then:
pnpm --filter frontend gen:api
```

- `scripts/check-openapi-drift.mjs` fails CI on contract drift.
- `scripts/check-frontend-prod-api.mjs` guards production `apiBaseUrl` config; keep it green.

## HTTP / error / versioning rules

- Use `apiUrl(...)`/shared API helpers; do not scatter hardcoded backend URLs.
- Backend errors follow RFC 9457 `ProblemDetail` (`title/detail/status/code/correlationId/errors`). Map them to clear UI messages; never show raw stack traces/internal dumps.
- For versioned mutations, send `If-Match` with the quoted version from the same resource version source used by the UI (e.g. cart/order version). Handle missing/stale version flows explicitly.
- Handle auth and precondition failures predictably: `401` -> re-auth flow, `403` -> forbidden state, `412` -> refresh/retry UX, `428` -> client bug/missing precondition (fix code).
- Do not log secrets/tokens to the console.

## Accessibility and UX

- Use semantic HTML first (`main`, `nav`, `section`, `button`, `label`, etc.).
- Keep visible focus styles; do not remove outlines without an accessible replacement.
- Use ARIA only when semantics are insufficient (`aria-live` for async status, labels for icon-only controls).
- Every async/loading/empty/error state needs a text alternative.
- Use stable `data-testid` attributes for E2E selectors; never select by CSS class.

## Testing and gates

- Unit/component tests use Vitest + Angular TestBed (`*.spec.ts` next to the code).
- Prefer behavior-focused tests (rendered output, user interaction, HTTP calls/errors) over implementation details.
- Run the narrowest relevant tests, then frontend gates:

```bash
pnpm --filter frontend lint
pnpm --filter frontend typecheck
pnpm --filter frontend exec ng test --watch=false --coverage
pnpm --filter frontend build
```

- Coverage threshold is enforced (>=80%). Do not lower it.
- Keep `pnpm verify` green (includes frontend lint/typecheck/test/build, OpenAPI drift, prod `apiBaseUrl` guard).

## Performance

- Respect `angular.json` budgets (initial 300kB warn / 450kB error). Do not raise budgets to hide regressions.
- Prefer lazy routes, tree-shakable imports, and small focused dependencies.