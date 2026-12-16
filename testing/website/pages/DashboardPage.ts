import { expect, type Page } from '@playwright/test';

export class DashboardPage {
  constructor(private readonly page: Page) {}

  async goto(): Promise<void> {
    await this.page.goto('/dashboard');
    await expect(this.page.getByText(/Security Operations Dashboard|Security Score/i).first()).toBeVisible();
  }

  async navigateSidebar(label: string): Promise<void> {
    const navLink = this.page.locator('aside').getByRole('link', { name: new RegExp(label, 'i') }).first();
    if (await navLink.isVisible().catch(() => false)) {
      await navLink.click();
    } else {
      await this.page.getByRole('link', { name: new RegExp(label, 'i') }).first().click();
    }
  }
}
