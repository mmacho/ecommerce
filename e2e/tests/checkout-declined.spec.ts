import { productStock } from '../fixtures/api';
import { expect, test } from '../fixtures/test';

const PRODUCT_ID = 'aaaaaaaa-0000-0000-0000-000000000002'; // Altavoz Mini Beat

test('pago rechazado: pedido PAYMENT_FAILED, stock liberado y aviso generado', async ({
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
  await catalog.addToCart('Altavoz Mini Beat');
  await cart.goto();
  await cart.goToCheckout();

  await checkout.createOrder();
  await checkout.payDeclined();
  await checkout.expectFailed();

  await notifications.goto();
  await notifications.expectNotification('Pago rechazado');

  // The compensating transaction must restore the reservation.
  await expect.poll(() => productStock(request, apiBaseUrl, PRODUCT_ID)).toBe(before);
});
