import { defineConfig, devices } from '@playwright/test'

/**
 * End-to-end tests against the full stack (docker compose up), not run on every build (QA Manual 5.3).
 * BASE_URL points at the UI: http://localhost:3000 by default, or the VM.
 */
export default defineConfig({
  testDir: './tests',
  fullyParallel: false,
  forbidOnly: !!process.env.CI,
  retries: process.env.CI ? 1 : 0,
  reporter: [
    ['list'],
    ['html', { open: 'never' }],
    // Annotations become JUnit <property> elements: a 'requirements' annotation links the test to its story in Xray.
    ['junit', { outputFile: 'test-results/junit.xml', embedAnnotationsAsProperties: true }],
  ],
  use: {
    baseURL: process.env.BASE_URL ?? 'http://localhost:3000',
    locale: 'pt-PT',
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
  },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }],
})
