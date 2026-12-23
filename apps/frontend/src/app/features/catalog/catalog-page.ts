import { httpResource } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { apiUrl } from '../../core/api/api';
import type { Category, ProductPage } from '../../core/api/models';
import { problemMessage } from '../../core/api/problem';
import { AuthService } from '../../core/auth/auth.service';
import { CartService } from '../../core/cart/cart.service';
import { money } from '../../shared/format';

@Component({
  selector: 'app-catalog-page',
  templateUrl: './catalog-page.html',
  styleUrl: './catalog-page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CatalogPage {
  protected readonly auth = inject(AuthService);
  private readonly cart = inject(CartService);

  protected readonly search = signal('');
  protected readonly category = signal('');
  protected readonly inStockOnly = signal(false);
  protected readonly page = signal(0);
  protected readonly pageSize = 9;
  protected readonly feedback = signal('');
  protected readonly money = money;

  private searchTimer?: ReturnType<typeof setTimeout>;

  protected readonly categories = httpResource<Category[]>(() => apiUrl('/api/categories'));

  // Reactive resource: the URL is a function of the filter signals, so Angular refetches
  // automatically whenever a filter or the page changes.
  protected readonly products = httpResource<ProductPage>(() => {
    const params = new URLSearchParams({
      page: String(this.page()),
      size: String(this.pageSize),
      sort: 'name,asc',
    });
    if (this.search().trim()) {
      params.set('q', this.search().trim());
    }
    if (this.category()) {
      params.set('category', this.category());
    }
    if (this.inStockOnly()) {
      params.set('inStock', 'true');
    }
    return apiUrl(`/api/products?${params.toString()}`);
  });

  protected onSearch(value: string): void {
    clearTimeout(this.searchTimer);
    this.searchTimer = setTimeout(() => {
      this.search.set(value);
      this.page.set(0);
    }, 300);
  }

  protected onCategory(value: string): void {
    this.category.set(value);
    this.page.set(0);
  }

  protected onStock(value: boolean): void {
    this.inStockOnly.set(value);
    this.page.set(0);
  }

  protected reset(): void {
    this.search.set('');
    this.category.set('');
    this.inStockOnly.set(false);
    this.page.set(0);
  }

  protected previous(): void {
    this.page.update((current) => Math.max(0, current - 1));
  }

  protected next(): void {
    this.page.update((current) => current + 1);
  }

  protected addToCart(productId: string | undefined): void {
    if (!productId) {
      return;
    }
    this.cart.add(productId).subscribe({
      next: () => {
        this.feedback.set('Producto añadido al carrito');
        setTimeout(() => this.feedback.set(''), 2500);
      },
      error: (error: unknown) => this.feedback.set(problemMessage(error)),
    });
  }
}
