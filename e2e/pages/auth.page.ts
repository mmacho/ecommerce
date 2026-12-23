import { expect, Page } from '@playwright/test';

export class AuthPage {
  constructor(private readonly page: Page) {}

  async goto(): Promise<void> {
    await this.page.goto('/login');
  }

  async register(email: string, password: string, displayName: string): Promise<void> {
    await this.goto();
    await this.page.getByRole('tab', { name: 'Crear cuenta' }).click();
    await this.page.getByTestId('register-name').fill(displayName);
    await this.page.getByTestId('register-email').fill(email);
    await this.page.getByTestId('register-password').fill(password);
    await this.page.getByTestId('register-submit').click();
    await expect(this.page).toHaveURL(/\/catalog/);
    await expect(this.page.getByTestId('logout')).toBeVisible();
  }

  async login(email: string, password: string): Promise<void> {
    await this.goto();
    await this.page.getByTestId('login-email').fill(email);
    await this.page.getByTestId('login-password').fill(password);
    await this.page.getByTestId('login-submit').click();
    await expect(this.page).toHaveURL(/\/catalog/);
  }
}
