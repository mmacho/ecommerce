---
name: frontend-unit-testing
description: Write frontend unit/component tests in this repo (Angular 22, Vitest 4, @angular/build:unit-test, TestBed). Use when testing components, services, pipes, utilities, adding coverage, or fixing frontend unit test failures.
---

# Frontend Unit Testing (ShopStack) - 10/10 baseline

## Official references (source of truth)
- Angular testing: https://angular.dev/guide/testing
- Angular testing components/services: https://angular.dev/guide/testing/components-scenarios and https://angular.dev/guide/testing/services
- Angular HTTP testing: https://angular.dev/guide/http/testing
- Vitest guide: https://vitest.dev/guide/
- Vitest mocking: https://vitest.dev/guide/mocking
- Vitest coverage: https://vitest.dev/guide/coverage

Agentic note: no official Vitest/Angular "agent skill" is vendored in-repo beyond this skill; Angular official agent skills (`angular-developer`) are available via https://angular.dev/ai/agent-skills. Angular CLI MCP is configured in `.opencode/opencode.json`/`.codex/config.toml`.

## Stack reality (this repo)
- Angular 22 + Vitest 4 + jsdom, runner: `@angular/build:unit-test` (`apps/frontend/angular.json`).
- Scripts: `pnpm --filter frontend exec ng test --watch=false` / `--coverage`.
- Coverage thresholds are configured in `angular.json` (statements/branches/functions/lines 80). Do not lower.

## What to test (smallest useful slice)
- **Pure unit** (pipes/utils/pure functions): no TestBed when it adds no value.
- **Component/service integration (TestBed)**: inputs/outputs, template rendering, loading/empty/error/success, user interaction, navigation, HTTP calls.
- **Not E2E here**: critical flows go to Playwright (`qa-e2e` skill).

## Patterns (best practices)
- AAA / Arrange-Act-Assert. One behavior per test; name tests by behavior (`it('shows error when ...')`).
- Deterministic: no real network, no uncontrolled real clock, no order dependence.
- Isolate stateful services: `TestBed.resetTestingModule()` in `beforeEach` (or provide a fresh instance) so cached/singleton state (`initPromise`, signals, mocks) doesn't leak across tests. Flaky-pass locally / fail-in-CI is a bug.
- After async/signal changes: `await fixture.whenStable()`; `fixture.detectChanges()` only when needed.
- Assert observable behavior (text, role, `data-testid`, rendered attribute/state), not irrelevant private internals.
- HTTP: `provideHttpClient()` + `provideHttpClientTesting()`; inject `HttpTestingController`; verify request method/url/body; `flush()`/`error()`; cover success and error; `httpMock.verify()` in `afterEach`.
- `httpResource/resource`: cover loading/error/value and refresh (`reload`) when applicable.
- Signal Forms: validate initial state, touched/invalid, displayed errors, valid/invalid submit, disabled while submitting.
- Router: `provideRouter` / RouterTestingHarness or stubs; do not navigate to real network.
- Mocks: typed `vi.fn()` / `vi.spyOn()`; clean/restore (`vi.restoreAllMocks()` or config). No `any`.
- Observable accessibility: labels, roles, focus/keyboard interactions when they are part of behavior.

## Anti-patterns
- No sleeps (`setTimeout`) to synchronize; use `whenStable`/await/`vi.useFakeTimers()` only when time is the behavior.
- No fragile asserts on irrelevant CSS structure or giant snapshots as the only assertion.
- Do not depend on internal implementation (irrelevant private signals) when observable behavior is enough.
- Do not lower thresholds or disable rules.

## Commands
```bash
pnpm --filter frontend exec ng test --watch=false
pnpm --filter frontend exec ng test --watch=false --coverage
pnpm verify
```

## Checklist
- [ ] correct slice  [ ] deterministic  [ ] no real network  [ ] loading/error/success covered when applicable  [ ] asserts by observable/a11y behavior  [ ] typed and clean mocks  [ ] coverage respected
