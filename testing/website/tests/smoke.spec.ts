import { expect, test } from '@playwright/test';
import { AuthPage } from '../pages/AuthPage';
import { cleanupEphemeralQaAccount, createEphemeralQaAccount, type EphemeralAccount } from '../config/env';

test.describe('Website Smoke & Route Guard Suite', () => {
  let account: EphemeralAccount;

  test.beforeAll(async () => {
    account = await createEphemeralQaAccount('qa_smoke');
  });

  test.afterAll(async () => {
    await cleanupEphemeralQaAccount(account?.token);
  });

  test('WEB-SMK-01: Unauthenticated access to protected routes redirects cleanly to /login', async ({ page }) => {
    await page.goto('/dashboard');
    await expect(page).toHaveURL(/\/login$/);
    await page.goto('/scanner');
    await expect(page).toHaveURL(/\/login$/);
    await page.goto('/incoming');
    await expect(page).toHaveURL(/\/login$/);
  });

  test('WEB-SMK-02: Valid sign-in opens Dashboard with zero uncaught console errors', async ({ page }) => {
    const errors: string[] = [];
    page.on('pageerror', (err) => errors.push(err.message));

    const auth = new AuthPage(page);
    await auth.gotoLogin();
    await auth.login(account.email, account.password);

    await expect(page).toHaveURL(/\/dashboard$/, { timeout: 15_000 });
    await expect(page.getByText(/Security Score|Total Scans/i).first()).toBeVisible();
    expect(errors).toEqual([]);
  });

  test('WEB-SMK-03: All primary navigation routes load cleanly on desktop and mobile', async ({ page }) => {
    const auth = new AuthPage(page);
    await auth.gotoLogin();
    await auth.login(account.email, account.password);
    await expect(page).toHaveURL(/\/dashboard$/);

    const routes = ['/incoming', '/scanner', '/history', '/alerts', '/radar', '/saved', '/reports', '/tips', '/learning', '/faqs', '/weekly-report', '/settings'];
    for (const r of routes) {
      await page.goto(r);
      await expect(page).toHaveURL(new RegExp(`${r}$`));
      const overflow = await page.evaluate(() => document.documentElement.scrollWidth > window.innerWidth + 4);
      expect(overflow, `Horizontal overflow detected on ${r}`).toBe(false);
    }
  });
});
