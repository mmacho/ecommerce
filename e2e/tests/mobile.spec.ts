import { expect, test } from '@playwright/test';

test.describe('Mobile smoke', () => {
  test('catalog is usable on mobile viewport', async ({ page }) => {
    await page.goto('/catalog');
    await expect(page.getByTestId('product-card').first()).toBeVisible();
    await expect(page.getByTestId('catalog-search')).toBeVisible();
    await expect(page.getByRole('navigation', { name: /navegación principal/i })).toBeVisible();

    // no horizontal overflow
    const hasOverflow = await page.evaluate(() => {
      const el = document.documentElement;
      return el.scrollWidth > el.clientWidth + 2;
    });
    expect(hasOverflow).toBe(false);
  });

  test('login page is usable on mobile viewport', async ({ page }) => {
    await page.goto('/login');
    await expect(page.getByTestId('login-submit')).toBeVisible();
    const hasOverflow = await page.evaluate(() => {
      const el = document.documentElement;
      return el.scrollWidth > el.clientWidth + 2;
    });
    expect(hasOverflow).toBe(false);
  });
});
