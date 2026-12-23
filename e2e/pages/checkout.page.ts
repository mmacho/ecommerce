import { expect, Locator, Page } from '@playwright/test';

export class CheckoutPage {
  constructor(private readonly page: Page) {}

  async createOrder(): Promise<void> {
    await this.page.getByTestId('create-order').click();
    await expect(this.orderStatus()).toBeVisible();
  }

  async payApproved(): Promise<void> {
    await this.page.getByTestId('pay-approved').click();
  }

  async payDeclined(): Promise<void> {
    await this.page.getByTestId('pay-declined').click();
  }

  async payTimeout(): Promise<void> {
    await this.page.getByTestId('pay-timeout').click();
  }

  orderStatus(): Locator {
    return this.page.getByTestId('order-status');
  }

  async expectPaid(): Promise<void> {
    await expect(this.orderStatus()).toHaveText('PAID');
    await expect(this.page.getByTestId('checkout-paid')).toBeVisible();
  }

  async expectFailed(): Promise<void> {
    await expect(this.orderStatus()).toHaveText('PAYMENT_FAILED');
    await expect(this.page.getByTestId('checkout-failed')).toBeVisible();
  }
}
