import { HttpClient } from '@angular/common/http';
import { Service, computed, inject, signal } from '@angular/core';
import type { Observable } from 'rxjs';
import { defer, tap, throwError } from 'rxjs';
import { apiUrl } from '../api/api';
import type { Cart } from '../api/models';

/** Signal-based cart store shared by the shell badge, catalog, cart and checkout. */
@Service()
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
    return defer(() => {
      const version = this.requiredVersion();
      if (version === null) {
        return throwError(() => new Error('Cart version unavailable. Reload cart and retry.'));
      }
      return this.http
        .patch<Cart>(apiUrl(`/api/cart/items/${productId}`), { quantity }, this.ifMatch(version))
        .pipe(tap((cart) => this.cartState.set(cart)));
    });
  }

  remove(productId: string): Observable<Cart> {
    return defer(() => {
      const version = this.requiredVersion();
      if (version === null) {
        return throwError(() => new Error('Cart version unavailable. Reload cart and retry.'));
      }
      return this.http
        .delete<Cart>(apiUrl(`/api/cart/items/${productId}`), this.ifMatch(version))
        .pipe(tap((cart) => this.cartState.set(cart)));
    });
  }

  clear(): Observable<void> {
    return defer(() => {
      const version = this.requiredVersion();
      if (version === null) {
        return throwError(() => new Error('Cart version unavailable. Reload cart and retry.'));
      }
      return this.http
        .delete<void>(apiUrl('/api/cart'), this.ifMatch(version))
        .pipe(tap(() => this.cartState.set(null)));
    });
  }

  reset(): void {
    this.cartState.set(null);
  }

  private requiredVersion(): number | null {
    return this.cartState()?.version ?? null;
  }

  private ifMatch(version: number): { headers: { 'If-Match': string } } {
    return { headers: { 'If-Match': `"${version}"` } };
  }
}
