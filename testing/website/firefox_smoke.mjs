import { firefox } from '@playwright/test';
import fs from 'node:fs';
import path from 'node:path';

const WEB_BASE = (process.env.LINKSAFE_WEB_BASE_URL || 'http://127.0.0.1:5173').replace(/\/$/, '');
const API_BASE = (process.env.LINKSAFE_API_BASE_URL || 'http://127.0.0.1:8080').replace(/\/$/, '');
const REPORT_PATH = path.resolve('reports', 'firefox-smoke.json');

async function main() {
  const email = `qa_ff_${Date.now()}@example.org`;
  const password = `FfSmoke#${Date.now()}9Z`;
  let token = '';

  const regRes = await fetch(`${API_BASE}/api/auth/register`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ name: 'Firefox Smoke QA', email, password }),
  });
  if (!regRes.ok) {
    throw new Error(`Register failed for Firefox smoke: HTTP ${regRes.status}`);
  }
  const regJson = await regRes.json();
  token = regJson?.data?.token || '';

  const browser = await firefox.launch({ headless: true });
  const pageErrors = [];
  const failedRequests = [];
  try {
    const context = await browser.newContext({ viewport: { width: 1280, height: 800 } });
    const page = await context.newPage();
    page.on('pageerror', (err) => pageErrors.push(err.message));
    page.on('response', (res) => {
      if (res.status() >= 500) failedRequests.push(`${res.status()} ${res.url()}`);
    });

    await page.goto(`${WEB_BASE}/login`, { waitUntil: 'domcontentloaded' });
    await page.fill('input[type="email"]', email);
    await page.fill('input[type="password"]', password);
    await page.click('button[type="submit"]');
    await page.waitForURL('**/dashboard', { timeout: 15000 });
    await page.waitForSelector('text=Total Scans', { timeout: 15000 });

    await page.goto(`${WEB_BASE}/scanner`, { waitUntil: 'domcontentloaded' });
    await page.fill('#universal-scanner-input', 'https://github.com');
    const [scanRes] = await Promise.all([
      page.waitForResponse((res) => res.url().includes('/api/scans') && res.request().method() === 'POST', { timeout: 25000 }),
      page.click('button:has-text("Scan Now")'),
    ]);
    if (!scanRes.ok()) {
      throw new Error(`Scanner POST failed in Firefox smoke: HTTP ${scanRes.status()}`);
    }
    await page.waitForFunction(
      () => {
        const text = (document.querySelector('main')?.innerText || '').toLowerCase();
        return text.includes('github.com') && (text.includes('safe') || text.includes('unable to verify') || text.includes('low risk'));
      },
      { timeout: 20000 }
    );

    const overflow = await page.evaluate(() => document.documentElement.scrollWidth > window.innerWidth + 2);
    const out = {
      browser: 'firefox',
      version: browser.version(),
      status: pageErrors.length === 0 && failedRequests.length === 0 && !overflow ? 'Passed' : 'Failed',
      routes_verified: ['/login', '/dashboard', '/scanner'],
      overflow,
      page_errors: pageErrors,
      http_500s: failedRequests,
      timestamp: new Date().toISOString(),
    };
    fs.mkdirSync(path.dirname(REPORT_PATH), { recursive: true });
    fs.writeFileSync(REPORT_PATH, JSON.stringify(out, null, 2));
    console.log('Firefox Smoke Result:', JSON.stringify(out));
    if (out.status !== 'Passed') process.exit(1);
  } finally {
    await browser.close();
    if (token) {
      await fetch(`${API_BASE}/api/scans`, { method: 'DELETE', headers: { Authorization: `Bearer ${token}` } }).catch(() => {});
      await fetch(`${API_BASE}/api/auth/logout`, { method: 'POST', headers: { Authorization: `Bearer ${token}` } }).catch(() => {});
    }
  }
}

main().catch((err) => {
  console.error(err);
  process.exit(1);
});
