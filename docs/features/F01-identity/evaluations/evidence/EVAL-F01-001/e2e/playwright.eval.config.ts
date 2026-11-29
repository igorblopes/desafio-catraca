import { defineConfig, devices } from '@playwright/test'
export default defineConfig({ testDir: './specs', retries: 0, workers: 1, timeout: 30_000,
  reporter: [['list'], ['junit', { outputFile: '/out/junit-eval.xml' }]],
  use: { baseURL: 'http://web:8080', actionTimeout: 10_000 },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }] })
