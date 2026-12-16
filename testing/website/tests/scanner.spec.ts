import { expect, test } from '@playwright/test';
import { AuthPage } from '../pages/AuthPage';
import { ScannerPage } from '../pages/ScannerPage';
import { cleanupEphemeralQaAccount, createEphemeralQaAccount, loadJsonFixture, type EphemeralAccount } from '../config/env';

interface MessagesFixture {
  scenarios: Array<{ id: string; message: string; expected_overall_status?: string }>;
}

test.describe('Website Universal URL & Message Scanner Suite (Linear SVM ONNX + XAI)', () => {
  let account: EphemeralAccount;
  const messagesFixture = loadJsonFixture<MessagesFixture>('test_messages.json');

  test.beforeAll(async () => {
    account = await createEphemeralQaAccount('qa_scan');
  });

  test.afterAll(async () => {
    await cleanupEphemeralQaAccount(account?.token);
  });

  test.beforeEach(async ({ page }) => {
    const auth = new AuthPage(page);
    await auth.gotoLogin();
    await auth.login(account.email, account.password);
    await expect(page).toHaveURL(/\/dashboard$/, { timeout: 15_000 });
  });

  test('WEB-SCN-01: Safe URL (https://github.com) scans via ONNX and shows Safe verdict', async ({ page }) => {
    const scanner = new ScannerPage(page);
    await scanner.goto();
    await scanner.scanText('https://github.com');

    const main = page.locator('main');
    await expect(main.getByRole('heading', { name: /Low-Risk Classification \(Safe\)/i })).toBeVisible({ timeout: 25_000 });
    await expect(main.getByText(/github\.com/i).first()).toBeVisible();
  });

  test('WEB-SCN-02: Phishing URL flags Suspicious with XAI feature indicators', async ({ page }) => {
    const scanner = new ScannerPage(page);
    await scanner.goto();
    await scanner.scanText('http://paypal-security-verify.xyz/login');

    const main = page.locator('main');
    await expect(main.getByText(/Suspicious/i).first()).toBeVisible({ timeout: 25_000 });
    await expect(main.getByText(/paypal/i).first()).toBeVisible();
  });

  test('WEB-SCN-03: Demonstration domain example.com clearly displays Not Verified / Demonstration warning', async ({ page }) => {
    const scanner = new ScannerPage(page);
    await scanner.goto();
    await scanner.scanText('https://example.com');

    await expect(page.getByText(/Demonstration Domain|Unable to Verify|Not Verified/i).first()).toBeVisible({ timeout: 25_000 });
  });

  test('WEB-SCN-04: Offline .onion v3 URL is analyzed offline without crawling dark web', async ({ page }) => {
    const scanner = new ScannerPage(page);
    await scanner.goto();
    await scanner.scanText('http://duckduckgogg42xjoc72x3sjasowoarfbgcmvfimaftt6twagswzczad.onion');

    await expect(page.getByText(/Unable to Verify/i).first()).toBeVisible({ timeout: 20_000 });
    await expect(page.getByText(/\.onion|dark-web/i).first()).toBeVisible();
  });

  test('WEB-SCN-05: Message Scanner Test A & Test B accuracy rules', async ({ page }) => {
    const scanner = new ScannerPage(page);
    await scanner.goto();

    const msgA = messagesFixture.scenarios.find((s) => s.id === 'MSG-A')!.message;
    await scanner.scanText(msgA);
    await expect(page.getByText(/Low Risk/i).first()).toBeVisible({ timeout: 20_000 });

    await scanner.clearInput();
    const msgB = messagesFixture.scenarios.find((s) => s.id === 'MSG-B')!.message;
    await scanner.scanText(msgB);
    await expect(page.getByText(/Suspicious/i).first()).toBeVisible({ timeout: 25_000 });
    await expect(page.getByText(/Demonstration/i).first()).toBeVisible();
  });
});
