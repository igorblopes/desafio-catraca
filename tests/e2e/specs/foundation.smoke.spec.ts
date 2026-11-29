import { expect, test } from '@playwright/test'

// Smoke E2E da baseline (Passo 07). Exercita o que existe de verdade hoje: a SPA servida pelo
// Nginx, renderizada pelo React num navegador real, e o proxy same-origin até o backend.
// As jornadas de negócio (cadastro, compra, check-in...) entram com as features; ver
// docs/development/test-strategy-matrix.md.

test.describe('fundação: aplicação real no navegador', () => {
  test('[E2E-SMK-01] a página inicial é renderizada pelo React', async ({ page }) => {
    const errors: string[] = []
    page.on('pageerror', (e) => errors.push(e.message))

    const response = await page.goto('/')
    expect(response?.status()).toBe(200)
    await expect(page).toHaveTitle(/Catraca/i)
    // Desde a F02 a raiz é a vitrine pública (o nome do produto fica no cabeçalho).
    await expect(page.getByRole('link', { name: 'Catraca' })).toBeVisible()
    await expect(page.getByRole('heading', { level: 1, name: 'Eventos' })).toBeVisible()
    expect(errors, 'erros de JavaScript na página').toEqual([])
  })

  test('[E2E-SMK-02] rota desconhecida da SPA cai na mesma aplicação', async ({ page }) => {
    const response = await page.goto('/rota/que/nao/existe')
    expect(response?.status()).toBe(200)
    await expect(page.getByRole('heading', { level: 1, name: 'Catraca' })).toBeVisible()
    await expect(page.getByTestId('not-found-page')).toContainText('Página não encontrada.')
  })

  test('[E2E-SMK-03] o backend responde pela mesma origem do navegador', async ({ page, request }) => {
    await page.goto('/')
    const readiness = await request.get('/actuator/health/readiness')
    expect(readiness.status()).toBe(200)
    expect(await readiness.json()).toMatchObject({ status: 'UP' })

    // A partir do contexto da página (mesma origem), como fará o frontend das features.
    const status = await page.evaluate(async () => (await fetch('/api/__e2e_probe')).status)
    expect(status).toBe(404)
  })
})
