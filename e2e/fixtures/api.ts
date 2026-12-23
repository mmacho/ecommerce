import { APIRequestContext, expect } from '@playwright/test';

/** Reads the live stock straight from the API to assert the UI side effects. */
export async function productStock(
  request: APIRequestContext,
  apiBaseUrl: string,
  productId: string,
): Promise<number> {
  const response = await request.get(`${apiBaseUrl}/api/products/${productId}`);
  expect(response.ok(), `GET /api/products/${productId} -> ${response.status()}`).toBeTruthy();
  const body = (await response.json()) as { stock?: number };
  return body.stock ?? 0;
}
