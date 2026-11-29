import { defineConfig, devices } from '@playwright/test'

// E2E do Catraca (Passo 07; docs/development/testing-guide.md §10).
//
// Roda dentro da imagem oficial do Playwright (tests/e2e/Dockerfile), ligada à rede "frontend"
// do ambiente efêmero dos gates. O navegador acessa o serviço web pelo nome interno, sem porta
// publicada no host: E2E_BASE_URL=http://web:8080 (definido pelo scripts/gates.sh).
const baseURL = process.env.E2E_BASE_URL
if (!baseURL) {
  throw new Error('E2E_BASE_URL não definida. Rode os E2E pelos gates: ./scripts/gates.sh')
}

export default defineConfig({
  testDir: './specs',
  // Falha em vez de passar quando nenhum teste é encontrado ou quando sobra um .only.
  forbidOnly: true,
  retries: 0,
  workers: 1,
  timeout: 30_000,
  expect: { timeout: 5_000 },
  reporter: [
    ['list'],
    ['junit', { outputFile: 'reports/junit.xml' }],
    ['html', { outputFolder: 'reports/html', open: 'never' }],
  ],
  // Evidências de falha: screenshot, trace e vídeo só quando o teste falha.
  outputDir: 'reports/test-results',
  use: {
    baseURL,
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
    video: 'retain-on-failure',
    actionTimeout: 10_000,
    navigationTimeout: 15_000,
  },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }],
})
