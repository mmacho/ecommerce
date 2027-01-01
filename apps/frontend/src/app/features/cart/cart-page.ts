import type { OnInit } from '@angular/core';
import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { finalize } from 'rxjs';
import { problemMessage } from '../../core/api/problem';
import { CartService } from '../../core/cart/cart.service';
import { money } from '../../shared/format';

@Component({
  selector: 'app-cart-page',
  imports: [RouterLink],
  templateUrl: './cart-page.html',
  styleUrl: './cart-page.css',
})
export class CartPage implements OnInit {
  protected readonly cart = inject(CartService);
  protected readonly money = money;
  protected readonly error = signal('');
  protected readonly busyProductId = signal<string | null>(null);
  protected readonly clearing = signal(false);

  ngOnInit(): void {
    this.cart.load();
  }

  protected changeQuantity(
    productId: string | undefined,
    current: number | undefined,
    delta: number,
  ): void {
    if (!productId) {
      return;
    }
    this.error.set('');
    this.busyProductId.set(productId);
    const next = Math.max(0, (current ?? 0) + delta);
    this.cart
      .changeQuantity(productId, next)
      .pipe(finalize(() => this.busyProductId.set(null)))
      .subscribe({ error: (error: unknown) => this.error.set(problemMessage(error)) });
  }

  protected remove(productId: string | undefined): void {
    if (!productId) {
      return;
    }
    this.error.set('');
    this.busyProductId.set(productId);
    this.cart
      .remove(productId)
      .pipe(finalize(() => this.busyProductId.set(null)))
      .subscribe({ error: (error: unknown) => this.error.set(problemMessage(error)) });
  }

  protected clear(): void {
    if (!window.confirm('¿Vaciar todo el carrito? Esta acción no se puede deshacer.')) {
      return;
    }
    this.error.set('');
    this.clearing.set(true);
    this.cart
      .clear()
      .pipe(finalize(() => this.clearing.set(false)))
      .subscribe({ error: (error: unknown) => this.error.set(problemMessage(error)) });
  }
}
