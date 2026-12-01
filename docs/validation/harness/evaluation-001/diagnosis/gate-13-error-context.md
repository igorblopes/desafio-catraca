# Instructions

- Following Playwright test failed.
- Explain why, be concise, respect Playwright best practices.
- Provide a snippet of code with the fix, if possible.

# Test info

- Name: f07-dashboard.spec.ts >> F07 — painel na página de gestão >> [CT-F07-017][XAC-M-008][R07] 30 compras simultâneas pela API (lotação 5): 5 × 202, 25 × 409; o painel mostra 5 confirmados e 0 vagas em até 10 s
- Location: specs/f07-dashboard.spec.ts:204:3

# Error details

```
Error: expect(locator).toBeVisible() failed

Locator: getByTestId('dashboard-metrics')
Expected: visible
Timeout: 5000ms
Error: element(s) not found

Call log:
  - Expect "toBeVisible" getByTestId('dashboard-metrics') with timeout 5000ms
  - waiting for getByTestId('dashboard-metrics')

```

```yaml
- banner:
  - link "Catraca":
    - /url: /
  - navigation "Conta":
    - link "Entrar":
      - /url: /login
    - link "Criar conta":
      - /url: /register
- main:
  - heading "Entrar" [level=1]
  - form "Entrar":
    - text: E-mail
    - textbox "E-mail"
    - text: Senha
    - textbox "Senha"
    - button "Entrar"
  - paragraph:
    - text: Ainda não tem conta?
    - link "Criar conta de participante":
      - /url: /register
```

# Test source

