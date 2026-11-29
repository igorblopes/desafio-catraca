import { expect, test, type Page } from '@playwright/test'

// Jornadas E2E da F01 (TS-F01-001, TS-F01-003; CT-F01-001..004, CT-F01-006) na aplicação real:
// SPA no Nginx, backend com sessão e PostgreSQL com a seed padrão. O ambiente dos gates usa os
// valores padrão da seed (scripts/gates.sh zera CATRACA_SEED_*), documentados no README.
const SEED_PASSWORD = process.env.E2E_SEED_PASSWORD ?? 'catraca-local-123'
const ORG_A = 'organizador.a@catraca.test'
const ORG_B = 'organizador.b@catraca.test'
const PARTICIPANT = 'participante@catraca.test'

function uniqueEmail(prefix: string): string {
  return `${prefix}-${Date.now()}-${Math.floor(Math.random() * 1e6)}@example.com`
}

async function login(page: Page, email: string, password: string) {
  await page.goto('/login')
  await page.getByTestId('login-email').fill(email)
  await page.getByTestId('login-password').fill(password)
  await page.getByTestId('login-submit').click()
}

async function logout(page: Page) {
  await page.getByTestId('auth-logout').click()
  await expect(page.getByTestId('login-page')).toBeVisible()
}

/** GET /api/auth/me a partir da página (mesma origem e mesmos cookies do navegador). */
async function meStatus(page: Page): Promise<number> {
  return page.evaluate(async () => (await fetch('/api/auth/me')).status)
}

test.describe('F01: identidade, autenticação e autorização', () => {
  test('[E2E-F01-01][TS-F01-001][CT-F01-001] cadastro, identidade, logout e novo login', async ({ page }) => {
    const email = uniqueEmail('e2e-p')
    const password = 'senha-e2e-123'
    await page.goto('/register')
    await page.getByTestId('register-name').fill('Participante E2E')
    await page.getByTestId('register-email').fill(email)
    await page.getByTestId('register-password').fill(password)
    await page.getByTestId('register-submit').click()

    await expect(page.getByTestId('auth-identity')).toHaveText('Participante E2E · Participante')
    const me = await page.evaluate(async () => (await fetch('/api/auth/me')).json())
    expect(me).toMatchObject({ email, role: 'participant' })
    expect(Object.keys(me).sort()).toEqual(['email', 'id', 'name', 'role'])

    await logout(page)
    expect(await meStatus(page)).toBe(401)

    await login(page, email, password)
    await expect(page.getByTestId('auth-identity')).toContainText('Participante E2E')
    expect(await meStatus(page)).toBe(200)
  })

  test('[E2E-F01-02][CT-F01-002] organizadores A e B da seed entram com identidades distintas', async ({ page }) => {
    await login(page, ORG_A, SEED_PASSWORD)
    await expect(page.getByTestId('auth-identity')).toHaveText('Organizador A · Organizador')
    const a = await page.evaluate(async () => (await fetch('/api/auth/me')).json())
    await logout(page)

    await login(page, ORG_B, SEED_PASSWORD)
    await expect(page.getByTestId('auth-identity')).toHaveText('Organizador B · Organizador')
    const b = await page.evaluate(async () => (await fetch('/api/auth/me')).json())

    expect(a.role).toBe('organizer')
    expect(b.role).toBe('organizer')
    expect(a.id).not.toBe(b.id)
  })

  test('[E2E-F01-03][CT-F01-003] credenciais inválidas são rejeitadas sem abrir sessão', async ({ page }) => {
    await login(page, PARTICIPANT, 'senha-errada-123')
    await expect(page.getByTestId('login-error')).toHaveText('E-mail ou senha inválidos.')
    await login(page, uniqueEmail('ninguem'), SEED_PASSWORD)
    await expect(page.getByTestId('login-error')).toHaveText('E-mail ou senha inválidos.')
    await expect(page.getByTestId('auth-identity')).toHaveCount(0)
    expect(await meStatus(page)).toBe(401)
    const cookies = await page.context().cookies()
    expect(cookies.find((c) => c.name === 'JSESSIONID')).toBeUndefined()
  })

  test('[E2E-F01-04][CT-F01-006] restrição de acesso por papel na interface e no backend', async ({ page }) => {
    // Visitante: área privada leva ao login; o backend responde 401.
    await page.goto('/organizer/events')
    await expect(page.getByTestId('login-page')).toBeVisible()
    const anon = await page.evaluate(async () => [
      (await fetch('/api/organizer/events')).status,
      (await fetch('/api/me/tickets')).status,
    ])
    expect(anon).toEqual([401, 401])

    // Participante: área de organizador negada na interface e no backend (403).
    await login(page, PARTICIPANT, SEED_PASSWORD)
    await expect(page.getByTestId('auth-identity')).toContainText('Participante')
    await page.goto('/organizer/events')
    await expect(page.getByRole('heading', { name: 'Acesso negado' })).toBeVisible()
    const part = await page.evaluate(async () => [
      (await fetch('/api/organizer/events')).status,
      (await fetch('/api/me/tickets')).status,
    ])
    // Desde a F03 /api/me/tickets tem controlador: o participante recebe a própria lista (200).
    expect(part).toEqual([403, 200])
    await page.goto('/')
    await logout(page)

    // Organizador: área de participante negada (403); prefixo de organizador passa (200 desde a F02).
    await login(page, ORG_A, SEED_PASSWORD)
    await expect(page.getByTestId('auth-identity')).toContainText('Organizador A')
    await page.goto('/me/tickets')
    await expect(page.getByRole('heading', { name: 'Acesso negado' })).toBeVisible()
    const org = await page.evaluate(async () => [
      (await fetch('/api/organizer/events')).status,
      (await fetch('/api/me/tickets')).status,
    ])
    expect(org).toEqual([200, 403])
  })

  test('[E2E-F01-05][TS-F01-003][CT-F01-004] depois do logout a sessão antiga não vale e a página privada leva ao login', async ({
    page,
    browser,
  }) => {
    await login(page, PARTICIPANT, SEED_PASSWORD)
    await expect(page.getByTestId('auth-identity')).toContainText('Participante')
    const before = (await page.context().cookies()).find((c) => c.name === 'JSESSIONID')
    expect(before).toBeDefined()

    await logout(page)
    expect(await meStatus(page)).toBe(401)

    // Cookie antigo copiado antes do logout, usado em outro contexto do navegador.
    const replay = await browser.newContext()
    await replay.addCookies([{ ...before!, expires: -1 }])
    const replayPage = await replay.newPage()
    await replayPage.goto('/')
    expect(await meStatus(replayPage)).toBe(401)
    await replay.close()

    await page.goto('/me/tickets')
    await expect(page.getByTestId('login-page')).toBeVisible()
    await expect(page).toHaveURL(/\/login$/)
  })
})
