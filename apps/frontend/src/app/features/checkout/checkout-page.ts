import { HttpClient } from '@angular/common/http';
import type { OnInit } from '@angular/core';
import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { apiUrl } from '../../core/api/api';
import type { Order, Payment, PlaceOrderRequest } from '../../core/api/models';
import { problemMessage } from '../../core/api/problem';
import { CartService } from '../../core/cart/cart.service';
import { money } from '../../shared/format';

type Scenario = 'APPROVED' | 'DECLINED' | 'TIMEOUT';

@Component({
  selector: 'app-checkout-page',
  imports: [RouterLink],
  templateUrl: './checkout-page.html',
  styleUrl: './checkout-page.css',
})
export class CheckoutPage implements OnInit {
  private readonly http = inject(HttpClient);
  protected readonly cart = inject(CartService);
  protected readonly money = money;

  protected readonly order = signal<Order | null>(null);
  protected readonly payment = signal<Payment | null>(null);
  protected readonly error = signal('');
  protected readonly busy = signal(false);

  ngOnInit(): void {
    this.cart.load();
  }

  /** Creates the order once per click: a fresh idempotency key is sent with the request. */
  protected createOrder(): void {
    const items = this.cart
      .lines()
      .flatMap((line) =>
        line.productId ? [{ productId: line.productId, quantity: line.quantity ?? 1 }] : [],
      );
    if (items.length === 0) {
      this.error.set('El carrito está vacío.');
      return;
    }

    const body: PlaceOrderRequest = { items };
    this.busy.set(true);
    this.error.set('');
    this.http
      .post<Order>(apiUrl('/api/orders'), body, {
        headers: { 'Idempotency-Key': crypto.randomUUID() },
      })
      .subscribe({
        next: (order) => {
          this.order.set(order);
          this.busy.set(false);
          this.cart
            .clear()
            .subscribe({ error: (error: unknown) => this.error.set(problemMessage(error)) });
        },
        error: (error: unknown) => {
          this.error.set(problemMessage(error));
          this.busy.set(false);
        },
      });
  }

  protected async simulate(scenario: Scenario): Promise<void> {
    const paymentIntentId = this.order()?.paymentIntentId;
    if (!paymentIntentId) {
      return;
    }
    this.busy.set(true);
    this.error.set('');
    try {
      const current = await firstValueFrom(
        this.http.get<Payment>(apiUrl(`/api/payments/${paymentIntentId}`)),
      );
      const payment = await firstValueFrom(
        this.http.post<Payment>(
          apiUrl(`/api/payments/${paymentIntentId}/simulate`),
          {
            cardNumber: '4242424242424242',
            scenario,
          },
          { headers: { 'If-Match': `"${current.version}"` } },
        ),
      );
      this.payment.set(payment);
      await this.pollOrder();
    } catch (error) {
      this.error.set(problemMessage(error));
    } finally {
      this.busy.set(false);
    }
  }

  protected reloadOrder(): void {
    const orderId = this.order()?.id;
    if (!orderId) {
      return;
    }
    this.busy.set(true);
    this.error.set('');
    this.http.get<Order>(apiUrl(`/api/orders/${orderId}`)).subscribe({
      next: (order) => {
        this.order.set(order);
        this.busy.set(false);
      },
      error: (error: unknown) => {
        this.error.set(problemMessage(error));
        this.busy.set(false);
      },
    });
  }

  /**
   * The payment result travels through the outbox and an async listener, so the order status
   * is eventually consistent. A short bounded poll makes that visible in the UI (and in E2E).
   */
  private async pollOrder(): Promise<void> {
    const orderId = this.order()?.id;
    if (!orderId) {
      return;
    }
    for (let attempt = 0; attempt < 20; attempt++) {
      const order = await firstValueFrom(this.http.get<Order>(apiUrl(`/api/orders/${orderId}`)));
      this.order.set(order);
      if (order.status !== 'PENDING_PAYMENT') {
        return;
      }
      await new Promise((resolve) => setTimeout(resolve, 400));
    }
  }
}
