---
name: qa-e2e
description: Write or debug end-to-end tests for this repo (Playwright). Use when adding critical UI flows, page objects, fixtures, traces, a11y smoke checks, or CI E2E failures.
---

# Playwright E2E (ShopStack) — 10/10 baseline

## Official references (source of truth)
- Playwright docs: https://playwright.dev/docs/intro
- Best practices: https://playwright.dev/docs/best-practices
- Locators: https://playwright.dev/docs/locators
- Assertions / web-first: https://playwright.dev/docs/test-assertions
- Fixtures: https://playwright.dev/docs/test-fixtures
- Page object model: https://playwright.dev/docs/pom
- Trace viewer / debugging: https://playwright.dev/docs/trace-viewer
- CI: https://playwright.dev/docs/ci
- Test agents (optional): https://playwright.dev/docs/test-agents
- Accessibility testing: https://playwright.dev/docs/accessibility-testing

External baseline (delta only): https://github.com/currents-dev/playwright-best-practices-skill

## MCP / agentic config (this repo)
- **Playwright MCP** is configured in `.codex/config.toml` (`npx -y @playwright/mcp@latest --headless`). Use it for browser-driven inspection/debugging when helpful; keep tests deterministic and committed as Playwright specs.
- Prefer stable `data-testid`/role/label locators over MCP-recorded brittle selectors.

## Repo structure
```
e2e/
  playwright.config.ts
  fixtures/test.ts        # extended test + signedInCustomer + page objects
  fixtures/api.ts         # API assertions (stock/side effects)
  pages/*.page.ts         # Page Object Model
  tests/*.spec.ts         # one user journey per file
```

## Config rules (current)
- `baseURL` from `E2E_BASE_URL` (default `http://localhost:4200`); API via `E2E_API_URL`.
- Shared DB => `fullyParallel: false`, `workers: 1` (deterministic stock assertions).
- CI: retries=2, `forbidOnly`, GitHub+HTML+JUnit reporters, trace on first retry, screenshot/video on failure.
- Playwright owns frontend webServer; backend must already be running (`/actuator/health`).

## Test rules (best practices)
- Web-first assertions only: `await expect(locator)...`, `expect.poll(...)`. No `waitForTimeout`/sleeps.
- Locators by role/label/testid (`getByRole`, `getByLabel`, `getByTestId`); never CSS/XPath tied to layout.
- One journey per test. Setup via fixtures (`signedInCustomer` registers a fresh user). No dependency on seeded accounts.
- Unique data per test (`Date.now()` + random). Assert deltas/visible outcomes, not brittle absolute global state.
- POM: locators + intent methods in page objects; assertions in tests.
- Verify UI + server side effects when valuable (e.g. stock via API request).
- Use `test.skip(condition, reason)` with actionable reason for env preconditions.
- No `networkidle` waits; wait for concrete UI state.
- A11y smoke: `@axe-core/playwright` for serious/critical violations on key pages.

## Debugging
```bash
pnpm --filter @shopstack/e2e test
pnpm --filter @shopstack/e2e test -- --grep "pago rechazado"
pnpm --filter @shopstack/e2e test:ui
pnpm --filter @shopstack/e2e report
pnpm --filter @shopstack/e2e exec playwright show-trace <path>
```
Check backend health before blaming tests: `http://localhost:8080/actuator/health`.

## Visual regression (snapshots)
- Purpose: catch unintended visual regressions (agent/human CSS/layout changes). Complements functional E2E + a11y; does not replace them.
- Compare in CI on a deterministic environment (Linux runner/container, fixed viewport/data/fonts, animations reduced). **Never auto-update baselines in normal CI.**
- Update baselines only on demand (manual `workflow_dispatch` or local `--update-snapshots`) and review+commit image diffs consciously.
- Keep a few stable, high-value pages/states. Use a small tolerance (e.g. `maxDiffPixelRatio`) for anti-aliasing only.
- This repo: `e2e/tests/visual.spec.ts` gated by `VISUAL_SNAPSHOTS=1`; baselines in `e2e/tests/visual.spec.ts-snapshots/` (prefer Linux CI baselines).
- Intentional UI change => snapshot fails => review visual diff => regenerate baseline deliberately.

## Checklist
[ ] POM + stable locators  [ ] fresh fixture/user  [ ] web-first assertions  [ ] no sleeps/networkidle  [ ] UI+side effect when relevant  [ ] empty/error state  [ ] a11y considered  [ ] traces/artifacts on failure  [ ] visual snapshot when stable UI page matters  [ ] passes in CI
