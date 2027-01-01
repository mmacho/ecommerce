import { httpResource } from '@angular/common/http';
import type { OnDestroy } from '@angular/core';
import { Component, inject, signal } from '@angular/core';
import { apiUrl } from '../../core/api/api';
import type { Category, ProductPage } from '../../core/api/models';
import { problemMessage } from '../../core/api/problem';
import { AuthService } from '../../core/auth/auth.service';
import { CartService } from '../../core/cart/cart.service';
import { FeedbackService } from '../../core/ui/feedback.service';
import { money } from '../../shared/format';

@Component({
  selector: 'app-catalog-page',
  templateUrl: './catalog-page.html',
  styleUrl: './catalog-page.css',
})
export class CatalogPage implements OnDestroy {
  protected readonly auth = inject(AuthService);
  private readonly cart = inject(CartService);
  private readonly feedback = inject(FeedbackService);

  protected readonly search = signal('');
  protected readonly category = signal('');
  protected readonly inStockOnly = signal(false);
  protected readonly sort = signal('name,asc');
  protected readonly page = signal(0);
  protected readonly pageSize = 9;
  protected readonly money = money;

  private searchTimer?: ReturnType<typeof setTimeout>;

  protected readonly categories = httpResource<Category[]>(() => apiUrl('/api/categories'));

  // Reactive resource: the URL is a function of the filter signals, so Angular refetches
  // automatically whenever a filter or the page changes.
  protected readonly products = httpResource<ProductPage>(() => {
    const params = new URLSearchParams({
      page: String(this.page()),
      size: String(this.pageSize),
      sort: this.sort(),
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

  ngOnDestroy(): void {
    clearTimeout(this.searchTimer);
  }

  protected onSearch(event: Event): void {
    const value = (event.target as HTMLInputElement).value;
    clearTimeout(this.searchTimer);
    this.searchTimer = setTimeout(() => {
      this.search.set(value);
      this.page.set(0);
    }, 300);
  }

  protected onCategory(event: Event): void {
    this.category.set((event.target as HTMLSelectElement).value);
    this.page.set(0);
  }

  protected onStock(event: Event): void {
    this.inStockOnly.set((event.target as HTMLInputElement).checked);
    this.page.set(0);
  }

  protected onSort(event: Event): void {
    this.sort.set((event.target as HTMLSelectElement).value);
    this.page.set(0);
  }

  protected reset(): void {
    clearTimeout(this.searchTimer);
    this.search.set('');
    this.category.set('');
    this.inStockOnly.set(false);
    this.sort.set('name,asc');
    this.page.set(0);
  }

  protected retry(): void {
    this.products.reload();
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
      next: () => this.feedback.show('Producto añadido al carrito'),
      error: (error: unknown) => this.feedback.show(problemMessage(error), 'error'),
    });
  }
}
