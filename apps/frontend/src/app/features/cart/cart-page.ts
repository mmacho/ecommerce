import type { OnInit } from '@angular/core';
import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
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
    const next = Math.max(0, (current ?? 0) + delta);
    this.cart
      .changeQuantity(productId, next)
      .subscribe({ error: (error: unknown) => this.error.set(problemMessage(error)) });
  }

  protected remove(productId: string | undefined): void {
    if (!productId) {
      return;
    }
    this.cart
      .remove(productId)
      .subscribe({ error: (error: unknown) => this.error.set(problemMessage(error)) });
  }

  protected clear(): void {
    this.cart
      .clear()
      .subscribe({ error: (error: unknown) => this.error.set(problemMessage(error)) });
  }
}
