import { expect, test } from '../fixtures/test';

test.describe('Errores y estados vacíos', () => {
  test('protege el carrito sin sesión', async ({ page }) => {
    await page.goto('/cart');
    await expect(page).toHaveURL(/\/login/);
  });

  test('credenciales inválidas muestran un ProblemDetail legible', async ({ auth, page }) => {
    await auth.goto();
    await page.getByTestId('login-email').fill('nobody@example.com');
    await page.getByTestId('login-password').fill('WrongPass123');
    await page.getByTestId('login-submit').click();
    await expect(page.getByRole('alert')).toContainText('Invalid email or password');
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
