import { test as base } from '@playwright/test';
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
 * Page-object + test-data fixtures. `signedInCustomer` registers a brand-new user through the
 * UI before the test body runs, so tests never depend on seeded demo accounts.
 */
export const test = base.extend<Fixtures>({
  apiBaseUrl: async ({}, use) => use(process.env['E2E_API_URL'] ?? 'http://localhost:8080'),

  auth: async ({ page }, use) => use(new AuthPage(page)),
  catalog: async ({ page }, use) => use(new CatalogPage(page)),
  cart: async ({ page }, use) => use(new CartPage(page)),
  checkout: async ({ page }, use) => use(new CheckoutPage(page)),
  notifications: async ({ page }, use) => use(new NotificationsPage(page)),

  customer: async ({}, use) => {
    const suffix = `${Date.now()}-${Math.random().toString(36).slice(2, 8)}`;
    await use({ email: `student-${suffix}@example.com`, password: 'Secret123!' });
  },

  signedInCustomer: async ({ auth, customer }, use) => {
    await auth.register(customer.email, customer.password, 'E2E Student');
    await use(customer);
  },
});

export { expect } from '@playwright/test';
