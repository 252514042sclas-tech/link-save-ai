import { expect, type Page } from '@playwright/test';

export class ScannerPage {
  constructor(private readonly page: Page) {}

  async goto(): Promise<void> {
    await this.page.goto('/scanner');
    await expect(this.page.getByRole('heading', { name: /Universal URL & Message Scanner/i })).toBeVisible();
  }

  async enterInput(value: string): Promise<void> {
    await this.page.locator('#universal-scanner-input').fill(value);
  }

  async clearInput(): Promise<void> {
    await this.page.getByRole('button', { name: /^Clear$/i }).click();
  }

  async clickQuickSample(label: string): Promise<void> {
    await this.page.getByRole('button', { name: new RegExp(label, 'i') }).click();
  }

  async submitScan(): Promise<void> {
    await this.page.getByRole('button', { name: /Scan Now|Analyze|Verify Link/i }).click();
  }

  async scanText(input: string): Promise<void> {
    await this.enterInput(input);
    await this.submitScan();
  }
}
