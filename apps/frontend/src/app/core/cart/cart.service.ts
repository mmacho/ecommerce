import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { apiUrl } from '../api/api';
import type { Cart } from '../api/models';

/** Signal-based cart store shared by the shell badge, catalog, cart and checkout. */
@Injectable({ providedIn: 'root' })
export class CartService {
  private readonly http = inject(HttpClient);
  private readonly cartState = signal<Cart | null>(null);

  readonly lines = computed(() => this.cartState()?.items ?? []);
  readonly itemCount = computed(() => this.cartState()?.itemCount ?? 0);
  readonly total = computed(() => this.cartState()?.total ?? 0);

  load(): void {
    this.http.get<Cart>(apiUrl('/api/cart')).subscribe({
      next: (cart) => this.cartState.set(cart),
      error: () => this.cartState.set(null),
    });
  }

  add(productId: string, quantity = 1): Observable<Cart> {
    return this.http
      .post<Cart>(apiUrl('/api/cart/items'), { productId, quantity })
      .pipe(tap((cart) => this.cartState.set(cart)));
  }

  changeQuantity(productId: string, quantity: number): Observable<Cart> {
    return this.http
      .patch<Cart>(apiUrl(`/api/cart/items/${productId}`), { quantity })
      .pipe(tap((cart) => this.cartState.set(cart)));
  }

  remove(productId: string): Observable<Cart> {
    return this.http
      .delete<Cart>(apiUrl(`/api/cart/items/${productId}`))
      .pipe(tap((cart) => this.cartState.set(cart)));
  }

  clear(): void {
    this.http.delete<void>(apiUrl('/api/cart')).subscribe({
      next: () => this.cartState.set({ items: [], itemCount: 0, total: 0 }),
    });
  }

  reset(): void {
    this.cartState.set(null);
  }
}
