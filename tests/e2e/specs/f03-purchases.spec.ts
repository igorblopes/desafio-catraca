import { expect, test, type Browser, type Page } from '@playwright/test'

// Jornadas E2E da F03 (TS-F03-001 E2E; CT-F03-001, 005, 006, 007, 012, 015, 016, 019) na
// aplicação real com os tempos OFICIAIS do gateway (perfil padrão do ambiente efêmero dos gates):
// aprovação/recusa rápidas em 2–4 s; a confirmação do final 0001 aparece em até 5 s ao recarregar.
// Validações do implementador; a avaliação independente executa o contrato em outra sessão.
// Nenhum número de cartão completo aparece em nome de teste ou mensagem (GATE-14).
const SEED_PASSWORD = process.env.E2E_SEED_PASSWORD ?? 'catraca-local-123'
const ORG_A = 'organizador.a@catraca.test'
const PARTICIPANT = 'participante@catraca.test'
const RUN = `${Date.now()}-${Math.floor(Math.random() * 1e4)}`

function card(last4: string): string {
  return `400000000000${last4}`
}

async function login(page: Page, email: string, password = SEED_PASSWORD) {
  await page.goto('/login')
  await page.getByTestId('login-email').fill(email)
  await page.getByTestId('login-password').fill(password)
  await page.getByTestId('login-submit').click()
  await expect(page.getByTestId('auth-identity')).toBeVisible()
}

async function api(page: Page, method: string, path: string, body?: unknown): Promise<{ status: number; body: string }> {
  return page.evaluate(
    async ({ method, path, body }) => {
      const token = document.cookie
        .split('; ')
        .find((c) => c.startsWith('XSRF-TOKEN='))
        ?.slice('XSRF-TOKEN='.length)
      const headers: Record<string, string> = { 'Content-Type': 'application/json' }
      if (token) headers['X-XSRF-TOKEN'] = decodeURIComponent(token)
      const response = await fetch(path, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) })
      return { status: response.status, body: await response.text() }
    },
    { method, path, body },
  )
}

/** Cria e publica um evento como organizador A (contexto próprio do navegador). */
async function publishedEvent(browser: Browser, name: string, capacity: number, priceCents = 10000): Promise<string> {
  const context = await browser.newContext()
  const page = await context.newPage()
  await login(page, ORG_A)
  const startsAt = new Date(Date.now() + 30 * 24 * 60 * 60 * 1000).toISOString()
  const created = await api(page, 'POST', '/api/organizer/events', { name, startsAt, venue: 'Sala F03', capacity, priceCents })
  expect(created.status).toBe(201)
  const id = JSON.parse(created.body).id as string
  expect((await api(page, 'POST', `/api/organizer/events/${id}/publish`)).status).toBe(200)
  await context.close()
  return id
}

async function buy(page: Page, eventId: string, last4: string) {
  await page.goto(`/events/${eventId}`)
  await page.getByTestId('card-number').fill(card(last4))
  await page.getByTestId('buy-button').click()
}

/** Recarrega "Meus ingressos" até a linha do código mostrar o rótulo esperado. */
async function expectTicketLabel(page: Page, code: string, label: string, timeoutMs: number) {
  await expect
    .poll(
      async () => {
        await page.goto('/me/tickets')
        const row = page.getByTestId('ticket-row').filter({ has: page.getByTestId('ticket-code').getByText(code, { exact: true }) })
        await expect(row).toHaveCount(1)
        return (await row.getByTestId('ticket-status').textContent())?.trim()
      },
      { timeout: timeoutMs, intervals: [500] },
    )
    .toBe(label)
}

