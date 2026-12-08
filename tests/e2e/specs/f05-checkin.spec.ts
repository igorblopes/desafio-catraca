import { expect, test, type Browser, type BrowserContext, type Page } from '@playwright/test'

// Jornadas E2E da F05 (TS-F05-005; CT-F05-001, 003, 005, 006, 009, 011, 012) na aplicação real,
// com os tempos OFICIAIS do gateway (perfil padrão do ambiente efêmero dos gates). Validações do
// implementador; a avaliação independente executa o contrato em outra sessão.
// Nenhum número de cartão completo aparece em nome de teste ou mensagem (GATE-14).
const SEED_PASSWORD = process.env.E2E_SEED_PASSWORD ?? 'catraca-local-123'
const PARTNER_KEY = process.env.E2E_SEED_PARTNER_KEY ?? 'catraca-local-partner-key-2026'
const ORG_A = 'organizador.a@catraca.test'
const ORG_B = 'organizador.b@catraca.test'
const PARTICIPANT = 'participante@catraca.test'
const RUN = `${Date.now()}-${Math.floor(Math.random() * 1e4)}`

const ENTRY_ALLOWED = 'Entrada liberada'
const ALREADY_USED = 'Ingresso já utilizado'
const NOT_CONFIRMED = 'Ingresso não confirmado'
const INVALID = 'Ingresso inválido para este evento'
const CANCELLED = 'Evento cancelado'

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

/** Contexto de navegador próprio, já autenticado. */
async function session(browser: Browser, email: string): Promise<{ context: BrowserContext; page: Page }> {
  const context = await browser.newContext()
  const page = await context.newPage()
  await login(page, email)
  return { context, page }
}

async function publishedEvent(page: Page, name: string, capacity = 10): Promise<string> {
  const startsAt = new Date(Date.now() + 30 * 24 * 60 * 60 * 1000).toISOString()
  const created = await api(page, 'POST', '/api/organizer/events', { name, startsAt, venue: 'Sala F05', capacity, priceCents: 12000 })
  expect(created.status).toBe(201)
  const id = JSON.parse(created.body).id as string
  expect((await api(page, 'POST', `/api/organizer/events/${id}/publish`)).status).toBe(200)
  return id
}

/** Compra pela vitrine (participante) e devolve o código mostrado na tela. */
async function buy(page: Page, eventId: string, last4: string): Promise<string> {
  await page.goto(`/events/${eventId}`)
  await page.getByTestId('card-number').fill(card(last4))
  await page.getByTestId('buy-button').click()
  await expect(page.getByTestId('purchase-status')).toContainText('Pendente')
  const code = (await page.getByTestId('purchase-code').textContent())?.trim() ?? ''
  expect(code).toMatch(/^[0-9A-Z]{8}$/)
  return code
}

/** Recarrega "Meus ingressos" até a linha do código mostrar o rótulo esperado. */
async function waitTicketLabel(page: Page, code: string, label: string, timeoutMs = 10_000) {
  await expect
    .poll(
      async () => {
        await page.goto('/me/tickets')
        const row = page.getByTestId('ticket-row').filter({ has: page.getByTestId('ticket-code').getByText(code, { exact: true }) })
        return (await row.getByTestId('ticket-status').textContent())?.trim()
      },
      { timeout: timeoutMs, intervals: [500] },
    )
    .toBe(label)
}

/** Check-in pela seção da página de gestão; devolve o texto exibido. */
async function checkInOnPage(page: Page, eventId: string, code: string): Promise<string> {
  if (!page.url().endsWith(`/organizer/events/${eventId}`)) {
    await page.goto(`/organizer/events/${eventId}`)
  }
  await expect(page.getByTestId('management-page')).toHaveAttribute('data-event-id', eventId)
  const input = page.getByTestId('checkin-code-input')
  await input.fill(code)
  const message = page.getByTestId('checkin-message')
  await page.getByTestId('checkin-submit').click()
  // O campo só é limpo quando a resposta chega (a mensagem anterior some no envio).
  await expect(input).toHaveValue('')
  await expect(message).toBeVisible()
  return (await message.textContent()) ?? ''
}

