import { expect, type Page } from '@playwright/test';

export class OperationsPages {
  constructor(private readonly page: Page) {}

  async openIncomingLinks(): Promise<void> {
    await this.page.goto('/incoming');
    await expect(this.page.getByRole('heading', { name: /Incoming Links/i }).first()).toBeVisible();
  }

  async openHistory(): Promise<void> {
    await this.page.goto('/history');
    await expect(this.page.getByRole('heading', { name: /Threat Scan History/i })).toBeVisible();
  }

  async openSavedLinks(): Promise<void> {
    await this.page.goto('/saved');
    await expect(this.page.getByRole('heading', { name: /Saved Links Vault/i })).toBeVisible();
  }

  async openAlerts(): Promise<void> {
    await this.page.goto('/alerts');
    await expect(this.page.getByRole('heading', { name: /Security Alerts/i }).first()).toBeVisible();
  }

  async openReports(): Promise<void> {
    await this.page.goto('/reports');
    await expect(this.page.getByRole('heading', { name: /Report/i }).first()).toBeVisible();
  }
}
