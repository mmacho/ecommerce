import { productStock } from '../fixtures/api';
import { expect, test } from '../fixtures/test';

const PRODUCT_ID = 'aaaaaaaa-0000-0000-0000-000000000001'; // Auriculares Aurora

test('pago aprobado: pedido PAID, stock descontado y aviso generado', async ({
  catalog,
  cart,
  checkout,
  notifications,
  request,
  apiBaseUrl,
  signedInCustomer,
}) => {
  const before = await productStock(request, apiBaseUrl, PRODUCT_ID);
  test.skip(before === 0, 'Sin stock de prueba: reinicia la BD (ver e2e/README.md).');

  await catalog.goto();
  await catalog.addToCart('Auriculares Aurora');
  await cart.goto();
  await cart.goToCheckout();

  await checkout.createOrder();
  await checkout.payApproved();
  await checkout.expectPaid();

  await notifications.goto();
  await notifications.expectNotification('Pago confirmado');

  await expect.poll(() => productStock(request, apiBaseUrl, PRODUCT_ID)).toBe(before - 1);
});
