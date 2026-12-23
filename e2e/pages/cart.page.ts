import { expect, Locator, Page } from '@playwright/test';

export class CartPage {
  constructor(private readonly page: Page) {}

  async goto(): Promise<void> {
    await this.page.goto('/cart');
  }

  line(name: string): Locator {
    return this.page.getByTestId('cart-line').filter({ hasText: name });
  }

  async increase(name: string): Promise<void> {
    await this.line(name).getByTestId('qty-plus').click();
  }

  async remove(name: string): Promise<void> {
    await this.line(name).getByTestId('remove-line').click();
  }

  async total(): Promise<string> {
    return (await this.page.getByTestId('cart-total').innerText()).trim();
  }

  async goToCheckout(): Promise<void> {
    await this.page.getByTestId('go-checkout').click();
    await expect(this.page).toHaveURL(/\/checkout/);
  }

  emptyState(): Locator {
    return this.page.getByTestId('cart-empty');
  }
}
