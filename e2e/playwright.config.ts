import { defineConfig, devices } from '@playwright/test';

const FRONTEND_URL = process.env['E2E_BASE_URL'] ?? 'http://localhost:4200';
const isCi = Boolean(process.env['CI']);

export default defineConfig({
  testDir: './tests',
  // The backend database is shared: serial execution keeps stock assertions deterministic.
  fullyParallel: false,
  workers: 1,
  forbidOnly: isCi,
  retries: isCi ? 2 : 0,
  timeout: 60_000,
  expect: { timeout: 15_000 },
  reporter: isCi
    ? [
        ['github'],
        ['html', { open: 'never' }],
        ['junit', { outputFile: 'test-results/junit.xml' }],
      ]
    : [['list'], ['html', { open: 'never' }]],
  use: {
    baseURL: FRONTEND_URL,
    // CI uses the bundled Chromium; a workstation can reuse an installed browser
    // (e.g. PLAYWRIGHT_CHANNEL=msedge) when the browser download is blocked.
    channel: process.env['PLAYWRIGHT_CHANNEL'],
    trace: 'on-first-retry',
    screenshot: 'only-on-failure',
    video: isCi ? 'retain-on-failure' : 'off',
  },
  projects: [
    { name: 'chromium', use: { ...devices['Desktop Chrome'] } },
    { name: 'mobile-chrome', use: { ...devices['Pixel 7'] }, testMatch: /.*mobile\.spec\.ts/ },
  ],
  webServer: {
    // The backend must already be running (see e2e/README.md); Playwright only owns the UI.
    command: 'pnpm --filter frontend start',
    cwd: '..',
    url: FRONTEND_URL,
    reuseExistingServer: !isCi,
    timeout: 120_000,
  },
});
