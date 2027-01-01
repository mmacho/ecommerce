import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { describe, expect, it, vi } from 'vitest';
import { AuthService } from '../../core/auth/auth.service';
import { CartService } from '../../core/cart/cart.service';
import { FeedbackService } from '../../core/ui/feedback.service';
import { CatalogPage } from './catalog-page';

describe('CatalogPage', () => {
  function setup() {
    const cart = { add: vi.fn().mockReturnValue(of({})) };
    const auth = { isAuthenticated: signal(false) };
    const feedback = { show: vi.fn() };
    TestBed.configureTestingModule({
      imports: [CatalogPage],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: CartService, useValue: cart },
        { provide: AuthService, useValue: auth },
        { provide: FeedbackService, useValue: feedback },
      ],
    });
    const fixture = TestBed.createComponent(CatalogPage);
    fixture.detectChanges();
    const http = TestBed.inject(HttpTestingController);
    return { fixture, http, cart, auth, feedback };
  }

  function flushInitial(http: HttpTestingController) {
    http.expectOne('/api/categories').flush([{ id: 'c1', name: 'Keyboards', slug: 'keyboards' }]);
    http
      .expectOne((r) => r.url.startsWith('/api/products?'))
      .flush({
        content: [
          {
            id: 'p1',
            name: 'Keyboard',
            slug: 'keyboard',
            description: 'Nice',
            price: 50,
            stock: 5,
            categoryName: 'Keyboards',
          },
        ],
        page: 0,
        size: 9,
        totalElements: 1,
        totalPages: 1,
      });
  }

  it('renders products and categories', async () => {
    const { fixture, http } = setup();
    flushInitial(http);
    await fixture.whenStable();
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Keyboard');
    http.verify();
  });

  it('adds product to cart and handles error', async () => {
    const { fixture, http, cart, feedback } = setup();
    flushInitial(http);
    await fixture.whenStable();
    fixture.detectChanges();
    const comp = fixture.componentInstance as unknown as { addToCart(id?: string): void };
    comp.addToCart('p1');
    expect(cart.add).toHaveBeenCalledWith('p1');
    expect(feedback.show).toHaveBeenCalledWith('Producto añadido al carrito');

    cart.add.mockReturnValueOnce(throwError(() => new Error('fail')));
    comp.addToCart('p1');
    expect(feedback.show).toHaveBeenCalledWith('Ha ocurrido un error inesperado.', 'error');
    http.verify();
  });

  it('filters and resets visible controls', async () => {
    const { fixture, http } = setup();
    flushInitial(http);
    await fixture.whenStable();
    fixture.detectChanges();

    const comp = fixture.componentInstance as unknown as {
      onCategory(event: Event): void;
      onStock(event: Event): void;
      reset(): void;
      next(): void;
      previous(): void;
      page(): number;
      search: { set(v: string): void };
    };

    const native = fixture.nativeElement as HTMLElement;
    const searchInput = native.querySelector('[data-testid="catalog-search"]') as HTMLInputElement;
    const categorySelect = native.querySelector(
      '[data-testid="catalog-category"]',
    ) as HTMLSelectElement;
    const stockCheck = native.querySelector('[data-testid="catalog-instock"]') as HTMLInputElement;

    comp.search.set('key');
    fixture.detectChanges();
    expect(searchInput.value).toBe('key');

    comp.onCategory({ target: { value: 'keyboards' } } as unknown as Event);
    fixture.detectChanges();
    http
      .expectOne((r) => r.url.includes('category=keyboards'))
      .flush({ content: [], page: 0, size: 9, totalElements: 0, totalPages: 1 });
    fixture.detectChanges();
    expect(categorySelect.value).toBe('keyboards');

    comp.onStock({ target: { checked: true } } as unknown as Event);
    fixture.detectChanges();
    http
      .expectOne((r) => r.url.includes('inStock=true'))
      .flush({ content: [], page: 0, size: 9, totalElements: 0, totalPages: 1 });
    fixture.detectChanges();
    expect(stockCheck.checked).toBe(true);

    comp.next();
    fixture.detectChanges();
    http
      .expectOne((r) => r.url.includes('page=1'))
      .flush({ content: [], page: 1, size: 9, totalElements: 0, totalPages: 2 });

    comp.previous();
    fixture.detectChanges();
    const prevReqs = http.match((r) => r.url.includes('page=0'));
    expect(prevReqs.length).toBeGreaterThan(0);
    for (const req of prevReqs) {
      if (!req.cancelled) {
        req.flush({ content: [], page: 0, size: 9, totalElements: 0, totalPages: 2 });
      }
    }

    comp.reset();
    fixture.detectChanges();
    const resetReqs = http.match(
      (r) =>
        r.url.includes('page=0') &&
        !r.url.includes('category=') &&
        !r.url.includes('inStock=') &&
        !r.url.includes('q='),
    );
    expect(resetReqs.length).toBeGreaterThan(0);
    for (const req of resetReqs) {
      if (!req.cancelled) {
        req.flush({ content: [], page: 0, size: 9, totalElements: 0, totalPages: 1 });
      }
    }
    fixture.detectChanges();

    expect(comp.page()).toBe(0);
    expect(searchInput.value).toBe('');
    expect(categorySelect.value).toBe('');
    expect(stockCheck.checked).toBe(false);
    http.verify();
  });

  it('shows empty and error states', async () => {
    const { fixture, http } = setup();
    http.expectOne('/api/categories').flush([]);
    http
      .expectOne((r) => r.url.startsWith('/api/products?'))
      .flush({
        content: [],
        page: 0,
        size: 9,
        totalElements: 0,
        totalPages: 0,
      });
    await fixture.whenStable();
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('No hay productos');

    // trigger error on next refetch
    const comp = fixture.componentInstance as unknown as { onCategory(event: Event): void };
    comp.onCategory({ target: { value: 'x' } } as unknown as Event);
    fixture.detectChanges();
    http
      .expectOne((r) => r.url.includes('category=x'))
      .flush('boom', { status: 500, statusText: 'Server Error' });
    await fixture.whenStable();
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('No se pudo cargar el catálogo');
    http.verify();
  });

  it('handles template interactions for sort/reset/retry', async () => {
    const { fixture, http } = setup();
    flushInitial(http);
    await fixture.whenStable();
    fixture.detectChanges();

    const el = fixture.nativeElement as HTMLElement;
    const sort = el.querySelector('[data-testid="catalog-sort"]') as HTMLSelectElement;
    sort.value = 'price,desc';
    sort.dispatchEvent(new Event('change'));
    fixture.detectChanges();
    http
      .expectOne((r) => r.url.includes('sort=price%2Cdesc'))
      .flush({ content: [], page: 0, size: 9, totalElements: 0, totalPages: 1 });

    const reset = el.querySelector('[data-testid="catalog-reset"]') as HTMLButtonElement;
    reset.click();
    fixture.detectChanges();
    for (const req of http.match((r) => r.url.startsWith('/api/products?'))) {
      if (!req.cancelled) {
        req.flush({ content: [], page: 0, size: 9, totalElements: 0, totalPages: 1 });
      }
    }

    const comp = fixture.componentInstance as unknown as { onCategory(event: Event): void };
    comp.onCategory({ target: { value: 'x' } } as unknown as Event);
    fixture.detectChanges();
    http
      .expectOne((r) => r.url.includes('category=x'))
      .flush('boom', { status: 500, statusText: 'Server Error' });
    await fixture.whenStable();
    fixture.detectChanges();

    const retry = el.querySelector('[data-testid="catalog-retry"]') as HTMLButtonElement;
    retry.click();
    fixture.detectChanges();
    for (const req of http.match((r) => r.url.startsWith('/api/products?'))) {
      if (!req.cancelled) {
        req.flush({ content: [], page: 0, size: 9, totalElements: 0, totalPages: 1 });
      }
    }
    http.verify();
  });

  it('handles search input debounce', async () => {
    const { fixture, http } = setup();
    flushInitial(http);
    await fixture.whenStable();
    const comp = fixture.componentInstance as unknown as { onSearch(event: Event): void };
    comp.onSearch({ target: { value: 'mouse' } } as unknown as Event);
    await new Promise((resolve) => setTimeout(resolve, 350));
    fixture.detectChanges();
    for (const req of http.match((r) => r.url.includes('q=mouse'))) {
      if (!req.cancelled)
        req.flush({ content: [], page: 0, size: 9, totalElements: 0, totalPages: 1 });
    }
    http.verify();
  });
});
