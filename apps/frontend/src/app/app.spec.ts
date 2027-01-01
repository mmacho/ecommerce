import { provideHttpClient } from '@angular/common/http';
import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { describe, expect, it, vi } from 'vitest';
import { App } from './app';
import { AuthService } from './core/auth/auth.service';
import { CartService } from './core/cart/cart.service';
import { NotificationService } from './core/notifications/notification.service';

describe('App shell', () => {
  it('renders brand and catalog link', async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter([]), provideHttpClient()],
    }).compileComponents();

    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('.brand')?.textContent).toContain('ShopStack');
    expect(compiled.querySelector('nav')?.textContent).toContain('Catálogo');
    expect(compiled.querySelector('.skip-link')?.getAttribute('href')).toBe('#main-content');
    expect(compiled.querySelector('main#main-content')).not.toBeNull();
  });

  it('shows authenticated links and logs out', async () => {
    const auth = {
      isAuthenticated: signal(true),
      isAdmin: signal(false),
      user: signal({ id: 'u1', email: 'u@shop.dev', displayName: 'User', role: 'CUSTOMER' }),
      logout: vi.fn().mockResolvedValue(undefined),
    };
    const cart = { itemCount: signal(2), load: vi.fn(), reset: vi.fn() };
    const notifications = { unread: signal(3), refreshUnread: vi.fn() };

    await TestBed.configureTestingModule({
      imports: [App],
      providers: [
        provideRouter([]),
        provideHttpClient(),
        { provide: AuthService, useValue: auth },
        { provide: CartService, useValue: cart },
        { provide: NotificationService, useValue: notifications },
      ],
    }).compileComponents();

    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();
    await fixture.whenStable();

    const el = fixture.nativeElement as HTMLElement;
    expect(el.querySelector('[data-testid="cart-badge"]')?.textContent).toContain('2');
    expect(el.querySelector('[data-testid="unread-badge"]')?.textContent).toContain('3');

    (el.querySelector('[data-testid="logout"]') as HTMLButtonElement).click();
    expect(auth.logout).toHaveBeenCalled();
  });
});
