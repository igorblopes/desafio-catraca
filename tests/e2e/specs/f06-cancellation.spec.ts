import { expect, test, type Browser, type BrowserContext, type Page } from '@playwright/test'

// Jornadas E2E da F06 (TS-F06-007; CT-F06-005, 010, 011, 012, 019) na aplicação real, com os tempos
// OFICIAIS do gateway (perfil padrão do ambiente efêmero dos gates: 0001 em 2–4 s, 0003/0004 em
// 30–40 s). Validações do implementador; a avaliação independente executa o contrato em outra
// sessão. Nenhum número de cartão completo aparece em nome de teste ou mensagem (GATE-14).
const SEED_PASSWORD = process.env.E2E_SEED_PASSWORD ?? 'catraca-local-123'
const PARTNER_KEY = process.env.E2E_SEED_PARTNER_KEY ?? 'catraca-local-partner-key-2026'
const ORG_A = 'organizador.a@catraca.test'
const PARTICIPANT = 'participante@catraca.test'
const RUN = `${Date.now()}-${Math.floor(Math.random() * 1e4)}`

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
  return { status: response.status(), json: (await response.json().catch(() => null)) as Record<string, unknown> | unknown[] | null }
}

async function session(browser: Browser, email: string): Promise<{ context: BrowserContext; page: Page }> {
  const context = await browser.newContext()
  const page = await context.newPage()
  await login(page, email)
  return { context, page }
}

