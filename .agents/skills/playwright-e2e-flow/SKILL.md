---
name: playwright-e2e-flow
description: Write resilient Playwright E2E flows in this repo. Use when adding or debugging end-to-end tests, page objects, fixtures or CI artifact settings for the storefront and checkout.
---

# Playwright E2E flow

## Structure

```
e2e/
  playwright.config.ts
  fixtures/test.ts        # extended test + signedInCustomer
  fixtures/api.ts         # API assertions (stock, etc.)
  pages/*.page.ts         # Page Object Model
  tests/*.spec.ts         # one user journey per file
```

## Page Object Model

```ts
export class CartPage {
  constructor(private readonly page: Page) {}
  line(name: string): Locator {
    return this.page.getByTestId('cart-line').filter({ hasText: name });
  }
  async increase(name: string): Promise<void> {
    await this.line(name).getByTestId('qty-plus').click();
  }
}
```

- Locators live in page objects, assertions in tests.
- Select by role/label/testid. Never by CSS class or DOM position.
- Methods describe user intent (`goToCheckout`), not clicks (`clickButton2`).
- Return locators for assertions, not raw HTML.

## Test rules

- Web-first assertions only: `await expect(locator).toBeVisible()`, `toHaveText`,
  `expect.poll(...)`. No `waitForTimeout` / sleeps.
- One journey per test; setup through fixtures (`signedInCustomer` registers a fresh user).
- Unique data per test (`Date.now()` + random suffix) because the database is shared.
- Workers = 1 when tests mutate stock; assert deltas, not absolute values.
- `test.skip(condition, reason)` with an actionable message for environment prerequisites.
- Verify both UI and side effects when possible (API stock check via `request`).
- Deterministic status codes for failures: a declined payment is `PAYMENT_FAILED`, not "something".

## Debugging

```bash
pnpm --filter @shopstack/e2e test -- --grep "pago rechazado"
pnpm --filter @shopstack/e2e test:ui
pnpm --filter @shopstack/e2e report
```

- `trace: on-first-retry`, `screenshot: only-on-failure`, `video` in CI only.
- Open a trace: `pnpm --filter @shopstack/e2e exec playwright show-trace <path>`.
- If the backend is not ready, the failure is a 502/ERR_CONNECTION_REFUSED: check
  `http://localhost:8080/actuator/health` before blaming the test.

## Checklist

```
[ ] page object + data-testid
[ ] fresh user fixture, unique data
[ ] web-first assertions, no sleeps
[ ] UI + server side effect asserted
[ ] empty/error state covered
[ ] trace/video only on failure (CI)
[ ] report uploaded in CI
```
