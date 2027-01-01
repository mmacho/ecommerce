import AxeBuilder from '@axe-core/playwright';
import { expect, test } from '../fixtures/test';

test.describe('Smoke a11y storefront', () => {
  test('home page exposes main landmarks and keyboard focus', async ({ page }) => {
    await page.goto('/');

    await expect(page.getByRole('navigation', { name: /navegación principal/i })).toBeVisible();
    await expect(page.getByRole('main')).toBeVisible();
    await expect(page.getByRole('link', { name: /catálogo/i }).first()).toBeVisible();

    await page.keyboard.press('Tab');
    const focused = page.locator(':focus');
    await expect(focused).toBeVisible();
  });

  test('catalog page has no serious/critical axe violations', async ({ page }) => {
    await page.goto('/catalog');
    await expect(page.getByTestId('product-card').first()).toBeVisible();

    const results = await new AxeBuilder({ page }).include('main').analyze();
    const serious = results.violations.filter((v) =>
      ['serious', 'critical'].includes(v.impact ?? ''),
    );
    expect(serious, JSON.stringify(serious, null, 2)).toEqual([]);
  });

  test('login page has no serious/critical axe violations', async ({ page }) => {
    await page.goto('/login');
    await expect(page.getByTestId('login-submit')).toBeVisible();

    const results = await new AxeBuilder({ page }).include('main').analyze();
    const serious = results.violations.filter((v) =>
      ['serious', 'critical'].includes(v.impact ?? ''),
    );
    expect(serious, JSON.stringify(serious, null, 2)).toEqual([]);
  });

  test('cart page (authenticated, empty) has no serious/critical axe violations', async ({
    page,
    signedInCustomer: _customer,
  }) => {
    await page.goto('/cart');
    await expect(page.getByTestId('cart-empty')).toBeVisible();

    const results = await new AxeBuilder({ page }).include('main').analyze();
    const serious = results.violations.filter((v) =>
      ['serious', 'critical'].includes(v.impact ?? ''),
    );
    expect(serious, JSON.stringify(serious, null, 2)).toEqual([]);
  });

  test('notifications page (authenticated, empty) has no serious/critical axe violations', async ({
    page,
    signedInCustomer: _customer,
  }) => {
    await page.goto('/notifications');
    await expect(page.getByTestId('notifications-empty')).toBeVisible();

    const results = await new AxeBuilder({ page }).include('main').analyze();
    const serious = results.violations.filter((v) =>
      ['serious', 'critical'].includes(v.impact ?? ''),
    );
    expect(serious, JSON.stringify(serious, null, 2)).toEqual([]);
  });

  test('checkout page (authenticated, empty cart) has no serious/critical axe violations', async ({
    page,
    signedInCustomer: _customer,
  }) => {
    await page.goto('/checkout');
    await expect(page.getByTestId('create-order')).toBeVisible();

    const results = await new AxeBuilder({ page }).include('main').analyze();
    const serious = results.violations.filter((v) =>
      ['serious', 'critical'].includes(v.impact ?? ''),
    );
    expect(serious, JSON.stringify(serious, null, 2)).toEqual([]);
  });
});
