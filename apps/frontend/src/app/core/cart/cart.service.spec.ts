import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { CartService } from './cart.service';

describe('CartService', () => {
  let service: CartService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(CartService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    http.verify();
  });

  it('loads cart from API', () => {
    service.load();

    const req = http.expectOne('http://localhost:8080/api/cart');
    expect(req.request.method).toBe('GET');
    req.flush({ items: [{ productId: 'p1', quantity: 2 }], itemCount: 2, total: 20, version: 0 });

    expect(service.itemCount()).toBe(2);
    expect(service.total()).toBe(20);
    expect(service.lines().length).toBe(1);
  });

  it('sets empty cart on load error', () => {
    service.load();

    const req = http.expectOne('http://localhost:8080/api/cart');
    req.flush('boom', { status: 500, statusText: 'Server Error' });

    expect(service.lines()).toEqual([]);
    expect(service.itemCount()).toBe(0);
  });

  it('adds an item and updates state', () => {
    service.add('p1', 2).subscribe();

    const req = http.expectOne('http://localhost:8080/api/cart/items');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ productId: 'p1', quantity: 2 });
    req.flush({ items: [{ productId: 'p1', quantity: 2 }], itemCount: 2, total: 20, version: 1 });

    expect(service.itemCount()).toBe(2);
  });

  it('changes quantity and removes item using If-Match cart version', () => {
    service.load();
    http
      .expectOne('http://localhost:8080/api/cart')
      .flush({ items: [{ productId: 'p1', quantity: 2 }], itemCount: 2, total: 20, version: 3 });

    service.changeQuantity('p1', 3).subscribe();
    const patch = http.expectOne('http://localhost:8080/api/cart/items/p1');
    expect(patch.request.method).toBe('PATCH');
    expect(patch.request.headers.get('If-Match')).toBe('"3"');
    patch.flush({ items: [{ productId: 'p1', quantity: 3 }], itemCount: 3, total: 30, version: 4 });
    expect(service.total()).toBe(30);

    service.remove('p1').subscribe();
    const del = http.expectOne('http://localhost:8080/api/cart/items/p1');
    expect(del.request.method).toBe('DELETE');
    expect(del.request.headers.get('If-Match')).toBe('"4"');
    del.flush({ items: [], itemCount: 0, total: 0, version: 5 });
    expect(service.lines()).toEqual([]);
  });

  it('clears cart using If-Match and resets state', () => {
    service.load();
    http
      .expectOne('http://localhost:8080/api/cart')
      .flush({ items: [{ productId: 'p1', quantity: 1 }], itemCount: 1, total: 10, version: 2 });

    service.clear().subscribe();

    const req = http.expectOne('http://localhost:8080/api/cart');
    expect(req.request.method).toBe('DELETE');
    expect(req.request.headers.get('If-Match')).toBe('"2"');
    req.flush(null);

    expect(service.itemCount()).toBe(0);
    expect(service.total()).toBe(0);
    expect(service.lines()).toEqual([]);
  });

  it('fails fast when cart version is unavailable for mutations', () => {
    let error: unknown;
    service.remove('p1').subscribe({ error: (e: unknown) => (error = e) });
    expect((error as Error).message).toContain('Cart version unavailable');
    http.expectNone('http://localhost:8080/api/cart/items/p1');
  });

  it('resets local cart state', () => {
    service.load();
    http
      .expectOne('http://localhost:8080/api/cart')
      .flush({ items: [{ productId: 'p1', quantity: 1 }], itemCount: 1, total: 10, version: 0 });
    service.reset();
    expect(service.lines()).toEqual([]);
  });
});
