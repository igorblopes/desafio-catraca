import { expect, test, type Browser, type BrowserContext, type Page } from '@playwright/test'

// Jornadas E2E da F07 (TASK-F07-005, TASK-F07-007; CT-F07-001, 006, 009, 010, 012, 017) na aplicação
// real, com os tempos OFICIAIS do gateway (perfil padrão do ambiente efêmero dos gates: 0001 em
// 2–4 s). O painel é lido na própria página de gestão, como o organizador o vê, e conferido contra
// a rota HTTP. Validações do implementador; a avaliação independente executa o contrato em outra
// sessão. Nenhum número de cartão completo aparece em nome de teste ou mensagem (GATE-14).
const SEED_PASSWORD = process.env.E2E_SEED_PASSWORD ?? 'catraca-local-123'
const PARTNER_KEY = process.env.E2E_SEED_PARTNER_KEY ?? 'catraca-local-partner-key-2026'
const ORG_A = 'organizador.a@catraca.test'
const ORG_B = 'organizador.b@catraca.test'
const PARTICIPANT = 'participante@catraca.test'
const RUN = `${Date.now()}-${Math.floor(Math.random() * 1e4)}`
const LABELS = ['Confirmados', 'Pendentes', 'Check-ins', 'Vagas disponíveis', 'Receita', 'Estornados']
const IDS = ['metric-confirmed', 'metric-pending', 'metric-checkins', 'metric-available', 'metric-revenue', 'metric-refunded']

function card(last4: string): string {
  return `400000000000${last4}`
}

