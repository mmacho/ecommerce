import { test as base, expect } from '@playwright/test';
import { AuthPage } from '../pages/auth.page';
import { CartPage } from '../pages/cart.page';
import { CatalogPage } from '../pages/catalog.page';
import { CheckoutPage } from '../pages/checkout.page';
import { NotificationsPage } from '../pages/notifications.page';

export interface Customer {
  email: string;
  password: string;
}

interface Fixtures {
  auth: AuthPage;
  catalog: CatalogPage;
  cart: CartPage;
  checkout: CheckoutPage;
  notifications: NotificationsPage;
  apiBaseUrl: string;
  customer: Customer;
  signedInCustomer: Customer;
}

/**
 * Page-object + test-data fixtures. `signedInCustomer` provisions a fresh user through the
 * e2e-only backend token endpoint (enabled in CI/test profile) and injects the session into the
 * browser, so tests never depend on seeded demo accounts or external IdP UI.
 */
export const test = base.extend<Fixtures>({
  apiBaseUrl: async ({}, use) => use(process.env['E2E_API_URL'] ?? 'http://localhost:8080'),

  auth: async ({ page }, use) => use(new AuthPage(page)),
  catalog: async ({ page }, use) => use(new CatalogPage(page)),
  cart: async ({ page }, use) => use(new CartPage(page)),
  checkout: async ({ page }, use) => use(new CheckoutPage(page)),
  notifications: async ({ page }, use) => use(new NotificationsPage(page)),

  customer: async ({}, use) => {
    const unique = `${Date.now()}-${Math.random().toString(16).slice(2)}`;
    await use({
      email: `e2e-${unique}@example.com`,
      password: 'Passw0rd!',
    });
  },

  signedInCustomer: async ({ page, request, apiBaseUrl, customer }, use) => {
    const res = await request.post(`${apiBaseUrl}/api/e2e/auth/token`, {
      data: { email: customer.email, displayName: 'E2E Customer', role: 'USER' },
    });
    expect(res.ok()).toBeTruthy();
    const body = (await res.json()) as {
      token: string;
      user: { id: string; email: string; displayName: string; role: string };
    };
    await page.addInitScript((session) => {
      localStorage.setItem('shopstack.e2e.enabled', 'true');
      localStorage.setItem('shopstack.e2e.auth', JSON.stringify(session));
    }, body);
    await page.goto('/catalog');
    await expect(page.getByTestId('logout')).toBeVisible();
    await use(customer);
  },
});

export { expect } from '@playwright/test';
