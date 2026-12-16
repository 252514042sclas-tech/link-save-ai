import { defineConfig, devices } from '@playwright/test';

const browserChannel = process.env.CI
  ? undefined
  : (process.env.PLAYWRIGHT_CHANNEL || 'chrome');

export default defineConfig({
  testDir: './tests',
  timeout: 45_000,
  expect: { timeout: 10_000 },
  fullyParallel: false,
  workers: 1,
  retries: process.env.CI ? 1 : 0,
  reporter: [
    ['list'],
    ['html', { outputFolder: 'playwright-report', open: 'never' }],
    ['json', { outputFile: 'reports/website-results.json' }],
    ['junit', { outputFile: 'reports/website-junit.xml' }],
  ],
  use: {
    baseURL: process.env.LINKSAFE_WEB_BASE_URL || 'http://127.0.0.1:5173',
    trace: 'on-first-retry',
    screenshot: 'only-on-failure',
    video: process.env.CI ? 'retain-on-failure' : 'off',
    actionTimeout: 12_000,
    navigationTimeout: 20_000,
  },
  projects: [
    {
      name: 'chromium-desktop',
      use: {
        ...devices['Desktop Chrome'],
        ...(browserChannel ? { channel: browserChannel } : {}),
      },
    },
    {
      name: 'mobile-viewport',
      use: {
        ...devices['Pixel 7'],
        ...(browserChannel ? { channel: browserChannel } : {}),
      },
    },
  ],
});