```ts
  1   | import { expect, test, type Browser, type BrowserContext, type Page } from '@playwright/test'
  2   | 
  3   | // Jornadas E2E da F07 (TASK-F07-005, TASK-F07-007; CT-F07-001, 006, 009, 010, 012, 017) na aplicação
  4   | // real, com os tempos OFICIAIS do gateway (perfil padrão do ambiente efêmero dos gates: 0001 em
  5   | // 2–4 s). O painel é lido na própria página de gestão, como o organizador o vê, e conferido contra
  6   | // a rota HTTP. Validações do implementador; a avaliação independente executa o contrato em outra
  7   | // sessão. Nenhum número de cartão completo aparece em nome de teste ou mensagem (GATE-14).
  8   | const SEED_PASSWORD = process.env.E2E_SEED_PASSWORD ?? 'catraca-local-123'
  9   | const PARTNER_KEY = process.env.E2E_SEED_PARTNER_KEY ?? 'catraca-local-partner-key-2026'
  10  | const ORG_A = 'organizador.a@catraca.test'
  11  | const ORG_B = 'organizador.b@catraca.test'
  12  | const PARTICIPANT = 'participante@catraca.test'
  13  | const RUN = `${Date.now()}-${Math.floor(Math.random() * 1e4)}`
  14  | const LABELS = ['Confirmados', 'Pendentes', 'Check-ins', 'Vagas disponíveis', 'Receita', 'Estornados']
  15  | const IDS = ['metric-confirmed', 'metric-pending', 'metric-checkins', 'metric-available', 'metric-revenue', 'metric-refunded']
  16  | 
  17  | function card(last4: string): string {
  18  |   return `400000000000${last4}`
  19  | }
  20  | 
  21  | async function login(page: Page, email: string) {
  22  |   await page.goto('/login')
  23  |   await page.getByTestId('login-email').fill(email)
  24  |   await page.getByTestId('login-password').fill(SEED_PASSWORD)
  25  |   await page.getByTestId('login-submit').click()
  26  |   await expect(page.getByTestId('auth-identity')).toBeVisible()
  27  | }
  28  | 
  29  | async function api(page: Page, method: string, path: string, body?: unknown): Promise<{ status: number; body: string }> {
  30  |   return page.evaluate(
  31  |     async ({ method, path, body }) => {
  32  |       const token = document.cookie
  33  |         .split('; ')
  34  |         .find((c) => c.startsWith('XSRF-TOKEN='))
  35  |         ?.slice('XSRF-TOKEN='.length)
  36  |       const headers: Record<string, string> = { 'Content-Type': 'application/json' }
  37  |       if (token) headers['X-XSRF-TOKEN'] = decodeURIComponent(token)
  38  |       const response = await fetch(path, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) })
  39  |       return { status: response.status, body: await response.text() }
  40  |     },
  41  |     { method, path, body },
  42  |   )
  43  | }
  44  | 
  45  | /** API de parceiros pela chave da seed (sem cookies). */
  46  | async function partner(page: Page, method: 'GET' | 'POST', path: string, body?: unknown) {
  47  |   const response = await page.request.fetch(path, {
  48  |     method,
  49  |     headers: { 'X-Api-Key': PARTNER_KEY, ...(body ? { 'Content-Type': 'application/json' } : {}) },
  50  |     data: body === undefined ? undefined : JSON.stringify(body),
  51  |   })
  52  |   return { status: response.status(), json: (await response.json().catch(() => null)) as Record<string, unknown> | null }
  53  | }
  54  | 
  55  | async function session(browser: Browser, email: string): Promise<{ context: BrowserContext; page: Page }> {
  56  |   const context = await browser.newContext()
  57  |   const page = await context.newPage()
  58  |   await login(page, email)
  59  |   return { context, page }
  60  | }
  61  | 
  62  | async function publishedEvent(page: Page, name: string, capacity: number, priceCents: number): Promise<string> {
  63  |   const startsAt = new Date(Date.now() + 30 * 24 * 60 * 60 * 1000).toISOString()
  64  |   const created = await api(page, 'POST', '/api/organizer/events', { name, startsAt, venue: 'Sala F07', capacity, priceCents })
  65  |   expect(created.status).toBe(201)
  66  |   const id = JSON.parse(created.body).id as string
  67  |   expect((await api(page, 'POST', `/api/organizer/events/${id}/publish`)).status).toBe(200)
  68  |   return id
  69  | }
  70  | 
  71  | async function buyOnStorefront(page: Page, eventId: string, last4: string): Promise<string> {
  72  |   await page.goto(`/events/${eventId}`)
  73  |   await page.getByTestId('card-number').fill(card(last4))
  74  |   await page.getByTestId('buy-button').click()
  75  |   await expect(page.getByTestId('purchase-status')).toContainText('Pendente')
  76  |   return (await page.getByTestId('purchase-code').textContent())?.trim() ?? ''
  77  | }
  78  | 
  79  | async function partnerBuy(page: Page, eventId: string, last4: string): Promise<string> {
  80  |   const r = await partner(page, 'POST', `/api/partner/events/${eventId}/purchases`, { buyerEmail: `f07-${RUN}@example.com`, cardNumber: card(last4) })
  81  |   expect(r.status).toBe(202)
  82  |   return (r.json as { ticketId: string }).ticketId
  83  | }
  84  | 
  85  | async function partnerStatus(page: Page, ticketId: string): Promise<string> {
  86  |   return ((await partner(page, 'GET', `/api/partner/tickets/${ticketId}`)).json as { status: string }).status
  87  | }
  88  | 
  89  | /** Abre a página de gestão (recarregando) e devolve os seis valores exibidos no painel. */
  90  | async function panel(page: Page, eventId: string): Promise<string[]> {
  91  |   await page.goto(`/organizer/events/${eventId}`)
> 92  |   await expect(page.getByTestId('dashboard-metrics')).toBeVisible()
      |                                                       ^ Error: expect(locator).toBeVisible() failed
  93  |   return Promise.all(IDS.map(async (id) => ((await page.getByTestId(id).textContent()) ?? '').trim()))
  94  | }
  95  | 
  96  | async function dashboardJson(page: Page, eventId: string) {
  97  |   const r = await api(page, 'GET', `/api/organizer/events/${eventId}/dashboard`)
  98  |   expect(r.status).toBe(200)
  99  |   return JSON.parse(r.body) as Record<string, number>
  100 | }
  101 | 
  102 | async function editEvent(page: Page, eventId: string, name: string, capacity: number, priceCents: number) {
  103 |   const startsAt = new Date(Date.now() + 30 * 24 * 60 * 60 * 1000).toISOString()
  104 |   return api(page, 'PUT', `/api/organizer/events/${eventId}`, { name, startsAt, venue: 'Sala F07', capacity, priceCents })
  105 | }
  106 | 
  107 | test.describe('F07 — painel na página de gestão', () => {
  108 |   test('[CT-F07-001][CT-F07-010][CT-F07-009][CT-F07-016][XAC-F03-F07-001][XAC-F05-F07-001][XAC-M-003] R$ 350,00 com preço histórico nos dois canais; check-in só muda Check-ins; recarregar atualiza', async ({ browser }) => {
  109 |     test.setTimeout(90_000)
  110 |     const orgA = await session(browser, ORG_A)
  111 |     const participant = await session(browser, PARTICIPANT)
  112 |     const name = `E2E-F07 receita ${RUN}`
  113 |     const event = await publishedEvent(orgA.page, name, 3, 10_000)
  114 | 
  115 |     // Painel vazio na própria URL de gestão, com os seis rótulos exatos.
  116 |     expect(await panel(orgA.page, event)).toEqual(['0', '0', '0', '3', 'R$ 0,00', '0'])
  117 |     await expect(orgA.page).toHaveURL(new RegExp(`/organizer/events/${event}$`))
  118 |     await expect(orgA.page.getByTestId('dashboard-metrics').locator('dt')).toHaveText(LABELS)
  119 | 
  120 |     // Vitrine e API a R$ 100,00; preço muda para R$ 150,00; terceira compra pela API.
  121 |     const c1 = await buyOnStorefront(participant.page, event, '0001')
  122 |     const t2 = await partnerBuy(orgA.page, event, '0001')
  123 |     // Pendentes ocupam vaga: confirmados + pendentes = 2 e 1 vaga, qualquer que seja o instante.
  124 |     const early = await dashboardJson(orgA.page, event)
  125 |     expect(early.confirmed + early.pending).toBe(2)
  126 |     expect(early.availableSeats).toBe(1)
  127 |     expect(early.revenueCents).toBe(early.confirmed * 10_000)
  128 |     await expect.poll(() => partnerStatus(orgA.page, t2), { timeout: 10_000, intervals: [500] }).toBe('confirmed')
  129 |     await expect.poll(async () => (await dashboardJson(orgA.page, event)).confirmed, { timeout: 10_000, intervals: [500] }).toBe(2)
  130 |     expect((await editEvent(orgA.page, event, name, 3, 15_000)).status).toBe(200)
  131 |     const t3 = await partnerBuy(orgA.page, event, '0001')
  132 |     await expect.poll(() => partnerStatus(orgA.page, t3), { timeout: 10_000, intervals: [500] }).toBe('confirmed')
  133 | 
  134 |     // Recarregar mostra o estado novo (tempo real não é exigido).
  135 |     expect(await panel(orgA.page, event)).toEqual(['3', '0', '0', '0', 'R$ 350,00', '0'])
  136 |     expect(await dashboardJson(orgA.page, event)).toEqual({ confirmed: 3, pending: 0, checkIns: 0, availableSeats: 0, revenueCents: 35000, refunded: 0 })
  137 |     await orgA.page.screenshot({ path: test.info().outputPath('f07-painel-350.png'), fullPage: true })
  138 | 
  139 |     // Check-in pela seção da mesma página; repetido = "Ingresso já utilizado".
  140 |     for (const expected of ['Entrada liberada', 'Ingresso já utilizado']) {
  141 |       await orgA.page.getByTestId('checkin-code-input').fill(c1)
  142 |       await orgA.page.getByTestId('checkin-submit').click()
  143 |       await expect(orgA.page.getByTestId('checkin-message')).toHaveText(expected)
  144 |     }
  145 |     expect(await panel(orgA.page, event)).toEqual(['3', '0', '1', '0', 'R$ 350,00', '0'])
  146 | 
  147 |     // Novo preço sem nova compra: a receita não muda.
  148 |     expect((await editEvent(orgA.page, event, name, 3, 20_000)).status).toBe(200)
  149 |     expect(await panel(orgA.page, event)).toEqual(['3', '0', '1', '0', 'R$ 350,00', '0'])
  150 | 
  151 |     await orgA.context.close()
  152 |     await participant.context.close()
  153 |   })
  154 | 
  155 |   test('[CT-F07-006][AC-F07-013][XAC-F01-F07-001][R13] painel só do dono: B, participante e visitante não veem números', async ({ browser }) => {
  156 |     const orgA = await session(browser, ORG_A)
  157 |     const event = await publishedEvent(orgA.page, `E2E-F07 isolamento ${RUN}`, 5, 10_000)
  158 |     expect(await panel(orgA.page, event)).toEqual(['0', '0', '0', '5', 'R$ 0,00', '0'])
  159 | 
  160 |     const orgB = await session(browser, ORG_B)
  161 |     await orgB.page.goto(`/organizer/events/${event}`)
  162 |     await expect(orgB.page.getByTestId('management-not-found')).toBeVisible()
  163 |     await expect(orgB.page.getByTestId('dashboard-metrics')).toHaveCount(0)
  164 |     const direct = await api(orgB.page, 'GET', `/api/organizer/events/${event}/dashboard`)
  165 |     expect(direct.status).toBe(404)
  166 |     expect(JSON.parse(direct.body).error).toBe('not_found')
  167 | 
  168 |     const participant = await session(browser, PARTICIPANT)
  169 |     expect((await api(participant.page, 'GET', `/api/organizer/events/${event}/dashboard`)).status).toBe(403)
  170 |     await participant.page.goto(`/organizer/events/${event}`)
  171 |     await expect(participant.page.getByTestId('dashboard-metrics')).toHaveCount(0)
  172 | 
  173 |     const visitor = await browser.newContext()
  174 |     const visitorPage = await visitor.newPage()
  175 |     expect((await visitorPage.request.get(`/api/organizer/events/${event}/dashboard`)).status()).toBe(401)
  176 |     expect((await visitorPage.request.get(`/api/organizer/events/${event}/dashboard`, { headers: { 'X-Api-Key': PARTNER_KEY } })).status()).toBe(401)
  177 |     await visitorPage.goto(`/organizer/events/${event}`)
  178 |     await expect(visitorPage.getByTestId('dashboard-metrics')).toHaveCount(0)
  179 | 
  180 |     await Promise.all([orgA.context.close(), orgB.context.close(), participant.context.close(), visitor.close()])
  181 |   })
  182 | 
  183 |   test('[CT-F07-012][XAC-M-004][XAC-F06-F07-001] check-in e depois cancelamento pela página: Check-ins 0, Receita R$ 0,00, Estornados 1, painel continua acessível', async ({ browser }) => {
  184 |     test.setTimeout(60_000)
  185 |     const orgA = await session(browser, ORG_A)
  186 |     const participant = await session(browser, PARTICIPANT)
  187 |     const event = await publishedEvent(orgA.page, `E2E-F07 cancelamento ${RUN}`, 4, 12_550)
  188 |     const code = await buyOnStorefront(participant.page, event, '0001')
  189 |     await expect.poll(async () => (await dashboardJson(orgA.page, event)).confirmed, { timeout: 10_000, intervals: [500] }).toBe(1)
  190 |     expect((await api(orgA.page, 'POST', `/api/organizer/events/${event}/check-ins`, { code })).status).toBe(200)
  191 |     expect(await panel(orgA.page, event)).toEqual(['1', '0', '1', '3', 'R$ 125,50', '0'])
  192 | 
```