async function login(page: Page, email: string) {
  await page.goto('/login')
  await page.getByTestId('login-email').fill(email)
  await page.getByTestId('login-password').fill(SEED_PASSWORD)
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

/** API de parceiros pela chave da seed (sem cookies). */
async function partner(page: Page, method: 'GET' | 'POST', path: string, body?: unknown) {
  const response = await page.request.fetch(path, {
    method,
    headers: { 'X-Api-Key': PARTNER_KEY, ...(body ? { 'Content-Type': 'application/json' } : {}) },
    data: body === undefined ? undefined : JSON.stringify(body),
  })
  return { status: response.status(), json: (await response.json().catch(() => null)) as Record<string, unknown> | null }
}

async function session(browser: Browser, email: string): Promise<{ context: BrowserContext; page: Page }> {
  const context = await browser.newContext()
  const page = await context.newPage()
  await login(page, email)
  return { context, page }
}

async function publishedEvent(page: Page, name: string, capacity: number, priceCents: number): Promise<string> {
  const startsAt = new Date(Date.now() + 30 * 24 * 60 * 60 * 1000).toISOString()
  const created = await api(page, 'POST', '/api/organizer/events', { name, startsAt, venue: 'Sala F07', capacity, priceCents })
  expect(created.status).toBe(201)
  const id = JSON.parse(created.body).id as string
  expect((await api(page, 'POST', `/api/organizer/events/${id}/publish`)).status).toBe(200)
  return id
}

async function buyOnStorefront(page: Page, eventId: string, last4: string): Promise<string> {
  await page.goto(`/events/${eventId}`)
  await page.getByTestId('card-number').fill(card(last4))
  await page.getByTestId('buy-button').click()
  await expect(page.getByTestId('purchase-status')).toContainText('Pendente')
  return (await page.getByTestId('purchase-code').textContent())?.trim() ?? ''
}

async function partnerBuy(page: Page, eventId: string, last4: string): Promise<string> {
  const r = await partner(page, 'POST', `/api/partner/events/${eventId}/purchases`, { buyerEmail: `f07-${RUN}@example.com`, cardNumber: card(last4) })
  expect(r.status).toBe(202)
  return (r.json as { ticketId: string }).ticketId
}

async function partnerStatus(page: Page, ticketId: string): Promise<string> {
  return ((await partner(page, 'GET', `/api/partner/tickets/${ticketId}`)).json as { status: string }).status
}

/** Abre a página de gestão (recarregando) e devolve os seis valores exibidos no painel. */
async function panel(page: Page, eventId: string): Promise<string[]> {
  await page.goto(`/organizer/events/${eventId}`)
  await expect(page.getByTestId('dashboard-metrics')).toBeVisible()
  return Promise.all(IDS.map(async (id) => ((await page.getByTestId(id).textContent()) ?? '').trim()))
}

async function dashboardJson(page: Page, eventId: string) {
  const r = await api(page, 'GET', `/api/organizer/events/${eventId}/dashboard`)
  expect(r.status).toBe(200)
  return JSON.parse(r.body) as Record<string, number>
}

async function editEvent(page: Page, eventId: string, name: string, capacity: number, priceCents: number) {
  const startsAt = new Date(Date.now() + 30 * 24 * 60 * 60 * 1000).toISOString()
  return api(page, 'PUT', `/api/organizer/events/${eventId}`, { name, startsAt, venue: 'Sala F07', capacity, priceCents })
}

test.describe('F07 — painel na página de gestão', () => {
  test('[CT-F07-001][CT-F07-010][CT-F07-009][CT-F07-016][XAC-F03-F07-001][XAC-F05-F07-001][XAC-M-003] R$ 350,00 com preço histórico nos dois canais; check-in só muda Check-ins; recarregar atualiza', async ({ browser }) => {
    test.setTimeout(90_000)
    const orgA = await session(browser, ORG_A)
    const participant = await session(browser, PARTICIPANT)
    const name = `E2E-F07 receita ${RUN}`
    const event = await publishedEvent(orgA.page, name, 3, 10_000)

    // Painel vazio na própria URL de gestão, com os seis rótulos exatos.
    expect(await panel(orgA.page, event)).toEqual(['0', '0', '0', '3', 'R$ 0,00', '0'])
    await expect(orgA.page).toHaveURL(new RegExp(`/organizer/events/${event}$`))
    await expect(orgA.page.getByTestId('dashboard-metrics').locator('dt')).toHaveText(LABELS)

    // Vitrine e API a R$ 100,00; preço muda para R$ 150,00; terceira compra pela API.
    const c1 = await buyOnStorefront(participant.page, event, '0001')
    const t2 = await partnerBuy(orgA.page, event, '0001')
    // Pendentes ocupam vaga: confirmados + pendentes = 2 e 1 vaga, qualquer que seja o instante.
    const early = await dashboardJson(orgA.page, event)
    expect(early.confirmed + early.pending).toBe(2)
    expect(early.availableSeats).toBe(1)
    expect(early.revenueCents).toBe(early.confirmed * 10_000)
    await expect.poll(() => partnerStatus(orgA.page, t2), { timeout: 10_000, intervals: [500] }).toBe('confirmed')
    await expect.poll(async () => (await dashboardJson(orgA.page, event)).confirmed, { timeout: 10_000, intervals: [500] }).toBe(2)
    expect((await editEvent(orgA.page, event, name, 3, 15_000)).status).toBe(200)
    const t3 = await partnerBuy(orgA.page, event, '0001')
    await expect.poll(() => partnerStatus(orgA.page, t3), { timeout: 10_000, intervals: [500] }).toBe('confirmed')

    // Recarregar mostra o estado novo (tempo real não é exigido).
    expect(await panel(orgA.page, event)).toEqual(['3', '0', '0', '0', 'R$ 350,00', '0'])
    expect(await dashboardJson(orgA.page, event)).toEqual({ confirmed: 3, pending: 0, checkIns: 0, availableSeats: 0, revenueCents: 35000, refunded: 0 })
    await orgA.page.screenshot({ path: test.info().outputPath('f07-painel-350.png'), fullPage: true })

    // Check-in pela seção da mesma página; repetido = "Ingresso já utilizado".
    for (const expected of ['Entrada liberada', 'Ingresso já utilizado']) {
      await orgA.page.getByTestId('checkin-code-input').fill(c1)
      await orgA.page.getByTestId('checkin-submit').click()
      await expect(orgA.page.getByTestId('checkin-message')).toHaveText(expected)
    }
    expect(await panel(orgA.page, event)).toEqual(['3', '0', '1', '0', 'R$ 350,00', '0'])

    // Novo preço sem nova compra: a receita não muda.
    expect((await editEvent(orgA.page, event, name, 3, 20_000)).status).toBe(200)
    expect(await panel(orgA.page, event)).toEqual(['3', '0', '1', '0', 'R$ 350,00', '0'])

    await orgA.context.close()
    await participant.context.close()
  })

  test('[CT-F07-006][AC-F07-013][XAC-F01-F07-001][R13] painel só do dono: B, participante e visitante não veem números', async ({ browser }) => {
    const orgA = await session(browser, ORG_A)
    const event = await publishedEvent(orgA.page, `E2E-F07 isolamento ${RUN}`, 5, 10_000)
    expect(await panel(orgA.page, event)).toEqual(['0', '0', '0', '5', 'R$ 0,00', '0'])

    const orgB = await session(browser, ORG_B)
    await orgB.page.goto(`/organizer/events/${event}`)
    await expect(orgB.page.getByTestId('management-not-found')).toBeVisible()
    await expect(orgB.page.getByTestId('dashboard-metrics')).toHaveCount(0)
    const direct = await api(orgB.page, 'GET', `/api/organizer/events/${event}/dashboard`)
    expect(direct.status).toBe(404)
    expect(JSON.parse(direct.body).error).toBe('not_found')

    const participant = await session(browser, PARTICIPANT)
    expect((await api(participant.page, 'GET', `/api/organizer/events/${event}/dashboard`)).status).toBe(403)
    await participant.page.goto(`/organizer/events/${event}`)
    await expect(participant.page.getByTestId('dashboard-metrics')).toHaveCount(0)

    const visitor = await browser.newContext()
    const visitorPage = await visitor.newPage()
    expect((await visitorPage.request.get(`/api/organizer/events/${event}/dashboard`)).status()).toBe(401)
    expect((await visitorPage.request.get(`/api/organizer/events/${event}/dashboard`, { headers: { 'X-Api-Key': PARTNER_KEY } })).status()).toBe(401)
    await visitorPage.goto(`/organizer/events/${event}`)
    await expect(visitorPage.getByTestId('dashboard-metrics')).toHaveCount(0)

    await Promise.all([orgA.context.close(), orgB.context.close(), participant.context.close(), visitor.close()])
  })

  test('[CT-F07-012][XAC-M-004][XAC-F06-F07-001] check-in e depois cancelamento pela página: Check-ins 0, Receita R$ 0,00, Estornados 1, painel continua acessível', async ({ browser }) => {
    test.setTimeout(60_000)
    const orgA = await session(browser, ORG_A)
    const participant = await session(browser, PARTICIPANT)
    const event = await publishedEvent(orgA.page, `E2E-F07 cancelamento ${RUN}`, 4, 12_550)
    const code = await buyOnStorefront(participant.page, event, '0001')
    await expect.poll(async () => (await dashboardJson(orgA.page, event)).confirmed, { timeout: 10_000, intervals: [500] }).toBe(1)
    expect((await api(orgA.page, 'POST', `/api/organizer/events/${event}/check-ins`, { code })).status).toBe(200)
    expect(await panel(orgA.page, event)).toEqual(['1', '0', '1', '3', 'R$ 125,50', '0'])

    await orgA.page.getByTestId('management-action-cancel').click()
    await orgA.page.getByTestId('cancel-confirm').click()
    await expect(orgA.page.getByTestId('management-status')).toHaveText('Cancelado')
    await expect(orgA.page.getByTestId('metric-refunded')).toHaveText('1')
    expect(await panel(orgA.page, event)).toEqual(['0', '0', '0', '0', 'R$ 0,00', '1'])
    await orgA.page.screenshot({ path: test.info().outputPath('f07-painel-cancelado.png'), fullPage: true })

    await orgA.context.close()
    await participant.context.close()
  })

  test('[CT-F07-017][XAC-M-008][R07] 30 compras simultâneas pela API (lotação 5): 5 × 202, 25 × 409; o painel mostra 5 confirmados e 0 vagas em até 10 s', async ({ browser }) => {
    test.setTimeout(60_000)
    const orgA = await session(browser, ORG_A)
    for (const round of [1, 2]) {
      const event = await publishedEvent(orgA.page, `E2E-F07 carga ${round} ${RUN}`, 5, 1_000)
      const statuses = await Promise.all(
        Array.from({ length: 30 }, (_, i) =>
          orgA.page.request
            .post(`/api/partner/events/${event}/purchases`, {
              headers: { 'X-Api-Key': PARTNER_KEY, 'Content-Type': 'application/json' },
              data: JSON.stringify({ buyerEmail: `carga${i}-${RUN}@example.com`, cardNumber: card('0001') }),
            })
            .then((r) => r.status()),
        ),
      )
      const burstEnd = Date.now()
      expect(statuses.filter((s) => s === 202)).toHaveLength(5)
      expect(statuses.filter((s) => s === 409)).toHaveLength(25)
      await expect
        .poll(async () => (await panel(orgA.page, event)).join(' / '), { timeout: 10_000, intervals: [500] })
        .toBe('5 / 0 / 0 / 0 / R$ 50,00 / 0')
      console.log(`f07.concurrency round=${round} converged-after=${Date.now() - burstEnd}ms`)
    }
    await orgA.context.close()
  })
})
