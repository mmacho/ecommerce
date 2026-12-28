import type { components } from './schema';

type Schemas = components['schemas'];

// Short, intention-revealing aliases over the generated OpenAPI types.
// Regenerate with: pnpm --filter frontend gen:api
export type Product = Schemas['ProductResponse'];
export type ProductPage = Omit<Schemas['PageResponseObject'], 'content'> & { content?: Product[] };
export type Category = Schemas['CategoryResponse'];
export type Cart = Schemas['CartResponse'];
export type CartLine = NonNullable<Cart['items']>[number];
export type Order = Schemas['OrderResponse'];
export type OrderLine = NonNullable<Order['items']>[number];
export type Payment = Schemas['PaymentResponse'];
export type Notification = Schemas['NotificationResponse'];
export type NotificationPage = Schemas['PageResponseNotificationResponse'];
export type AuthResponse = Schemas['AuthResponse'];
export type AuthUser = Schemas['UserResponse'];
export type LoginRequest = Schemas['LoginRequest'];
export type RegisterRequest = Schemas['RegisterRequest'];
export type PlaceOrderRequest = Schemas['PlaceOrderRequest'];
export type SimulatePaymentRequest = Schemas['SimulatePaymentRequest'];

/** RFC 9457 payload returned by the backend (not part of the success schemas). */
export interface ProblemDetail {
  type?: string;
  title?: string;
  status?: number;
  detail?: string;
  instance?: string;
  code?: string;
  correlationId?: string;
  errors?: { field: string; message: string }[];
}
