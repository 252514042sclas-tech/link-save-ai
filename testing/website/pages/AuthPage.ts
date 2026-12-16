import { expect, type Page } from '@playwright/test';

export class AuthPage {
  constructor(private readonly page: Page) {}

  async gotoLogin(): Promise<void> {
    await this.page.goto('/login');
    await expect(this.page.getByRole('heading', { name: /Welcome Back/i })).toBeVisible();
  }

  async gotoRegister(): Promise<void> {
    await this.page.goto('/register');
    await expect(this.page.getByRole('heading', { name: /Create Security Account/i })).toBeVisible();
  }

  async gotoForgotPassword(): Promise<void> {
    await this.page.goto('/forgot-password');
  }

  async login(email: string, password: string): Promise<void> {
    await this.page.getByPlaceholder('name@company.com').fill(email);
    await this.page.getByPlaceholder('Enter your password').fill(password);
    await this.page.getByRole('button', { name: /Sign In/i }).click();
  }

  async register(fullName: string, email: string, password: string, confirmPassword?: string): Promise<void> {
    const inputs = this.page.locator('form input');
    await inputs.nth(0).fill(fullName);
    await inputs.nth(1).fill(email);
    await inputs.nth(2).fill(password);
    await inputs.nth(3).fill(confirmPassword ?? password);
    await this.page.getByRole('button', { name: /Create Account/i }).click();
  }

  async logoutViaTopMenu(): Promise<void> {
    const signOutBtn = this.page.getByRole('button', { name: /Sign Out|Log Out|Logout/i }).first();
    if (await signOutBtn.isVisible().catch(() => false)) {
      await signOutBtn.click();
      return;
    }
    const avatarBtn = this.page.locator('header button').last();
    await avatarBtn.click();
    await this.page.getByRole('button', { name: /Sign Out|Log Out|Logout/i }).first().click();
  }
}