test.describe('F05 — check-in na página de gestão', () => {
  test('[CT-F05-001][CT-F05-006][XAC-F03-F05-003] compra real confirmada: "Entrada liberada" e depois "Ingresso já utilizado"', async ({ browser }) => {
    const orgA = await session(browser, ORG_A)
    const participant = await session(browser, PARTICIPANT)
    const e1 = await publishedEvent(orgA.page, `E2E-F05 valido ${RUN}`)
    const c1 = await buy(participant.page, e1, '0001')
    await waitTicketLabel(participant.page, c1, 'Confirmado')

    expect(await checkInOnPage(orgA.page, e1, c1)).toBe(ENTRY_ALLOWED)
    await expect(orgA.page.getByTestId('checkin-message')).toHaveAttribute('data-outcome', 'ENTRY_ALLOWED')
    // CT-F05-013 (W7): o código verificado aparece à parte e o campo volta vazio e com foco.
    await expect(orgA.page.getByTestId('checkin-checked-code')).toContainText(c1.toUpperCase())
    await expect(orgA.page.getByTestId('checkin-code-input')).toBeFocused()
    // Reutilização: mesma página, mesmo código, digitado em minúsculas e com espaços.
    await orgA.page.getByTestId('checkin-code-input').fill(`  ${c1.toLowerCase()} `)
    await orgA.page.getByTestId('checkin-submit').click()
    await expect(orgA.page.getByTestId('checkin-message')).toHaveText(ALREADY_USED)
    await expect(orgA.page.getByTestId('checkin-checked-code')).toContainText(c1.toUpperCase())
    await expect(orgA.page.getByTestId('checkin-code-input')).toBeFocused()
    // Recarregar a página não "reabre" o ingresso.
    await orgA.page.reload()
    expect(await checkInOnPage(orgA.page, e1, c1)).toBe(ALREADY_USED)
    // O participante continua vendo o ingresso como Confirmado (status não muda).
    await waitTicketLabel(participant.page, c1, 'Confirmado')
    const mine = JSON.parse((await api(participant.page, 'GET', '/api/me/tickets')).body) as { code: string; status: string; checkedIn: boolean }[]
    expect(mine.find((t) => t.code === c1)).toMatchObject({ status: 'confirmed', checkedIn: true })
    await orgA.context.close()
    await participant.context.close()
  })

  test('[CT-F05-005][XAC-F03-F05-001][XAC-F03-F05-002] pendente e recusado reais: "Ingresso não confirmado"', async ({ browser }) => {
    const orgA = await session(browser, ORG_A)
    const participant = await session(browser, PARTICIPANT)
    const e1 = await publishedEvent(orgA.page, `E2E-F05 nao confirmado ${RUN}`)
    // Final 0004: recusa lenta (30–40 s), então segue pendente durante o teste.
    const pending = await buy(participant.page, e1, '0004')
    expect(await checkInOnPage(orgA.page, e1, pending)).toBe(NOT_CONFIRMED)
    // Final 0002: recusa rápida; depois de Recusado, a tentativa continua "não confirmado".
    const declined = await buy(participant.page, e1, '0002')
    await waitTicketLabel(participant.page, declined, 'Recusado')
    expect(await checkInOnPage(orgA.page, e1, declined)).toBe(NOT_CONFIRMED)
    await orgA.context.close()
    await participant.context.close()
  })

  test('[CT-F05-002][CT-F05-003][XAC-F02-F05-001][XAC-F03-F05-004] código inexistente e código de outro evento: "Ingresso inválido para este evento"', async ({ browser }) => {
    const orgA = await session(browser, ORG_A)
    const orgB = await session(browser, ORG_B)
    const participant = await session(browser, PARTICIPANT)
    const e1 = await publishedEvent(orgA.page, `E2E-F05 E1 ${RUN}`)
    const e2 = await publishedEvent(orgB.page, `E2E-F05 E2 ${RUN}`)
    expect(await checkInOnPage(orgA.page, e1, 'ZZZZZZZZ')).toBe(INVALID)

    const c3 = await buy(participant.page, e2, '0001')
    await waitTicketLabel(participant.page, c3, 'Confirmado')
    expect(await checkInOnPage(orgA.page, e1, c3)).toBe(INVALID)
    // C3 não foi usado: o dono de E2 faz o check-in legítimo.
    expect(await checkInOnPage(orgB.page, e2, c3)).toBe(ENTRY_ALLOWED)
    for (const s of [orgA, orgB, participant]) await s.context.close()
  })

  test('[CT-F05-009][XAC-F01-F05-001] isolamento: B, participante e visitante não veem a gestão de E1 nem fazem check-in', async ({ browser }) => {
    const orgA = await session(browser, ORG_A)
    const participant = await session(browser, PARTICIPANT)
    const name = `E2E-F05 isolamento ${RUN}`
    const e1 = await publishedEvent(orgA.page, name)
    const c1 = await buy(participant.page, e1, '0001')
    await waitTicketLabel(participant.page, c1, 'Confirmado')
    const managementPath = `/organizer/events/${e1}`
    const path = `/api/organizer/events/${e1}/check-ins`

    const orgB = await session(browser, ORG_B)
    await orgB.page.goto(managementPath)
    await expect(orgB.page.getByRole('heading', { name: 'Evento não encontrado' })).toBeVisible()
    await expect(orgB.page.getByTestId('checkin-code-input')).toHaveCount(0)
    await expect(orgB.page.getByText(name)).toHaveCount(0)
    const byB = await api(orgB.page, 'POST', path, { code: c1, organizerId: 'qualquer' })
    expect(byB.status).toBe(404)
    expect(byB.body).not.toContain('Entrada')
    expect(byB.body).not.toContain('Ingresso')

    await participant.page.goto(managementPath)
    await expect(participant.page.getByRole('heading', { name: 'Acesso negado' })).toBeVisible()
    expect((await api(participant.page, 'POST', path, { code: c1 })).status).toBe(403)

    const visitor = await browser.newContext()
    const vpage = await visitor.newPage()
    await vpage.goto(managementPath)
    await expect(vpage.getByTestId('login-page')).toBeVisible()
    expect((await api(vpage, 'POST', path, { code: c1 })).status).toBe(401)

    // Nada mudou: o dono ainda libera a entrada uma vez.
    expect(await checkInOnPage(orgA.page, e1, c1)).toBe(ENTRY_ALLOWED)
    for (const s of [orgA, orgB, participant]) await s.context.close()
    await visitor.close()
  })

  test('[CT-F05-011] evento cancelado: "Evento cancelado" no lugar do campo (status do evento simulado na rede)', async ({ browser }) => {
    // Sem a F06 não há como cancelar pela aplicação e o E2E não tem acesso ao banco: aqui só a
    // resposta do GET do evento é trocada para status "cancelled" para verificar a interface. A
    // regra no backend (rota responde "Evento cancelado") é provada em CheckInHttpIT/CheckInServiceIT
    // com fixture SQL, e o avaliador usa a fixture SQL do contrato (CT-F05-004/011).
    const orgA = await session(browser, ORG_A)
    const e1 = await publishedEvent(orgA.page, `E2E-F05 cancelado ${RUN}`)
    await orgA.page.route(`**/api/organizer/events/${e1}`, async (route) => {
      const response = await route.fetch()
      const event = await response.json()
      await route.fulfill({ response, json: { ...event, status: 'cancelled' } })
    })
    await orgA.page.goto(`/organizer/events/${e1}`)
    await expect(orgA.page.getByTestId('management-status')).toHaveAttribute('data-status', 'cancelled')
    await expect(orgA.page.getByTestId('checkin-event-cancelled')).toHaveText(CANCELLED)
    await expect(orgA.page.getByTestId('checkin-code-input')).toHaveCount(0)
    await orgA.context.close()
  })

  test('[CT-F05-012][XAC-F04-F05-001] ingresso vendido pela API de parceiros entra pela página e a API mostra checkedIn', async ({ browser }) => {
    const orgA = await session(browser, ORG_A)
    const e1 = await publishedEvent(orgA.page, `E2E-F05 parceiro ${RUN}`)
    // Cliente do parceiro sem cookies de sessão web: só a chave X-Api-Key.
    const partner = await browser.newContext()
    const request = partner.request
    const bought = await request.post(`/api/partner/events/${e1}/purchases`, {
      headers: { 'X-Api-Key': PARTNER_KEY },
      data: { buyerEmail: `f05-${RUN}@example.com`, cardNumber: card('0001') },
    })
    expect(bought.status()).toBe(202)
    const { ticketId, code } = (await bought.json()) as { ticketId: string; code: string }
    const ticket = async () =>
      (await (await request.get(`/api/partner/tickets/${ticketId}`, { headers: { 'X-Api-Key': PARTNER_KEY } })).json()) as {
        status: string
        checkedIn: boolean
      }
    await expect.poll(async () => (await ticket()).status, { timeout: 10_000, intervals: [500] }).toBe('confirmed')
    expect((await ticket()).checkedIn).toBe(false)

    expect(await checkInOnPage(orgA.page, e1, code)).toBe(ENTRY_ALLOWED)
    expect(await ticket()).toMatchObject({ status: 'confirmed', checkedIn: true })
    expect(await checkInOnPage(orgA.page, e1, code)).toBe(ALREADY_USED)
    await orgA.context.close()
    await partner.close()
  })
})
