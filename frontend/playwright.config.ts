import { defineConfig, devices } from '@playwright/test';

// E2E tests with Playwright (decision in docs/ARCHITECTURE.md).
// They run against the whole app: the backend (with PostgreSQL) must already be running on http://localhost:8080.
// Playwright starts the frontend itself (npm run dev) and opens it in Chromium.
const FRONTEND_URL = 'http://localhost:5173';

export default defineConfig({
  testDir: './e2e',
  // In CI a test is tried a second time before failing (the first start of the app can be slow)
  retries: process.env.CI ? 1 : 0,
  reporter: process.env.CI ? [['list'], ['html', { open: 'never' }]] : 'list',
  use: {
    baseURL: FRONTEND_URL,
    trace: 'retain-on-failure',
  },
  projects: [
    {
      name: 'chromium',
      use: { ...devices['Desktop Chrome'] },
    },
  ],
  webServer: {
    command: 'npm run dev -- --port 5173 --strictPort',
    url: FRONTEND_URL,
    // On a computer, an already running "npm run dev" is reused
    reuseExistingServer: !process.env.CI,
    timeout: 120 * 1000,
  },
});
