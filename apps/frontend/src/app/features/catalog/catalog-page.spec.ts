import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { describe, expect, it, vi } from 'vitest';
import { AuthService } from '../../core/auth/auth.service';
import { CartService } from '../../core/cart/cart.service';
import { CatalogPage } from './catalog-page';

describe('CatalogPage', () => {
  function setup() {
    const cart = { add: vi.fn().mockReturnValue(of({})) };
    const auth = { isAuthenticated: signal(false) };
    TestBed.configureTestingModule({
      imports: [CatalogPage],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: CartService, useValue: cart },
        { provide: AuthService, useValue: auth },
      ],
    });
    const fixture = TestBed.createComponent(CatalogPage);
    fixture.detectChanges();
    const http = TestBed.inject(HttpTestingController);
    return { fixture, http, cart, auth };
  }

  function flushInitial(http: HttpTestingController) {
    http
      .expectOne('http://localhost:8080/api/categories')
      .flush([{ id: 'c1', name: 'Keyboards', slug: 'keyboards' }]);
    http
      .expectOne((r) => r.url.startsWith('http://localhost:8080/api/products?'))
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
    const { fixture, http, cart } = setup();
    flushInitial(http);
    await fixture.whenStable();
    fixture.detectChanges();
    const comp = fixture.componentInstance as unknown as { addToCart(id?: string): void };
    comp.addToCart('p1');
    expect(cart.add).toHaveBeenCalledWith('p1');
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('añadido al carrito');

    cart.add.mockReturnValueOnce(throwError(() => new Error('fail')));
    comp.addToCart('p1');
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Ha ocurrido un error inesperado.');
    http.verify();
  });

  it('filters and resets', async () => {
    const { fixture, http } = setup();
    flushInitial(http);
    await fixture.whenStable();

    const comp = fixture.componentInstance as unknown as {
      onCategory(v: string): void;
      onStock(v: boolean): void;
      reset(): void;
      next(): void;
      previous(): void;
      page(): number;
    };

    comp.onCategory('keyboards');
    fixture.detectChanges();
    http
      .expectOne((r) => r.url.includes('category=keyboards'))
      .flush({ content: [], page: 0, size: 9, totalElements: 0, totalPages: 1 });

    comp.onStock(true);
    fixture.detectChanges();
    http
      .expectOne((r) => r.url.includes('inStock=true'))
      .flush({ content: [], page: 0, size: 9, totalElements: 0, totalPages: 1 });

    comp.next();
    fixture.detectChanges();
    http
      .expectOne((r) => r.url.includes('page=1'))
      .flush({ content: [], page: 1, size: 9, totalElements: 0, totalPages: 2 });

    comp.previous();
    fixture.detectChanges();
    http
      .expectOne((r) => r.url.includes('page=0'))
      .flush({ content: [], page: 0, size: 9, totalElements: 0, totalPages: 2 });

    comp.reset();
    fixture.detectChanges();
    http
      .expectOne((r) => r.url.includes('page=0') && !r.url.includes('category='))
      .flush({ content: [], page: 0, size: 9, totalElements: 0, totalPages: 1 });

    expect(comp.page()).toBe(0);
    http.verify();
  });

  it('shows empty and error states', async () => {
    const { fixture, http } = setup();
    http.expectOne('http://localhost:8080/api/categories').flush([]);
    http
      .expectOne((r) => r.url.startsWith('http://localhost:8080/api/products?'))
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
    const comp = fixture.componentInstance as unknown as { onCategory(v: string): void };
    comp.onCategory('x');
    fixture.detectChanges();
    http
      .expectOne((r) => r.url.includes('category=x'))
      .flush('boom', { status: 500, statusText: 'Server Error' });
    await fixture.whenStable();
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('No se pudo cargar el catálogo');
    http.verify();
  });
});
