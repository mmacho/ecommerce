import { expect, Locator, Page } from '@playwright/test';

export class NotificationsPage {
  constructor(private readonly page: Page) {}

  async goto(): Promise<void> {
    await this.page.goto('/notifications');
  }

  notification(text: string): Locator {
    return this.page.getByTestId('notification').filter({ hasText: text });
  }

  async expectNotification(text: string): Promise<void> {
    await expect(this.notification(text).first()).toBeVisible();
  }

  emptyState(): Locator {
    return this.page.getByTestId('notifications-empty');
  }
}