async function publishedEvent(page: Page, name: string, capacity: number, priceCents: number): Promise<string> {
  const startsAt = new Date(Date.now() + 30 * 24 * 60 * 60 * 1000).toISOString()
  const created = await api(page, 'POST', '/api/organizer/events', { name, startsAt, venue: 'Sala F06', capacity, priceCents })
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

async function ticketLabel(page: Page, code: string): Promise<string | undefined> {
  await page.goto('/me/tickets')
  const row = page.getByTestId('ticket-row').filter({ has: page.getByTestId('ticket-code').getByText(code, { exact: true }) })
  return (await row.getByTestId('ticket-status').textContent())?.trim()
}

async function cancelOnPage(page: Page, eventId: string) {
  await page.goto(`/organizer/events/${eventId}`)
  await page.getByTestId('management-action-cancel').click()
  await expect(page.getByTestId('cancel-dialog')).toBeVisible()
  await page.getByTestId('cancel-confirm').click()
  await expect(page.getByTestId('management-status')).toHaveText('Cancelado')
}

test.describe('F06 — cancelamento de evento', () => {
  test('[CT-F06-011][CT-F06-012][CT-F06-005][CT-F06-010][CT-F06-019][XAC-M-002][XAC-F03-F06-003][XAC-F03-F06-004][XAC-F04-F06-001][XAC-F05-F06-001] cenário oficial: pagamento lento pela API, rápido pela vitrine, cancelar pela página; nada reativa aos 45 s', async ({ browser }) => {
    test.setTimeout(120_000)
    const orgA = await session(browser, ORG_A)
    const participant = await session(browser, PARTICIPANT)
    const name = `E2E-F06 oficial ${RUN}`
    const e3 = await publishedEvent(orgA.page, name, 5, 5000)
    const t: Record<string, number> = {}

    // Compra lenta pela API (0003 aprova em 30–40 s) e recusa lenta (0004) no mesmo instante.
    t.req = Date.now()
    const slow = await partner(orgA.page, 'POST', `/api/partner/events/${e3}/purchases`, { buyerEmail: 'lento@example.com', cardNumber: card('0003') })
    const slowDecline = await partner(orgA.page, 'POST', `/api/partner/events/${e3}/purchases`, { buyerEmail: 'recusa@example.com', cardNumber: card('0004') })
    expect(slow.status).toBe(202)
    expect(slowDecline.status).toBe(202)
    const t5 = (slow.json as { ticketId: string }).ticketId
    const t5b = (slowDecline.json as { ticketId: string }).ticketId
    // Compra rápida pela vitrine (0001), aguardar Confirmado.
    const c6 = await buyOnStorefront(participant.page, e3, '0001')
    await expect.poll(() => ticketLabel(participant.page, c6), { timeout: 10_000, intervals: [500] }).toBe('Confirmado')
    expect((await partner(orgA.page, 'GET', `/api/partner/tickets/${t5}`)).json).toMatchObject({ status: 'pending' })

    // Cancelar pela página de gestão antes de 30 s da compra lenta.
    t.cancel = Date.now()
    expect(t.cancel - t.req).toBeLessThan(25_000)
    await cancelOnPage(orgA.page, e3)
    t.cancelled = Date.now()
    await expect(orgA.page.getByTestId('management-action-cancel')).toHaveCount(0)
    await expect(orgA.page.getByTestId('management-publish')).toHaveCount(0)
    await expect(orgA.page.getByRole('button', { name: 'Salvar alterações' })).toHaveCount(0)
    await expect(orgA.page.getByTestId('checkin-event-cancelled')).toHaveText('Evento cancelado')
    await expect(orgA.page.getByTestId('checkin-code-input')).toHaveCount(0)
    await orgA.page.reload()
    await expect(orgA.page.getByTestId('management-status')).toHaveText('Cancelado')

    // Vitrine e API: ausente; compras recusadas nos dois canais.
    await participant.page.goto('/')
    await expect(participant.page.getByText(name)).toHaveCount(0)
    const listed = (await partner(orgA.page, 'GET', '/api/partner/events')).json as { id: string }[]
    expect(listed.some((e) => e.id === e3)).toBe(false)
    const lateApi = await partner(orgA.page, 'POST', `/api/partner/events/${e3}/purchases`, { buyerEmail: 'x@example.com', cardNumber: card('0001') })
    expect(lateApi).toEqual({ status: 404, json: { error: 'event_not_available' } })
    const lateWeb = await api(participant.page, 'POST', `/api/me/events/${e3}/purchases`, { cardNumber: card('0001') })
    expect(lateWeb.status).toBe(404)
    expect(JSON.parse(lateWeb.body).error).toBe('event_not_available')
    // Edição e republicação.
    const startsAt = new Date(Date.now() + 40 * 24 * 60 * 60 * 1000).toISOString()
    const put = await api(orgA.page, 'PUT', `/api/organizer/events/${e3}`, { name, startsAt, venue: 'Sala F06', capacity: 50, priceCents: 1 })
    expect(put.status).toBe(409)
    expect((await api(orgA.page, 'POST', `/api/organizer/events/${e3}/publish`)).status).toBe(409)

    // Em até 10 s do cancelamento: T6 Estornado, T5 cancelado (API).
    await expect.poll(() => ticketLabel(participant.page, c6), { timeout: 10_000, intervals: [250] }).toBe('Estornado')
    expect((await partner(orgA.page, 'GET', `/api/partner/tickets/${t5}`)).json).toMatchObject({ status: 'cancelled' })
    expect((await partner(orgA.page, 'GET', `/api/partner/tickets/${t5b}`)).json).toMatchObject({ status: 'cancelled' })
    t.converged = Date.now()
    expect(t.converged - t.cancel).toBeLessThan(10_000)

    // Check-in pela API da página com C6: "Evento cancelado".
    const checkIn = await api(orgA.page, 'POST', `/api/organizer/events/${e3}/check-ins`, { code: c6 })
    expect(JSON.parse(checkIn.body)).toMatchObject({ outcome: 'EVENT_CANCELLED', message: 'Evento cancelado' })

    // Aos 45 s da compra lenta: as respostas tardias (aprovação e recusa) não reativaram nada.
    await orgA.page.waitForTimeout(Math.max(0, t.req + 45_000 - Date.now()))
    expect((await partner(orgA.page, 'GET', `/api/partner/tickets/${t5}`)).json).toMatchObject({ status: 'cancelled', checkedIn: false })
    expect((await partner(orgA.page, 'GET', `/api/partner/tickets/${t5b}`)).json).toMatchObject({ status: 'cancelled' })
    expect(await ticketLabel(participant.page, c6)).toBe('Estornado')
    console.log(`f06.timeline cancel-after-req=${t.cancel - t.req}ms cancel-ui=${t.cancelled - t.cancel}ms converged-after-cancel=${t.converged - t.cancel}ms observed-at=${Date.now() - t.req}ms`)

    await orgA.context.close()
    await participant.context.close()
  })
})
