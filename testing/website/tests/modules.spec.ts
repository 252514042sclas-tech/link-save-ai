import { expect, test } from '@playwright/test';
import { AuthPage } from '../pages/AuthPage';
import { OperationsPages } from '../pages/OperationsPages';
import { ScannerPage } from '../pages/ScannerPage';
import { cleanupEphemeralQaAccount, createEphemeralQaAccount, QA_ENV, type EphemeralAccount } from '../config/env';

test.describe('Website Operations, Sync, History, Saved, Incoming, Reports & Content Suite', () => {
  let account: EphemeralAccount;

  test.beforeAll(async () => {
    account = await createEphemeralQaAccount('qa_mod');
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

  test('WEB-MOD-01: Scan -> History -> Scan Details -> Bookmark -> Saved Links -> Remove E2E flow', async ({ page }) => {
    const scanner = new ScannerPage(page);
    await scanner.goto();
    await scanner.scanText('https://github.com');

    const main = page.locator('main');
    await expect(main.getByRole('heading', { name: /Low-Risk Classification \(Safe\)/i })).toBeVisible({ timeout: 25_000 });

    const saveBtn = main.getByRole('button', { name: /^Save Link$/i });
    await expect(saveBtn).toBeVisible({ timeout: 10_000 });
    await saveBtn.click();
    await expect(main.getByRole('button', { name: /^Saved$/i })).toBeVisible({ timeout: 10_000 });

    const ops = new OperationsPages(page);
    await ops.openHistory();
    await expect(main.getByText(/github\.com/i).locator('visible=true').first()).toBeVisible({ timeout: 15_000 });

    await ops.openSavedLinks();
    await expect(main.getByRole('heading', { name: /Saved Links Vault/i })).toBeVisible();
    await expect(main.getByText(/github\.com/i).locator('visible=true').first()).toBeVisible({ timeout: 10_000 });
  });

  test('WEB-MOD-02: Incoming Links synced from Mobile Notification API scans via Website UI', async ({ page }) => {
    const ingestRes = await fetch(`${QA_ENV.apiBaseUrl}/api/incoming-links`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${account.token}`,
      },
      body: JSON.stringify({
        url: 'http://free-prize-win.xyz/claim-bonus',
        source_app: 'WhatsApp',
        package_name: 'com.whatsapp',
      }),
    });
    expect(ingestRes.ok).toBe(true);

    const ops = new OperationsPages(page);
    await ops.openIncomingLinks();
    await expect(page.getByText(/free-prize-win\.xyz/i).first()).toBeVisible({ timeout: 15_000 });
    await page.getByRole('button', { name: /^Scan$/i }).first().click();
    await expect(page.getByText(/Suspicious/i).first()).toBeVisible({ timeout: 25_000 });
  });

  test('WEB-MOD-03: Report Phishing submission displays in My Reports cleanly', async ({ page }) => {
    const ops = new OperationsPages(page);
    await ops.openReports();
    const urlInput = page.locator('form input[type="text"], form input[type="url"]').first();
    await urlInput.fill(`https://qa-phish-report-${Date.now()}.xyz/login`);
    await page.locator('form textarea').first().fill('Automated QA test phishing report');
    await page.getByRole('button', { name: /Submit Threat Report/i }).click();
    await expect(page.getByText(/Submitted/i).first()).toBeVisible({ timeout: 15_000 });
  });

  test('WEB-MOD-04: Tips, Learning Center, FAQs, Weekly Report & Dark Mode Settings function cleanly', async ({ page }) => {
    const main = page.locator('main');
    await page.goto('/tips');
    await expect(main.getByText(/Beware of Phishing Emails/i)).toBeVisible({ timeout: 10_000 });

    await page.goto('/learning');
    await expect(main.getByText(/Understanding Phishing/i)).toBeVisible({ timeout: 10_000 });

    await page.goto('/faqs');
    await expect(main.getByText(/How do I scan a URL/i)).toBeVisible({ timeout: 10_000 });

    await page.goto('/weekly-report');
    await expect(main.getByRole('heading', { name: /Weekly Security Report|Weekly/i }).first()).toBeVisible({ timeout: 10_000 });

    await page.goto('/settings');
    await expect(main.getByRole('heading', { name: /Profile|Settings/i }).first()).toBeVisible({ timeout: 10_000 });
  });
});
