import { expect, test } from '../fixtures/test';

test.describe('Errores y estados vacíos', () => {
  test('protege el carrito sin sesión', async ({ page }) => {
    await page.goto('/cart');
    await expect(page).toHaveURL(/\/login/);
  });

  test('la página de login muestra el acceso delegado a Logto', async ({ auth, page }) => {
    await auth.goto();
    await expect(page.getByTestId('login-submit')).toContainText('Continuar con Logto');
    await expect(page.getByTestId('login-email')).toHaveCount(0);
    await expect(page.getByTestId('login-password')).toHaveCount(0);
  });

  test('muestra un estado de error si la API del catálogo falla', async ({ page }) => {
    await page.route('**/api/products*', (route) =>
      route.fulfill({
        status: 500,
        contentType: 'application/problem+json',
        headers: { 'Access-Control-Allow-Origin': 'http://localhost:4200' },
        body: JSON.stringify({ title: 'Internal error', status: 500, detail: 'boom' }),
      }),
    );

    await page.goto('/catalog');
    await expect(page.getByText('No se pudo cargar el catálogo')).toBeVisible();
  });

  test('un usuario nuevo tiene la bandeja de avisos vacía', async ({
    notifications,
    signedInCustomer,
  }) => {
    await notifications.goto();
    await expect(notifications.emptyState()).toBeVisible();
  });
});
