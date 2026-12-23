import { expect, test } from '../fixtures/test';

test.describe('Carrito', () => {
  test('añade, cambia la cantidad y elimina la línea', async ({ catalog, cart, signedInCustomer }) => {
    await catalog.goto();
    await catalog.addToCart('Auriculares Aurora');
    await expect(catalog.cartBadge()).toHaveText('1');

    await cart.goto();
    await expect(cart.line('Auriculares Aurora')).toBeVisible();

    const before = await cart.total();
    await cart.increase('Auriculares Aurora');
    await expect.poll(() => cart.total()).not.toBe(before);

    await cart.remove('Auriculares Aurora');
    await expect(cart.emptyState()).toBeVisible();
  });
});
