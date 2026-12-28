import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { describe, expect, it, vi } from 'vitest';
import { CartService } from '../../core/cart/cart.service';
import { CheckoutPage } from './checkout-page';

describe('CheckoutPage', () => {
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
    expect(fixture.nativeElement.textContent).toContain('carrito está vacío');
  });

  it('creates order and clears cart', async () => {
    const { fixture, http, cart } = setup();
    const comp = fixture.componentInstance as unknown as { createOrder(): void };
    comp.createOrder();
    const req = http.expectOne('http://localhost:8080/api/orders');
    expect(req.request.method).toBe('POST');
    expect(req.request.headers.get('Idempotency-Key')).toBeTruthy();
    req.flush({
      id: 'o1',
      status: 'PENDING_PAYMENT',
      total: 100,
      paymentIntentId: 'pay1',
      version: 0,
    });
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
    const req = http.expectOne('http://localhost:8080/api/orders');
    req.flush({ detail: 'No stock' }, { status: 409, statusText: 'Conflict' });
    await fixture.whenStable();
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('No stock');
    http.verify();
  });

  it('simulates payment and polls until order is paid', async () => {
    const { fixture, http } = setup();
    const comp = fixture.componentInstance as unknown as {
      createOrder(): void;
      simulate(s: 'APPROVED' | 'DECLINED' | 'TIMEOUT'): Promise<void>;
    };
    comp.createOrder();
    http.expectOne('http://localhost:8080/api/orders').flush({
      id: 'o1',
      status: 'PENDING_PAYMENT',
      total: 100,
      paymentIntentId: 'pay1',
      version: 0,
    });
    await fixture.whenStable();

    const p = comp.simulate('APPROVED');
    const getPayment = http.expectOne('http://localhost:8080/api/payments/pay1');
    expect(getPayment.request.method).toBe('GET');
    getPayment.flush({ id: 'pay1', orderId: 'o1', status: 'PENDING', amount: 100, version: 0 });
    await Promise.resolve();
    const post = http.expectOne('http://localhost:8080/api/payments/pay1/simulate');
    expect(post.request.method).toBe('POST');
    expect(post.request.headers.get('If-Match')).toBe('"0"');
    post.flush({ id: 'pay1', orderId: 'o1', status: 'APPROVED', amount: 100, version: 1 });
    await Promise.resolve();
    const poll = http.expectOne('http://localhost:8080/api/orders/o1');
    poll.flush({ id: 'o1', status: 'PAID', total: 100, paymentIntentId: 'pay1', version: 2 });
    await p;
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('PAID');
    http.verify();
  });

  it('creates order via button click', async () => {
    const { fixture, http, cart } = setup();
    const btn = fixture.nativeElement.querySelector(
      '[data-testid="create-order"]',
    ) as HTMLButtonElement;
    btn.click();
    const req = http.expectOne('http://localhost:8080/api/orders');
    req.flush({
      id: 'o1',
      status: 'PENDING_PAYMENT',
      total: 100,
      paymentIntentId: 'pay1',
      version: 0,
    });
    await fixture.whenStable();
    expect(cart.clear).toHaveBeenCalled();
    http.verify();
  });

  it('simulates via DOM button', async () => {
    const { fixture, http } = setup();
    (
      fixture.nativeElement.querySelector('[data-testid="create-order"]') as HTMLButtonElement
    ).click();
    http.expectOne('http://localhost:8080/api/orders').flush({
      id: 'o1',
      status: 'PENDING_PAYMENT',
      total: 100,
      paymentIntentId: 'pay1',
      version: 0,
    });
    await fixture.whenStable();
    fixture.detectChanges();

    (
      fixture.nativeElement.querySelector('[data-testid="pay-declined"]') as HTMLButtonElement
    ).click();
    http
      .expectOne('http://localhost:8080/api/payments/pay1')
      .flush({ id: 'pay1', orderId: 'o1', status: 'PENDING', amount: 100, version: 0 });
    await Promise.resolve();
    await fixture.whenStable();
    http.expectOne('http://localhost:8080/api/payments/pay1/simulate').flush({
      id: 'pay1',
      orderId: 'o1',
      status: 'DECLINED',
      amount: 100,
      version: 1,
      failureReason: 'x',
    });
    await Promise.resolve();
    await fixture.whenStable();
    http.expectOne('http://localhost:8080/api/orders/o1').flush({
      id: 'o1',
      status: 'PAYMENT_FAILED',
      total: 100,
      paymentIntentId: 'pay1',
      version: 2,
    });
    await Promise.resolve();
    await fixture.whenStable();
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('PAYMENT_FAILED');
    http.verify();
  });

  it('shows simulate error', async () => {
    const { fixture, http } = setup();
    const comp = fixture.componentInstance as unknown as {
      createOrder(): void;
      simulate(s: 'APPROVED' | 'DECLINED' | 'TIMEOUT'): Promise<void>;
    };
    comp.createOrder();
    http.expectOne('http://localhost:8080/api/orders').flush({
      id: 'o1',
      status: 'PENDING_PAYMENT',
      total: 100,
      paymentIntentId: 'pay1',
      version: 0,
    });
    await fixture.whenStable();

    const p = comp.simulate('APPROVED');
    http
      .expectOne('http://localhost:8080/api/payments/pay1')
      .flush({ detail: 'boom' }, { status: 500, statusText: 'Server Error' });
    await p;
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('boom');
    http.verify();
  });
});
