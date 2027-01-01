import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { CartService } from '../../core/cart/cart.service';
import { CartPage } from './cart-page';

describe('CartPage', () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  function setup(
    lines = [
      { productId: 'p1', productName: 'Keyboard', quantity: 2, unitPrice: 50, subtotal: 100 },
    ],
  ) {
    const cart = {
      lines: signal(lines),
      itemCount: signal(lines.reduce((a, l) => a + (l.quantity ?? 0), 0)),
      total: signal(lines.reduce((a, l) => a + (l.subtotal ?? 0), 0)),
      load: vi.fn(),
      changeQuantity: vi.fn().mockReturnValue(of({})),
      remove: vi.fn().mockReturnValue(of({})),
      clear: vi.fn().mockReturnValue(of(void 0)),
    };
    TestBed.configureTestingModule({
      imports: [CartPage],
      providers: [provideRouter([]), { provide: CartService, useValue: cart }],
    });
    const fixture = TestBed.createComponent(CartPage);
    fixture.detectChanges();
    return { fixture, cart };
  }

  it('loads cart on init and renders lines', () => {
    const { fixture, cart } = setup();
    expect(cart.load).toHaveBeenCalled();
    expect(fixture.nativeElement.textContent).toContain('Keyboard');
  });

  it('shows empty state', () => {
    const { fixture } = setup([]);
    expect(fixture.nativeElement.querySelector('[data-testid="cart-empty"]')).toBeTruthy();
  });

  it('changes quantity and removes item', () => {
    vi.spyOn(window, 'confirm').mockReturnValue(true);
    const { fixture, cart } = setup();
    const comp = fixture.componentInstance as unknown as {
      changeQuantity(id?: string, current?: number, delta?: number): void;
      remove(id?: string): void;
    };
    comp.changeQuantity('p1', 2, 1);
    expect(cart.changeQuantity).toHaveBeenCalledWith('p1', 3);
    comp.remove('p1');
    expect(cart.remove).toHaveBeenCalledWith('p1');
  });

  it('does not clear when confirmation is cancelled', () => {
    vi.spyOn(window, 'confirm').mockReturnValue(false);
    const { fixture, cart } = setup();
    const comp = fixture.componentInstance as unknown as {
      clear(): void;
    };
    comp.clear();
    expect(cart.clear).not.toHaveBeenCalled();
  });

  it('shows error when mutation fails', async () => {
    const { fixture, cart } = setup();
    cart.changeQuantity.mockReturnValue(throwError(() => new Error('fail')));
    const comp = fixture.componentInstance as unknown as {
      changeQuantity(id?: string, current?: number, delta?: number): void;
    };
    comp.changeQuantity('p1', 2, 1);
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Ha ocurrido un error inesperado.');
  });

  it('handles DOM actions', () => {
    vi.spyOn(window, 'confirm').mockReturnValue(true);
    const { fixture, cart } = setup();
    const el = fixture.nativeElement as HTMLElement;
    (el.querySelector('[data-testid="qty-plus"]') as HTMLButtonElement).click();
    expect(cart.changeQuantity).toHaveBeenCalled();
    (el.querySelector('[data-testid="qty-minus"]') as HTMLButtonElement).click();
    (el.querySelector('[data-testid="remove-line"]') as HTMLButtonElement).click();
    expect(cart.remove).toHaveBeenCalled();
    (el.querySelector('[data-testid="clear-cart"]') as HTMLButtonElement).click();
    expect(cart.clear).toHaveBeenCalled();
  });
});