test.describe('F03 — compra e pagamentos', () => {
  test('[CT-F03-001][CT-F03-006][CT-F03-015] compra com final 0001: Pendente na hora e Confirmado em até 5 s', async ({ page, browser }) => {
    const name = `E2E-F03 aprovado ${RUN}`
    const eventId = await publishedEvent(browser, name, 3)
    await login(page, PARTICIPANT)
    await expect(page.getByTestId('nav-my-tickets')).toBeVisible()
    await buy(page, eventId, '0001')
    const status = page.getByTestId('purchase-status')
    await expect(status).toContainText('Pendente')
    const startedAt = Date.now()
    const code = (await page.getByTestId('purchase-code').textContent())?.trim() ?? ''
    expect(code).toMatch(/^[0-9A-Z]{8}$/)
    await expect(page.getByTestId('available-seats')).toHaveText('2 vagas disponíveis')
    await expectTicketLabel(page, code, 'Confirmado', 5_000)
    expect(Date.now() - startedAt).toBeLessThanOrEqual(5_500)
    const row = page.getByTestId('ticket-row').filter({ hasText: code })
    await expect(row.getByTestId('ticket-event')).toHaveText(name)
  })

  test('[CT-F03-007] final 0002: Recusado e a vaga volta', async ({ page, browser }) => {
    const eventId = await publishedEvent(browser, `E2E-F03 recusado ${RUN}`, 1)
    await login(page, PARTICIPANT)
    await buy(page, eventId, '0002')
    await expect(page.getByTestId('purchase-status')).toContainText('Pendente')
    const code = (await page.getByTestId('purchase-code').textContent())?.trim() ?? ''
    await expect(page.getByTestId('sold-out-badge')).toHaveText('Ingressos esgotados')
    await expectTicketLabel(page, code, 'Recusado', 10_000)
    await page.goto(`/events/${eventId}`)
    await expect(page.getByTestId('available-seats')).toHaveText('1 vaga disponível')
  })

  test('[CT-F03-005] cartão inválido: mensagem e nenhum ingresso criado', async ({ page, browser }) => {
    const eventId = await publishedEvent(browser, `E2E-F03 invalido ${RUN}`, 2)
    await login(page, PARTICIPANT)
    await page.goto(`/events/${eventId}`)
    await page.getByTestId('card-number').fill('1234')
    await page.getByTestId('buy-button').click()
    await expect(page.getByTestId('purchase-status')).toContainText('Número de cartão inválido')
    await page.reload()
    await expect(page.getByTestId('available-seats')).toHaveText('2 vagas disponíveis')
  })

  test('[CT-F03-012] última vaga ocupada por pagamento lento: a próxima compra vê "Ingressos esgotados"', async ({ page, browser }) => {
    const eventId = await publishedEvent(browser, `E2E-F03 esgotado ${RUN}`, 1)
    await login(page, PARTICIPANT)
    await page.goto(`/events/${eventId}`)
    // Abre o formulário antes de a vaga acabar (outra aba compra a última).
    const other = await page.context().newPage()
    await buy(other, eventId, '0003')
    await expect(other.getByTestId('purchase-status')).toContainText('Pendente')
    await other.close()
    await page.getByTestId('card-number').fill(card('0001'))
    await page.getByTestId('buy-button').click()
    await expect(page.getByTestId('sold-out-badge')).toHaveText('Ingressos esgotados')
    await expect(page.getByTestId('card-number')).toHaveCount(0)
    await page.goto('/')
    const cardOnList = page.getByTestId('event-card').filter({ hasText: `E2E-F03 esgotado ${RUN}` })
    await expect(cardOnList.getByTestId('sold-out-badge')).toHaveText('Ingressos esgotados')
  })

  test('[CT-F03-019][CT-F03-016] visitante não compra; outro participante não vê os ingressos alheios', async ({ page, browser }) => {
    const eventId = await publishedEvent(browser, `E2E-F03 visitante ${RUN}`, 2)
    await page.goto(`/events/${eventId}`)
    await expect(page.getByTestId('purchase-login')).toBeVisible()
    await expect(page.getByTestId('card-number')).toHaveCount(0)
    expect((await api(page, 'POST', `/api/me/events/${eventId}/purchases`, { cardNumber: card('0001') })).status).toBe(401)
    await page.getByTestId('purchase-login').getByRole('link').click()
    await expect(page.getByTestId('login-page')).toBeVisible()

    // Conta nova (cadastro público): começa sem ingressos, nem os do participante da seed.
    const email = `f03-${RUN}@example.com`
    await page.goto('/register')
    await page.getByTestId('register-name').fill('Participante F03')
    await page.getByTestId('register-email').fill(email)
    await page.getByTestId('register-password').fill('senha-f03-e2e')
    await page.getByTestId('register-submit').click()
    await expect(page.getByTestId('auth-identity')).toBeVisible()
    await page.goto('/me/tickets')
    await expect(page.getByTestId('my-tickets-empty')).toBeVisible()
  })
})
