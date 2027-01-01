import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { describe, expect, it, vi } from 'vitest';
import { CartService } from '../../core/cart/cart.service';
import { CheckoutPage } from './checkout-page';

describe('CheckoutPage', () => {
  const order = (status: string, version = 0) => ({
    id: 'o1',
    status,
    total: 100,
    paymentIntentId: 'pay1',
    version,
  });

  const payment = (status: string, version = 0, failureReason?: string) => ({
    id: 'pay1',
    orderId: 'o1',
    status,
    amount: 100,
    version,
    ...(failureReason ? { failureReason } : {}),
  });

  function setup(
    lines = [
      { productId: 'p1', productName: 'Keyboard', quantity: 2, unitPrice: 50, subtotal: 100 },
    ],
  ) {
    const cart = {
      lines: signal(lines),
      itemCount: signal(lines.length),
      total: signal(100),
      load: vi.fn(),
      clear: vi.fn().mockReturnValue(of(void 0)),
    };
    TestBed.configureTestingModule({
      imports: [CheckoutPage],
      providers: [
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: CartService, useValue: cart },
      ],
    });
    const fixture = TestBed.createComponent(CheckoutPage);
    fixture.detectChanges();
    const http = TestBed.inject(HttpTestingController);
    return { fixture, http, cart };
  }

  function createOrder(
    fixture: ReturnType<typeof setup>['fixture'],
    http: HttpTestingController,
    status = 'PENDING_PAYMENT',
  ) {
    const comp = fixture.componentInstance as unknown as { createOrder(): void };
    comp.createOrder();
    http.expectOne('/api/orders').flush(order(status));
    return comp;
  }

  it('loads cart and shows summary', () => {
    const { fixture, cart } = setup();
    expect(cart.load).toHaveBeenCalled();
    expect(fixture.nativeElement.textContent).toContain('Keyboard');
  });

  it('shows error when cart is empty on create order', () => {
    const { fixture } = setup([]);
    const comp = fixture.componentInstance as unknown as { createOrder(): void };
    comp.createOrder();
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('El carrito está vacío.');
  });

  it('creates order and clears cart', async () => {
    const { fixture, http, cart } = setup();
    const comp = fixture.componentInstance as unknown as { createOrder(): void };
    comp.createOrder();
    const req = http.expectOne('/api/orders');
    expect(req.request.method).toBe('POST');
    expect(req.request.headers.get('Idempotency-Key')).toBeTruthy();
    req.flush(order('PENDING_PAYMENT'));
    await fixture.whenStable();
    fixture.detectChanges();
    expect(cart.clear).toHaveBeenCalled();
    expect(
      fixture.nativeElement.querySelector('[data-testid="order-status"]')?.textContent,
    ).toContain('PENDING_PAYMENT');
    http.verify();
  });

  it('shows create order error', async () => {
    const { fixture, http } = setup();
    const comp = fixture.componentInstance as unknown as { createOrder(): void };
    comp.createOrder();
    const req = http.expectOne('/api/orders');
    req.flush({ detail: 'No stock' }, { status: 409, statusText: 'Conflict' });
    await fixture.whenStable();
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('No stock');
    http.verify();
  });

  it('simulates payment and polls until order is paid', async () => {
    const { fixture, http } = setup();
    const comp = createOrder(fixture, http) as unknown as {
      simulate(s: 'APPROVED' | 'DECLINED' | 'TIMEOUT'): Promise<void>;
    };
    await fixture.whenStable();

    const p = comp.simulate('APPROVED');
    const getPayment = http.expectOne('/api/payments/pay1');
    expect(getPayment.request.method).toBe('GET');
    getPayment.flush(payment('PENDING', 0));
    await Promise.resolve();
    const post = http.expectOne('/api/payments/pay1/simulate');
    expect(post.request.method).toBe('POST');
    expect(post.request.headers.get('If-Match')).toBe('"0"');
    post.flush(payment('APPROVED', 1));
    await Promise.resolve();
    http.expectOne('/api/orders/o1').flush(order('PAID', 2));
    await p;
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('PAID');
    http.verify();
  });

  it('creates order via button click', async () => {
    const { fixture, http, cart } = setup();
    (
      fixture.nativeElement.querySelector('[data-testid="create-order"]') as HTMLButtonElement
    ).click();
    http.expectOne('/api/orders').flush(order('PENDING_PAYMENT'));
    await fixture.whenStable();
    expect(cart.clear).toHaveBeenCalled();
    http.verify();
  });

  it('simulates via DOM button', async () => {
    const { fixture, http } = setup();
    (
      fixture.nativeElement.querySelector('[data-testid="create-order"]') as HTMLButtonElement
    ).click();
    http.expectOne('/api/orders').flush(order('PENDING_PAYMENT'));
    await fixture.whenStable();
    fixture.detectChanges();

    (
      fixture.nativeElement.querySelector('[data-testid="pay-declined"]') as HTMLButtonElement
    ).click();
    http.expectOne('/api/payments/pay1').flush(payment('PENDING', 0));
    await Promise.resolve();
    await fixture.whenStable();
    http.expectOne('/api/payments/pay1/simulate').flush(payment('DECLINED', 1, 'x'));
    await Promise.resolve();
    await fixture.whenStable();
    http.expectOne('/api/orders/o1').flush(order('PAYMENT_FAILED', 2));
    await Promise.resolve();
    await fixture.whenStable();
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('PAYMENT_FAILED');
    http.verify();
  });

  it('shows simulate error', async () => {
    const { fixture, http } = setup();
    const comp = createOrder(fixture, http) as unknown as {
      simulate(s: 'APPROVED' | 'DECLINED' | 'TIMEOUT'): Promise<void>;
    };
    await fixture.whenStable();

    const p = comp.simulate('APPROVED');
    http
      .expectOne('/api/payments/pay1')
      .flush({ detail: 'boom' }, { status: 500, statusText: 'Server Error' });
    await p;
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('boom');
    http.verify();
  });

  it('reloads order and handles reload errors', async () => {
    const { fixture, http } = setup();
    createOrder(fixture, http);
    await fixture.whenStable();
    fixture.detectChanges();

    const comp = fixture.componentInstance as unknown as {
      reloadOrder(): void;
      simulate(s: 'APPROVED' | 'DECLINED' | 'TIMEOUT'): Promise<void>;
    };
    comp.reloadOrder();
    http.expectOne('/api/orders/o1').flush(order('PAID', 2));
    await fixture.whenStable();
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('PAID');

    (fixture.componentInstance as unknown as { order: { set(v: unknown): void } }).order.set(
      order('PENDING_PAYMENT', 2),
    );
    fixture.detectChanges();
    comp.reloadOrder();
    http
      .expectOne('/api/orders/o1')
      .flush({ detail: 'boom reload' }, { status: 500, statusText: 'Server Error' });
    await fixture.whenStable();
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('boom reload');
    http.verify();
  });

  it('ignores simulate/reload when no order exists', async () => {
    const { fixture, http } = setup();
    const comp = fixture.componentInstance as unknown as {
      reloadOrder(): void;
      simulate(s: 'APPROVED'): Promise<void>;
    };
    comp.reloadOrder();
    await comp.simulate('APPROVED');
    fixture.detectChanges();
    http.verify();
  });

  it('handles timeout scenario via DOM and reload button', async () => {
    const { fixture, http } = setup();
    (
      fixture.nativeElement.querySelector('[data-testid="create-order"]') as HTMLButtonElement
    ).click();
    http.expectOne('/api/orders').flush(order('PENDING_PAYMENT'));
    await fixture.whenStable();
    fixture.detectChanges();

    (
      fixture.nativeElement.querySelector('[data-testid="pay-timeout"]') as HTMLButtonElement
    ).click();
    http.expectOne('/api/payments/pay1').flush(payment('PENDING', 0));
    await Promise.resolve();
    await fixture.whenStable();
    http.expectOne('/api/payments/pay1/simulate').flush(payment('DECLINED', 1, 'timeout'));
    await Promise.resolve();
    await fixture.whenStable();
    http.expectOne('/api/orders/o1').flush(order('PAYMENT_FAILED', 2));
    await Promise.resolve();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('PAYMENT_FAILED');
    const buttons = Array.from(
      fixture.nativeElement.querySelectorAll('button'),
    ) as HTMLButtonElement[];
    const reload = buttons.find((b) => b.textContent?.includes('Recargar pedido'));
    reload?.click();
    fixture.detectChanges();
    http.expectOne('/api/orders/o1').flush(order('PAYMENT_FAILED', 2));
    await fixture.whenStable();
    fixture.detectChanges();
    http.verify();
  });

  it('shows cart clear error after order creation', async () => {
    const { fixture, http, cart } = setup();
    cart.clear.mockReturnValue(throwError(() => new Error('fail')));
    const comp = fixture.componentInstance as unknown as { createOrder(): void };
    comp.createOrder();
    http.expectOne('/api/orders').flush(order('PENDING_PAYMENT'));
    await fixture.whenStable();
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Ha ocurrido un error inesperado.');
    http.verify();
  });
});
