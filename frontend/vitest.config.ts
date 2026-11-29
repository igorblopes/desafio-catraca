import { defineConfig, mergeConfig } from 'vitest/config'
import viteConfig from './vite.config.ts'

// Testes do frontend (Passo 07; docs/development/testing-guide.md §6).
// - Ambiente DOM: jsdom. Limpeza do DOM entre testes: src/test/setup.ts.
// - Arquivos: src/**/*.test.{ts,tsx}, ao lado do código que exercitam.
// - Cobertura (v8): informativa, sem limite mínimo (testing-guide.md §18). Relatórios em
//   reports/coverage (copiados pelos gates para artifacts/quality-gates/<execução>/).
export default mergeConfig(
  viteConfig,
  defineConfig({
    test: {
      environment: 'jsdom',
      setupFiles: ['./src/test/setup.ts'],
      include: ['src/**/*.test.{ts,tsx}'],
      restoreMocks: true,
      // Um arquivo de teste sem nenhum teste é erro, não sucesso silencioso.
      passWithNoTests: false,
      coverage: {
        provider: 'v8',
        include: ['src/**/*.{ts,tsx}'],
        exclude: ['src/**/*.test.{ts,tsx}', 'src/test/**', 'src/**/*.d.ts'],
        reporter: ['text-summary', 'html', 'json-summary', 'lcov'],
        reportsDirectory: 'reports/coverage',
      },
    },
  }),
)
