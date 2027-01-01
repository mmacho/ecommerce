import { expect, Locator, Page } from '@playwright/test';

export class CatalogPage {
  constructor(private readonly page: Page) {}

  get cards(): Locator {
    return this.page.getByTestId('product-card');
  }

  card(name: string): Locator {
    return this.cards.filter({ hasText: name });
  }

  async goto(): Promise<void> {
    await this.page.goto('/catalog');
    await expect(this.cards.first()).toBeVisible();
  }

  async search(term: string): Promise<void> {
    await this.page.getByTestId('catalog-search').fill(term);
  }

  async filterCategory(slug: string): Promise<void> {
    await this.page.getByTestId('catalog-category').selectOption(slug);
  }

  async onlyInStock(): Promise<void> {
    await this.page.getByTestId('catalog-instock').check();
  }

  async reset(): Promise<void> {
    await this.page.getByTestId('catalog-reset').click();
  }

  searchInput(): Locator {
    return this.page.getByTestId('catalog-search');
  }

  categorySelect(): Locator {
    return this.page.getByTestId('catalog-category');
  }

  inStockCheckbox(): Locator {
    return this.page.getByTestId('catalog-instock');
  }

  async addToCart(name: string): Promise<void> {
    await this.card(name).getByTestId('add-to-cart').click();
  }

  async nextPage(): Promise<void> {
    await this.page.getByTestId('catalog-next').click();
  }

  pageIndicator(): Locator {
    return this.page.getByTestId('catalog-page');
  }

  cartBadge(): Locator {
    return this.page.getByTestId('cart-badge');
  }

  emptyState(): Locator {
    return this.page.getByText('No hay productos que coincidan con esos filtros.');
  }
}
