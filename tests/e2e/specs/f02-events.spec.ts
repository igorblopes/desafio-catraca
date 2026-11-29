import { expect, test, type Page } from '@playwright/test'

// Jornadas E2E da F02 (TS-F02-003, 005, 006; CT-F02-001, 003..006, 008, 009, 011..013) na
// aplicação real: SPA no Nginx, backend com sessão e PostgreSQL com a seed padrão (F01).
// São validações do implementador; a avaliação independente executa o contrato em outra sessão.
// Fora daqui: esgotado e lotação com ocupação (fixture SQL: EventManagementIT; ingressos reais:
// contrato da F03) e a listagem da API de parceiros (F04).
const SEED_PASSWORD = process.env.E2E_SEED_PASSWORD ?? 'catraca-local-123'
const ORG_A = 'organizador.a@catraca.test'
const ORG_B = 'organizador.b@catraca.test'
const PARTICIPANT = 'participante@catraca.test'

const RUN = `${Date.now()}-${Math.floor(Math.random() * 1e4)}`
const E1 = `E2E-F02 E1 ${RUN}`
const E1_EDITED = `E2E-F02 E1 editado ${RUN}`

function pad(n: number): string {
  return n.toString().padStart(2, '0')
}

/** Valor de <input type="datetime-local"> daqui a `days` dias (fuso local do navegador e do runner). */
function localInput(days: number): string {
  const d = new Date(Date.now() + days * 24 * 60 * 60 * 1000)
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`
}

async function login(page: Page, email: string) {
  await page.goto('/login')
  await page.getByTestId('login-email').fill(email)
  await page.getByTestId('login-password').fill(SEED_PASSWORD)
  await page.getByTestId('login-submit').click()
  await expect(page.getByTestId('auth-identity')).toBeVisible()
}

async function logout(page: Page) {
  await page.getByTestId('auth-logout').click()
  await expect(page.getByTestId('login-page')).toBeVisible()
}

/** Chamada à API a partir da página (mesma origem, cookies e token CSRF do navegador). */
async function api(page: Page, method: string, path: string, body?: unknown): Promise<{ status: number; body: string }> {
  return page.evaluate(
    async ({ method, path, body }) => {
      const token = document.cookie
        .split('; ')
        .find((c) => c.startsWith('XSRF-TOKEN='))
        ?.slice('XSRF-TOKEN='.length)
      const headers: Record<string, string> = { 'Content-Type': 'application/json' }
      if (token) headers['X-XSRF-TOKEN'] = decodeURIComponent(token)
      const response = await fetch(path, {
        method,
        headers,
        body: body === undefined ? undefined : JSON.stringify(body),
      })
      return { status: response.status, body: await response.text() }
    },
    { method, path, body },
  )
}

async function fillEvent(page: Page, values: { name: string; startsAt: string; venue: string; capacity: string; price: string }) {
  await page.getByTestId('event-name').fill(values.name)
  await page.getByTestId('event-starts-at').fill(values.startsAt)
  await page.getByTestId('event-venue').fill(values.venue)
  await page.getByTestId('event-capacity').fill(values.capacity)
  await page.getByTestId('event-price-input').fill(values.price)
}

function storefrontCard(page: Page, name: string) {
  return page.getByTestId('event-card').filter({ has: page.getByRole('link', { name, exact: true }) })
}

test.describe.serial('F02: gestão de eventos e vitrine', () => {
  let managementPath = ''
  let e1Id = ''

  test('[E2E-F02-01][CT-F02-001][CT-F02-005] criação em rascunho não aparece na vitrine', async ({ page }) => {
    await login(page, ORG_A)
    await page.getByTestId('nav-my-events').click()
    await expect(page.getByRole('heading', { level: 1, name: 'Meus eventos' })).toBeVisible()
    await page.getByTestId('new-event-link').click()
    await fillEvent(page, { name: E1, startsAt: localInput(30), venue: 'Sala E2E', capacity: '2', price: '100,00' })
    await page.getByTestId('event-submit').click()

    await expect(page.getByTestId('management-page')).toBeVisible()
    await expect(page.getByTestId('management-status')).toHaveText('Rascunho')
    await expect(page.getByTestId('management-price')).toHaveText('R$ 100,00')
    await expect(page.getByTestId('management-capacity')).toHaveText('2')
    managementPath = new URL(page.url()).pathname
    expect(managementPath).toMatch(/^\/organizer\/events\/[0-9a-f-]{36}$/)
    e1Id = managementPath.split('/').pop()!

    await logout(page)
    await page.goto('/')
    await expect(page.getByRole('heading', { level: 1, name: 'Eventos' })).toBeVisible()
    await expect(storefrontCard(page, E1)).toHaveCount(0)
    expect((await api(page, 'GET', `/api/public/events/${e1Id}`)).status).toBe(404)
  })

  test('[E2E-F02-02][CT-F02-003][CT-F02-004] data passada é rejeitada na criação e na edição', async ({ page }) => {
    const invalidName = `E2E-F02 passado ${RUN}`
    await login(page, ORG_A)
    await page.goto('/organizer/events/new')
    await fillEvent(page, { name: invalidName, startsAt: localInput(-1), venue: 'Sala', capacity: '2', price: '100,00' })
    await page.getByTestId('event-submit').click()
    await expect(page.getByTestId('event-form-error')).toContainText('A data de início precisa estar no futuro.')
    await expect(page).toHaveURL(/\/organizer\/events\/new$/)

    // O backend recusa por conta própria (a validação da tela é só conveniência).
    const yesterday = new Date(Date.now() - 24 * 60 * 60 * 1000).toISOString()
    const created = await api(page, 'POST', '/api/organizer/events', {
      name: invalidName, startsAt: yesterday, venue: 'Sala', capacity: 2, priceCents: 10000,
    })
    expect(created.status).toBe(422)
    expect(JSON.parse(created.body)).toMatchObject({ error: 'invalid_request', fields: ['startsAt'] })
    const edited = await api(page, 'PUT', `/api/organizer/events/${e1Id}`, {
      name: E1, startsAt: yesterday, venue: 'Sala E2E', capacity: 2, priceCents: 10000,
    })
    expect(edited.status).toBe(422)

    const mine = await api(page, 'GET', '/api/organizer/events')
    expect(mine.body).not.toContain(invalidName)
    await page.goto(managementPath)
    await expect(page.getByTestId('management-price')).toHaveText('R$ 100,00')
    await page.getByTestId('event-starts-at').fill(localInput(-1))
    await page.getByTestId('event-submit').click()
    await expect(page.getByTestId('event-form-error')).toContainText('A data de início precisa estar no futuro.')
  })

  test('[E2E-F02-03][CT-F02-006][CT-F02-008] publicação pela página de gestão aberta direto pela URL', async ({ page }) => {
    await login(page, ORG_A)
    await page.goto(managementPath)
    await page.reload()
    await expect(page.getByTestId('management-name')).toHaveText(E1)
    await expect(page.getByTestId('management-status')).toHaveText('Rascunho')
    await page.getByTestId('management-publish').click()
    await expect(page.getByTestId('management-status')).toHaveText('Publicado')
    await expect(page.getByTestId('management-publish')).toHaveCount(0)
    await expect(page).toHaveURL(new RegExp(`${managementPath}$`))
    const again = await api(page, 'POST', `/api/organizer/events/${e1Id}/publish`)
    expect(again.status).toBe(409)
    expect(JSON.parse(again.body).error).toBe('invalid_transition')

    await logout(page)
    await page.goto('/')
    const card = storefrontCard(page, E1)
    await expect(card).toHaveCount(1)
    await expect(card.getByTestId('event-price')).toHaveText('R$ 100,00')
    await expect(card.getByTestId('available-seats')).toHaveText('2 vagas disponíveis')
    await card.getByRole('link', { name: E1 }).click()
    await expect(page.getByRole('heading', { level: 1, name: E1 })).toBeVisible()
    await expect(page.getByTestId('available-seats')).toHaveText('2 vagas disponíveis')
  })

  test('[E2E-F02-04][CT-F02-009] edição do publicado (lotação e preço) é persistida e reflete na vitrine', async ({ page }) => {
    await login(page, ORG_A)
    await page.goto(managementPath)
    await page.getByTestId('event-name').fill(E1_EDITED)
    await page.getByTestId('event-venue').fill('Teatro E2E')
    await page.getByTestId('event-starts-at').fill(localInput(45))
    await page.getByTestId('event-capacity').fill('3')
    await page.getByTestId('event-price-input').fill('150,00')
    await page.getByTestId('event-submit').click()
    await expect(page.getByTestId('management-message')).toHaveText('Alterações salvas.')
    await expect(page.getByTestId('management-status')).toHaveText('Publicado')
    await page.reload()
    await expect(page.getByTestId('management-name')).toHaveText(E1_EDITED)
    await expect(page.getByTestId('management-capacity')).toHaveText('3')
    await expect(page.getByTestId('management-price')).toHaveText('R$ 150,00')

    await logout(page)
    await page.goto('/')
    const card = storefrontCard(page, E1_EDITED)
    await expect(card.getByTestId('event-price')).toHaveText('R$ 150,00')
    await expect(card.getByTestId('available-seats')).toHaveText('3 vagas disponíveis')
    await expect(card).toContainText('Teatro E2E')
  })

  test('[E2E-F02-05][CT-F02-011][CT-F02-012][CT-F02-013][XAC-F01-F02-001..003] isolamento: B, participante e visitante', async ({
    page,
  }) => {
    // Organizador B: não vê E1 na lista e recebe "não encontrado" na URL copiada e na API.
    await login(page, ORG_B)
    await page.getByTestId('nav-my-events').click()
    await expect(page.getByRole('heading', { level: 1, name: 'Meus eventos' })).toBeVisible()
    await expect(page.getByTestId('organizer-event-row').filter({ hasText: E1_EDITED })).toHaveCount(0)
    const listB = await api(page, 'GET', '/api/organizer/events')
    expect(listB.status).toBe(200)
    expect(listB.body).not.toContain(e1Id)

    await page.goto(managementPath)
    await expect(page.getByRole('heading', { name: 'Evento não encontrado' })).toBeVisible()
    await expect(page.getByTestId('management-status')).toHaveCount(0)
    await expect(page.getByText(E1_EDITED)).toHaveCount(0)
    const attempts = [
      await api(page, 'GET', `/api/organizer/events/${e1Id}`),
      await api(page, 'PUT', `/api/organizer/events/${e1Id}`, {
        name: 'Tomado por B', startsAt: new Date(Date.now() + 86_400_000).toISOString(), venue: 'B', capacity: 50, priceCents: 1,
      }),
      await api(page, 'POST', `/api/organizer/events/${e1Id}/publish`),
    ]
    for (const attempt of attempts) {
      expect(attempt.status).toBe(404)
      expect(attempt.body).not.toContain(E1_EDITED)
    }
    await logout(page)

    // Participante: "Acesso negado" na interface e 403 no backend.
    await login(page, PARTICIPANT)
    await page.goto(managementPath)
    await expect(page.getByRole('heading', { name: 'Acesso negado' })).toBeVisible()
    expect((await api(page, 'GET', `/api/organizer/events/${e1Id}`)).status).toBe(403)
    expect((await api(page, 'GET', '/api/organizer/events')).status).toBe(403)
    expect((await api(page, 'POST', `/api/organizer/events/${e1Id}/publish`)).status).toBe(403)
    await logout(page)

    // Visitante: a área privada leva ao login; o backend responde 401.
    await page.goto(managementPath)
    await expect(page.getByTestId('login-page')).toBeVisible()
    expect((await api(page, 'GET', `/api/organizer/events/${e1Id}`)).status).toBe(401)

    // O evento de A continua intacto e visível na vitrine.
    await page.goto('/')
    const card = storefrontCard(page, E1_EDITED)
    await expect(card.getByTestId('event-price')).toHaveText('R$ 150,00')
    await expect(card.getByTestId('available-seats')).toHaveText('3 vagas disponíveis')
  })
})
