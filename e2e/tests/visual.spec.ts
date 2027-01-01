import { expect, test } from '@playwright/test';

test.describe('Visual regression (storefront)', () => {
  test.skip(!process.env['VISUAL_SNAPSHOTS'], 'Set VISUAL_SNAPSHOTS=1 to run visual snapshots');

  test('catalog desktop', async ({ page }) => {
    await page.goto('/catalog');
    await expect(page.getByTestId('product-card').first()).toBeVisible();
    await expect(page).toHaveScreenshot('catalog-desktop.png', { fullPage: true, maxDiffPixelRatio: 0.02 });
  });

  test('login desktop', async ({ page }) => {
    await page.goto('/login');
    await expect(page.getByTestId('login-submit')).toBeVisible();
    await expect(page).toHaveScreenshot('login-desktop.png', { fullPage: true, maxDiffPixelRatio: 0.02 });
  });
});
