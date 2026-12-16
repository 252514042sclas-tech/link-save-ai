import crypto from 'node:crypto';
import { expect, test } from '@playwright/test';
import { AuthPage } from '../pages/AuthPage';
import { cleanupEphemeralQaAccount, createEphemeralQaAccount, QA_ENV, type EphemeralAccount } from '../config/env';

test.describe('Website Authentication & OTP Password Recovery Suite', () => {
  let qaAccount: EphemeralAccount;
  const cleanupTokens: string[] = [];

  test.beforeAll(async () => {
    qaAccount = await createEphemeralQaAccount('qa_auth');
  });

  test.afterAll(async () => {
    await cleanupEphemeralQaAccount(qaAccount?.token);
    for (const t of cleanupTokens) {
      await cleanupEphemeralQaAccount(t);
    }
  });

  test('WEB-AUTH-01: Wrong password rejects login cleanly without crashing', async ({ page }) => {
    const auth = new AuthPage(page);
    await auth.gotoLogin();
    await auth.login(qaAccount.email, 'WrongPassword#999');
    await expect(page.getByText(/Invalid email address or password/i)).toBeVisible();
    await expect(page).toHaveURL(/\/login$/);
  });

  test('WEB-AUTH-02: Password visibility eye button toggles masking cleanly', async ({ page }) => {
    const auth = new AuthPage(page);
    await auth.gotoLogin();
    const pwInput = page.getByPlaceholder('Enter your password');
    await pwInput.fill('SecretPass#1');
    await expect(pwInput).toHaveAttribute('type', 'password');
    await page.getByRole('button', { name: /Show password/i }).click();
    await expect(pwInput).toHaveAttribute('type', 'text');
  });

  test('WEB-AUTH-03: Register rejects weak password and succeeds with compliant password', async ({ page }) => {
    const auth = new AuthPage(page);
    await auth.gotoRegister();

    const suffix = `${Date.now()}_${crypto.randomBytes(2).toString('hex')}`;
    const newEmail = `qa_reg_${suffix}@example.org`;
    const weakPw = 'weak1';
    await auth.register('QA Register Test', newEmail, weakPw);
    await expect(page.getByText(/Please meet all password requirements/i)).toBeVisible();

    const strongPw = `RegStrong#${crypto.randomBytes(3).toString('hex')}1A`;
    await auth.register('QA Register Test', newEmail, strongPw);
    await expect(page).toHaveURL(/\/dashboard$/, { timeout: 15_000 });

    const token = await page.evaluate(() => window.localStorage.getItem('linksafe_auth_token') || '');
    expect(token.length).toBeGreaterThanOrEqual(32);
    cleanupTokens.push(token);
  });

  test('WEB-AUTH-04: Forgot Password submits email and transitions cleanly to /verify-otp', async ({ page }) => {
    const auth = new AuthPage(page);
    await auth.gotoForgotPassword();
    await page.locator('input[type="email"]').fill(`nonexistent_${Date.now()}@example.org`);
    await page.getByRole('button', { name: /Send/i }).click();
    await expect(page).toHaveURL(/\/verify-otp/, { timeout: 15_000 });
    await expect(page.getByText(/OTP|Verification|Resend/i).first()).toBeVisible();
  });

  test('WEB-AUTH-05: Logout clears browser storage and preserves backend session security', async ({ page }) => {
    const auth = new AuthPage(page);
    await auth.gotoLogin();
    await auth.login(qaAccount.email, qaAccount.password);
    await expect(page).toHaveURL(/\/dashboard$/);

    await auth.logoutViaTopMenu();
    await expect(page).toHaveURL(/\/login$/, { timeout: 10_000 });

    const remainingToken = await page.evaluate(() => window.localStorage.getItem('linksafe_auth_token'));
    expect(remainingToken).toBeNull();

    await page.goto('/dashboard');
    await expect(page).toHaveURL(/\/login$/);
    expect(QA_ENV.webBaseUrl.length).toBeGreaterThan(0);
  });
});
