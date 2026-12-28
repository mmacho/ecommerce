import AxeBuilder from '@axe-core/playwright';
import { expect, test } from '@playwright/test';

test.describe('Smoke a11y storefront', () => {
  test('home page exposes main landmarks and keyboard focus', async ({ page }) => {
    await page.goto('/');

    await expect(page.getByRole('navigation')).toBeVisible();
    await expect(page.getByRole('main')).toBeVisible();
    await expect(page.getByRole('link', { name: /catalogo|catálogo/i })).toBeVisible();

    await page.keyboard.press('Tab');
    const focused = page.locator(':focus');
    await expect(focused).toBeVisible();
  });

  test('catalog page has no serious axe violations', async ({ page }) => {
    await page.goto('/catalog');
    await expect(page.getByTestId('product-card').first()).toBeVisible();

    const results = await new AxeBuilder({ page })
      .include('main')
      .disableRules(['color-contrast']) // smoke: color tokens are managed by design system; keep deterministic
      .analyze();

    const serious = results.violations.filter((v) =>
      ['serious', 'critical'].includes(v.impact ?? ''),
    );
    expect(serious, JSON.stringify(serious, null, 2)).toEqual([]);
  });
});
