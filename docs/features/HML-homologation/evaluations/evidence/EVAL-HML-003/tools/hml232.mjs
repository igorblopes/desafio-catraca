// Passo 23.2 / EVAL-HML-003 — fluxo oficial do avaliador (brief), passos 2–14 e 16, pela interface
// (Playwright/Chromium, testids do próprio frontend) e pela API de parceiros. Escrito nesta sessão;
// não faz parte do produto. Roda dentro da imagem construída de tests/e2e/Dockerfile do clone avaliado.
// Uso: node hml232.mjs <p02_11|p12_14|p16|p15ui E4|E5>
// Variáveis: WEB, KEY, SEED_PWD, NEW_PWD (valores de demonstração da seed, README §5).
import { chromium } from '@playwright/test'
import fs from 'node:fs'

const WEB = (process.env.WEB || 'http://host.docker.internal:8080').replace(/\/$/, '')
const API = WEB
const KEY = process.env.KEY
const SEED_PWD = process.env.SEED_PWD
const NEW_PWD = process.env.NEW_PWD
const OUT = '/work/evidence'
const STATE = '/work/state.json'
const [PHASE, ARG] = process.argv.slice(2)
fs.mkdirSync(`${OUT}/screens`, { recursive: true })
fs.mkdirSync(`${OUT}/timeline`, { recursive: true })
const state = fs.existsSync(STATE) ? JSON.parse(fs.readFileSync(STATE, 'utf8')) : {}
const save = () => fs.writeFileSync(STATE, JSON.stringify(state, null, 2))
const TL = `${OUT}/timeline/${PHASE}${ARG ? '-' + ARG : ''}.jsonl`
const log = (kind, data = {}) => { const l = { at: new Date().toISOString(), ms: Date.now(), kind, ...data }; fs.appendFileSync(TL, JSON.stringify(l) + '\n'); console.log(JSON.stringify(l)); return l }
let failures = 0
const check = (step, desc, expected, observed, ok) => { if (!ok) failures++; fs.appendFileSync(`${OUT}/checks.jsonl`, JSON.stringify({ at: new Date().toISOString(), step, desc, expected, observed, result: ok ? 'PASS' : 'FAIL' }) + '\n'); log('check', { step, desc, expected, observed, result: ok ? 'PASS' : 'FAIL' }) }
const sleep = (ms) => new Promise((r) => setTimeout(r, ms))
const ORG_A = 'organizador.a@catraca.test', ORG_B = 'organizador.b@catraca.test', PART = 'participante@catraca.test'
const CARD = (f) => `400000000000${f}`

async function partner(method, path, body, key = KEY) {
  const h = { Accept: 'application/json' }
  if (key !== null) h['X-Api-Key'] = key
  if (body !== undefined) h['Content-Type'] = 'application/json'
  const r = await fetch(API + path, { method, headers: h, body: body === undefined ? undefined : JSON.stringify(body) })
  const text = await r.text(); let json; try { json = JSON.parse(text) } catch { json = text.slice(0, 300) }
  const rec = { method, path, status: r.status, json }
  fs.appendFileSync(`${OUT}/http.jsonl`, JSON.stringify({ at: new Date().toISOString(), phase: PHASE, ...rec, sentKey: key === null ? 'none' : key === KEY ? 'valid' : 'invalid' }) + '\n')
  return rec
}
const listed = async (id) => (await partner('GET', '/api/partner/events')).json.find?.((e) => e.id === id)
async function until(fn, ok, limit, every = 250) { const s = Date.now(); let v; while (Date.now() - s < limit) { v = await fn(); if (ok(v)) return { ok: true, v, ms: Date.now() - s }; await sleep(every) } return { ok: false, v, ms: Date.now() - s } }

let browser
async function session(email, pwd = SEED_PWD) {
  const ctx = await browser.newContext({ baseURL: WEB, locale: 'pt-BR', timezoneId: 'America/Sao_Paulo', viewport: { width: 1280, height: 900 } })
  const page = await ctx.newPage()
  if (email) {
    await page.goto('/login')
    await page.getByTestId('login-email').fill(email)
    await page.getByTestId('login-password').fill(pwd)
    await page.getByTestId('login-submit').click()
    await page.getByTestId('auth-identity').waitFor({ timeout: 15000 })
  }
  return { ctx, page }
}
const shot = async (page, name) => { await page.screenshot({ path: `${OUT}/screens/${name}.png`, fullPage: true }) }
const text = async (loc) => ((await loc.textContent({ timeout: 10000 })) ?? '').trim()
function localInput(days) { const d = new Date(Date.now() + days * 86400e3); const p = (n) => String(n).padStart(2, '0'); const br = new Date(d.toLocaleString('en-US', { timeZone: 'America/Sao_Paulo' })); return `${br.getFullYear()}-${p(br.getMonth() + 1)}-${p(br.getDate())}T${p(br.getHours())}:${p(br.getMinutes())}` }
function nextMonth() { const n = new Date(); const d = new Date(n.getFullYear(), n.getMonth() + 1, 15, 20, 0); const p = (x) => String(x).padStart(2, '0'); return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}T20:00` }
async function createEvent(page, { name, startsAt, capacity, price }) {
  await page.goto('/organizer/events/new')
  await page.getByTestId('event-name').fill(name)
  await page.getByTestId('event-starts-at').fill(startsAt)
  await page.getByTestId('event-venue').fill('Bar da Homologação')
  await page.getByTestId('event-capacity').fill(String(capacity))
  await page.getByTestId('event-price-input').fill(price)
  await page.getByTestId('event-submit').click()
}
async function createAndOpen(page, v) {
  await createEvent(page, v)
  await page.getByTestId('management-page').waitFor({ timeout: 15000 })
  const id = new URL(page.url()).pathname.split('/').pop()
  return id
}
async function publish(page, id) {
  await page.goto(`/organizer/events/${id}`)
  await page.getByTestId('management-publish').click()
  await page.getByTestId('management-status').filter({ hasText: 'Publicado' }).waitFor({ timeout: 10000 })
}
async function metrics(page, id) {
  await page.goto(`/organizer/events/${id}`)
  await page.getByTestId('dashboard-metrics').waitFor({ timeout: 10000 })
  const m = {}
  for (const k of ['confirmed', 'pending', 'checkins', 'available', 'revenue', 'refunded']) m[k] = await text(page.getByTestId(`metric-${k}`))
  return m
}
const has = (s, v) => s.replace(/\s+/g, ' ').includes(v)
async function checkin(page, id, code) {
  if (!page.url().endsWith(`/organizer/events/${id}`)) await page.goto(`/organizer/events/${id}`)
  const input = page.getByTestId('checkin-code-input')
  await input.fill(code)
  await page.getByTestId('checkin-submit').click()
  await page.waitForFunction(() => { const i = document.querySelector('[data-testid="checkin-code-input"]'); return i && i.value === '' }, null, { timeout: 10000 })
  return text(page.getByTestId('checkin-message'))
}
async function myTicket(page, code) {
  await page.goto('/me/tickets')
  await page.getByTestId('ticket-row').first().waitFor({ timeout: 10000 })
  const row = page.getByTestId('ticket-row').filter({ hasText: code })
  if (await row.count() === 0) return null
  return { status: await text(row.getByTestId('ticket-status')), event: await text(row.getByTestId('ticket-event')) }
}

async function p02_11() {
  const RUN = new Date().toISOString().slice(0, 19).replace(/[-:T]/g, '')
  const E1 = `E1 HML003 ${RUN}`
  const A = await session(ORG_A)
  // Passo 2
  await createEvent(A.page, { name: E1, startsAt: nextMonth(), capacity: 2, price: '100,00' })
  await A.page.getByTestId('management-page').waitFor()
  const e1 = new URL(A.page.url()).pathname.split('/').pop(); state.E1 = e1; state.E1name = E1; save()
  await shot(A.page, 'p02-e1-rascunho')
  check(2, 'E1 criado em rascunho', 'Rascunho', await text(A.page.getByTestId('management-status')), (await text(A.page.getByTestId('management-status'))) === 'Rascunho')
  const V = await session(null)
  await V.page.goto('/'); await V.page.getByRole('heading', { level: 1, name: 'Eventos' }).waitFor()
  const cards = await V.page.getByTestId('event-card').filter({ hasText: E1 }).count()
  await shot(V.page, 'p02-vitrine-visitante')
  check(2, 'vitrine (deslogado) não mostra E1', 0, cards, cards === 0)
  const inApi = await listed(e1)
  check(2, 'listagem da API não mostra E1', 'ausente', inApi ? 'presente' : 'ausente', !inApi)
  // Passo 3
  await createEvent(A.page, { name: `Ontem HML003 ${RUN}`, startsAt: localInput(-1), capacity: 2, price: '100,00' })
  const err = await text(A.page.getByTestId('event-form-error'))
  await shot(A.page, 'p03-data-passada')
  const mine = await A.page.evaluate(async () => (await fetch('/api/organizer/events')).text())
  check(3, 'data de ontem rejeitada (mensagem e nada criado)', 'erro de data + evento ausente', `${err} | criado=${mine.includes('Ontem HML003')}`, err.length > 0 && !mine.includes(`Ontem HML003 ${RUN}`))
  // Passo 4
  await publish(A.page, e1)
  const l4 = await listed(e1)
  check(4, 'E1 na API com availableSeats 2 e priceCents 10000', '2/10000', `${l4?.availableSeats}/${l4?.priceCents}`, l4?.availableSeats === 2 && l4?.priceCents === 10000)
  await V.page.goto('/'); const c4 = await V.page.getByTestId('event-card').filter({ hasText: E1 }).count()
  await shot(V.page, 'p04-vitrine-com-e1')
  check(4, 'E1 aparece na vitrine', 1, c4, c4 === 1)
  // Passo 5
  const P = await session(null)
  const email = `participante.hml003.${RUN}@example.com`
  await P.page.goto('/register')
  await P.page.getByTestId('register-name').fill('Participante HML003')
  await P.page.getByTestId('register-email').fill(email)
  await P.page.getByTestId('register-password').fill(NEW_PWD)
  await P.page.getByTestId('register-submit').click()
  await P.page.getByTestId('auth-identity').waitFor({ timeout: 15000 })
  await shot(P.page, 'p05-cadastro-ok')
  check(5, 'conta nova de participante criada pela interface', 'logado', 'logado', true)
  await P.page.goto(`/events/${e1}`)
  await P.page.getByTestId('card-number').fill(CARD('0001'))
  const t5 = Date.now()
  await P.page.getByTestId('buy-button').click()
  await P.page.getByTestId('purchase-code').waitFor({ timeout: 10000 })
  const C1 = await text(P.page.getByTestId('purchase-code')); state.C1 = C1; save()
  await shot(P.page, 'p05-compra-aceita')
  const first = await myTicket(P.page, C1)
  await shot(P.page, 'p05-meus-ingressos-1')
  check(5, 'Meus ingressos logo após a compra mostra o ingresso pendente (ou já confirmado, se o gateway respondeu)', 'Pendente', `${first?.status} @${Date.now() - t5}ms`, first?.status === 'Pendente' || (first?.status === 'Confirmado' && Date.now() - t5 >= 2000))
  const conf = await until(async () => (await myTicket(P.page, C1))?.status, (s) => s === 'Confirmado', 5000 - (Date.now() - t5), 400)
  await shot(P.page, 'p05-meus-ingressos-confirmado')
  check(5, 'confirmado em até 5 s (recarregando), com evento e código', 'Confirmado ≤5000ms', `${conf.v} em ${Date.now() - t5}ms`, conf.ok && Date.now() - t5 <= 5000 + 600)
  // Passo 6
  const b6 = await partner('POST', `/api/partner/events/${e1}/purchases`, { buyerEmail: 't2@example.com', cardNumber: CARD('0004') })
  const t6 = Date.now(); state.T2 = b6.json?.ticketId; state.C2 = b6.json?.code; save()
  check(6, 'compra API 0004 → 202 pending', '202 pending', `${b6.status} ${b6.json?.status}`, b6.status === 202 && b6.json?.status === 'pending')
  const l6 = await listed(e1)
  check(6, 'E1 com availableSeats 0', 0, l6?.availableSeats, l6?.availableSeats === 0)
  // Passo 7
  const b7 = await partner('POST', `/api/partner/events/${e1}/purchases`, { buyerEmail: 't7@example.com', cardNumber: CARD('0001') })
  check(7, 'compra API 0001 antes de 30 s → 409 sold_out', '409 sold_out', `${b7.status} ${b7.json?.error} @${Date.now() - t6}ms`, b7.status === 409 && b7.json?.error === 'sold_out' && Date.now() - t6 < 30000)
  await P.page.goto('/'); const badge = await text(P.page.getByTestId('event-card').filter({ hasText: E1 }).getByTestId('sold-out-badge'))
  await shot(P.page, 'p07-vitrine-esgotado')
  check(7, 'vitrine mostra Ingressos esgotados ao participante', 'Ingressos esgotados', `${badge} @${Date.now() - t6}ms`, badge === 'Ingressos esgotados' && Date.now() - t6 < 30000)
  // Passo 8
  await sleep(Math.max(0, 45000 - (Date.now() - t6)))
  const g8 = await partner('GET', `/api/partner/tickets/${state.T2}`); const l8 = await listed(e1)
  check(8, 'após 45 s: T2 declined e availableSeats 1', 'declined / 1', `${g8.json?.status} / ${l8?.availableSeats} @${Date.now() - t6}ms`, g8.json?.status === 'declined' && l8?.availableSeats === 1)
  const b8 = await partner('POST', `/api/partner/events/${e1}/purchases`, { buyerEmail: 't3@example.com', cardNumber: CARD('0001') })
  const w8 = await until(async () => (await partner('GET', `/api/partner/tickets/${b8.json?.ticketId}`)).json?.status, (s) => s === 'confirmed', 5000)
  check(8, 'T3 (0001) confirmed em até 5 s', '202 → confirmed ≤5 s', `${b8.status} → ${w8.v} em ${w8.ms}ms`, b8.status === 202 && w8.ok)
  // Passo 9
  await A.page.goto(`/organizer/events/${e1}`)
  await A.page.getByTestId('event-capacity').fill('1'); await A.page.getByTestId('event-submit').click()
  const m9 = await text(A.page.locator('[data-testid="event-form-error"],[data-testid="management-message"]').first())
  await shot(A.page, 'p09-reducao-rejeitada')
  const cap9 = (await A.page.evaluate(async (id) => (await (await fetch(`/api/organizer/events/${id}`)).json()).capacity, e1))
  check(9, 'reduzir lotação para 1 é rejeitado', 'erro, lotação 2', `${m9} | capacidade=${cap9}`, cap9 === 2 && m9.length > 0)
  await A.page.goto(`/organizer/events/${e1}`)
  await A.page.getByTestId('event-capacity').fill('3'); await A.page.getByTestId('event-price-input').fill('150,00'); await A.page.getByTestId('event-submit').click()
  await A.page.getByTestId('management-price').filter({ hasText: 'R$ 150,00' }).waitFor({ timeout: 10000 })
  check(9, 'preço R$ 150,00 e lotação 3 aceitos', 'R$ 150,00 / 3', `${await text(A.page.getByTestId('management-price'))} / ${await text(A.page.getByTestId('management-capacity'))}`, true)
  const b9 = await partner('POST', `/api/partner/events/${e1}/purchases`, { buyerEmail: 't4@example.com', cardNumber: CARD('0001') })
  const w9 = await until(async () => (await partner('GET', `/api/partner/tickets/${b9.json?.ticketId}`)).json?.status, (s) => s === 'confirmed', 6000)
  check(9, 'T4 confirmado', 'confirmed', `${b9.status} → ${w9.v}`, w9.ok)
  const m9b = await metrics(A.page, e1); await shot(A.page, 'p09-painel-e1')
  check(9, 'painel E1 3/0/0/0/R$ 350,00/0', 'C3 P0 K0 V0 R$ 350,00 E0', JSON.stringify(m9b), m9b.confirmed === '3' && m9b.pending === '0' && m9b.checkins === '0' && m9b.available === '0' && has(m9b.revenue, 'R$ 350,00') && m9b.refunded === '0')
  // Passo 10
  const r1 = await checkin(A.page, e1, state.C1), r2 = await checkin(A.page, e1, state.C1), r3 = await checkin(A.page, e1, state.C2), r4 = await checkin(A.page, e1, 'ZZZZZZZZ')
  await shot(A.page, 'p10-checkins')
  check(10, 'C1 → Entrada liberada', 'Entrada liberada', r1, r1 === 'Entrada liberada')
  check(10, 'C1 de novo → Ingresso já utilizado', 'Ingresso já utilizado', r2, r2 === 'Ingresso já utilizado')
  check(10, 'C2 → Ingresso não confirmado', 'Ingresso não confirmado', r3, r3 === 'Ingresso não confirmado')
  check(10, 'ZZZZZZZZ → Ingresso inválido para este evento', 'Ingresso inválido para este evento', r4, r4 === 'Ingresso inválido para este evento')
  const m10 = await metrics(A.page, e1)
  check(10, 'painel com Check-ins 1 (receita e vagas inalteradas)', 'K1, R$ 350,00, V0', JSON.stringify(m10), m10.checkins === '1' && has(m10.revenue, 'R$ 350,00') && m10.available === '0')
  const addr = `/organizer/events/${e1}`; state.addr = addr; save()
  // Passo 11
  const B = await session(ORG_B)
  await B.page.goto('/organizer/events'); await B.page.getByRole('heading', { level: 1, name: 'Meus eventos' }).waitFor()
  const bl = await B.page.getByText(E1).count(); await shot(B.page, 'p11-lista-b')
  check(11, 'lista de B não mostra E1', 0, bl, bl === 0)
  await B.page.goto(addr); await B.page.waitForTimeout(1500)
  const bt = await B.page.locator('body').innerText(); await shot(B.page, 'p11-b-endereco-e1')
  check(11, 'B no endereço de E1 não vê dados de E1', 'sem nome/números', bt.slice(0, 160), !bt.includes(E1) && !bt.includes('R$ 350,00') && !bt.includes(state.C1))
  const e2 = await createAndOpen(B.page, { name: `E2 HML003 ${RUN}`, startsAt: nextMonth(), capacity: 1, price: '20,00' }); await publish(B.page, e2); state.E2 = e2; save()
  const l11 = await listed(e2)
  const b11 = await partner('POST', `/api/partner/events/${l11?.id}/purchases`, { buyerEmail: 'c3@example.com', cardNumber: CARD('0001') }); state.C3 = b11.json?.code; save()
  check(11, 'E2 de B publicado, listado e comprado pela API', '202', `${b11.status} listed=${!!l11}`, b11.status === 202 && !!l11)
  const SP = await session(PART); await SP.page.goto(addr); await SP.page.waitForTimeout(1500)
  const st = await SP.page.locator('body').innerText(); await shot(SP.page, 'p11-participante-endereco-e1')
  check(11, 'participante da seed no endereço de E1 não vê dados', 'sem dados', st.slice(0, 160), !st.includes(E1) && !st.includes('R$ 350,00'))
  const V2 = await session(null); await V2.page.goto(addr); await V2.page.waitForTimeout(1500)
  const vt = await V2.page.locator('body').innerText(); await shot(V2.page, 'p11-visitante-endereco-e1')
  check(11, 'visitante no endereço de E1 não vê dados', 'sem dados', vt.slice(0, 160), !vt.includes(E1) && !vt.includes('R$ 350,00'))
  const r11 = await checkin(A.page, e1, state.C3)
  check(11, 'C3 no check-in de E1 → Ingresso inválido para este evento', 'Ingresso inválido para este evento', r11, r11 === 'Ingresso inválido para este evento')
}

async function p12_14() {
  const RUN = new Date().toISOString().slice(0, 19).replace(/[-:T]/g, '')
  const A = await session(ORG_A)
  const e3 = await createAndOpen(A.page, { name: `E3 HML003 ${RUN}`, startsAt: nextMonth(), capacity: 5, price: '50,00' }); await publish(A.page, e3); state.E3 = e3; save()
  await A.page.goto(`/organizer/events/${e3}`)
  const b5 = await partner('POST', `/api/partner/events/${e3}/purchases`, { buyerEmail: 't5@example.com', cardNumber: CARD('0003') }); const t5 = Date.now()
  const b6 = await partner('POST', `/api/partner/events/${e3}/purchases`, { buyerEmail: 't6@example.com', cardNumber: CARD('0001') })
  state.T5 = b5.json?.ticketId; state.T6 = b6.json?.ticketId; state.C6 = b6.json?.code; save()
  check(12, 'T5 (0003) e T6 (0001) aceitos', '202/202', `${b5.status}/${b6.status}`, b5.status === 202 && b6.status === 202)
  const w6 = await until(async () => (await partner('GET', `/api/partner/tickets/${state.T6}`)).json?.status, (s) => s === 'confirmed', 8000)
  check(12, 'T6 confirmed antes do cancelamento', 'confirmed', `${w6.v} @${Date.now() - t5}ms`, w6.ok)
  await A.page.getByTestId('management-action-cancel').click()
  await A.page.getByTestId('cancel-dialog').waitFor()
  const tc = Date.now()
  await A.page.getByTestId('cancel-confirm').click()
  await A.page.getByTestId('management-status').filter({ hasText: 'Cancelado' }).waitFor({ timeout: 10000 })
  check(12, 'E3 cancelado antes de 30 s da compra de T5', '<30000ms', `${tc - t5}ms`, tc - t5 < 30000)
  await shot(A.page, 'p12-e3-cancelado')
  // Passo 13
  const l13 = await listed(e3); const V = await session(null); await V.page.goto('/'); await V.page.getByRole('heading', { level: 1, name: 'Eventos' }).waitFor()
  const vc = await V.page.getByTestId('event-card').filter({ hasText: `E3 HML003 ${RUN}` }).count()
  check(13, 'E3 fora da vitrine e da API', 'ausente/ausente', `${vc}/${l13 ? 'presente' : 'ausente'}`, vc === 0 && !l13)
  const b13 = await partner('POST', `/api/partner/events/${e3}/purchases`, { buyerEmail: 'x@example.com', cardNumber: CARD('0001') })
  check(13, 'compra de E3 → 404 event_not_available', '404 event_not_available', `${b13.status} ${b13.json?.error}`, b13.status === 404 && b13.json?.error === 'event_not_available')
  const conv = await until(async () => [(await partner('GET', `/api/partner/tickets/${state.T6}`)).json?.status, (await partner('GET', `/api/partner/tickets/${state.T5}`)).json?.status].join('/'), (s) => s === 'refunded/cancelled', 10000 - (Date.now() - tc))
  check(13, 'em até 10 s: T6 refunded e T5 cancelled', 'refunded/cancelled ≤10 s', `${conv.v} em ${Date.now() - tc}ms do cancelamento`, conv.ok)
  await A.page.reload(); await A.page.getByTestId('management-page').waitFor()
  const editable = await A.page.getByTestId('event-submit').count(); const editRes = await A.page.evaluate(async (id) => { const t = document.cookie.split('; ').find((c) => c.startsWith('XSRF-TOKEN='))?.slice(11); const r = await fetch(`/api/organizer/events/${id}`, { method: 'PUT', headers: { 'Content-Type': 'application/json', 'X-XSRF-TOKEN': decodeURIComponent(t || '') }, body: JSON.stringify({ name: 'x', startsAt: new Date(Date.now() + 40 * 864e5).toISOString(), venue: 'x', capacity: 9, priceCents: 1000 }) }); return `${r.status} ${await r.text()}` }, e3)
  await shot(A.page, 'p13-gestao-e3-sem-edicao')
  check(13, 'página de gestão de E3 não permite editar (sem formulário; backend recusa)', 'form ausente; PUT 409/422', `form=${editable}; PUT ${editRes.slice(0, 80)}`, editable === 0 && /^4\d\d/.test(editRes))
  // Passo 14
  await sleep(Math.max(0, 45000 - (Date.now() - t5)))
  const g14 = await partner('GET', `/api/partner/tickets/${state.T5}`)
  check(14, 'após 45 s da compra de T5: T5 continua cancelled', 'cancelled', `${g14.json?.status} @${Date.now() - t5}ms`, g14.json?.status === 'cancelled')
  await A.page.goto(`/organizer/events/${e3}`)
  let r14
  if (await A.page.getByTestId('checkin-code-input').count()) r14 = await checkin(A.page, e3, state.C6); else r14 = await text(A.page.getByTestId('checkin-event-cancelled'))
  check(14, 'C6 no check-in de E3 → Evento cancelado', 'Evento cancelado', r14, r14 === 'Evento cancelado')
  const m14 = await metrics(A.page, e3); await shot(A.page, 'p14-painel-e3')
  check(14, 'painel E3 0/0/0/0/R$ 0,00/1', 'C0 P0 K0 V0 R$ 0,00 E1', JSON.stringify(m14), m14.confirmed === '0' && m14.pending === '0' && m14.checkins === '0' && m14.available === '0' && has(m14.revenue, 'R$ 0,00') && m14.refunded === '1')
}

async function p15ui(label) {
  const id = state[label]; const A = await session(ORG_A)
  const m = await metrics(A.page, id); await shot(A.page, `p15-painel-${label}`)
  check(15, `painel ${label} (interface) Confirmados 5 e Vagas 0`, 'C5 V0', JSON.stringify(m), m.confirmed === '5' && m.available === '0')
}
async function p15prep(label) {
  const A = await session(ORG_A)
  const id = await createAndOpen(A.page, { name: `${label} HML003 ${new Date().toISOString()}`, startsAt: nextMonth(), capacity: 5, price: '10,00' }); await publish(A.page, id)
  state[label] = id; save(); fs.writeFileSync(`/work/${label}.id`, id)
  log('event', { label, id })
}

async function p16() {
  const fake = '00000000-0000-0000-0000-000000000000'
  const ev = (await partner('GET', '/api/partner/events')).json[0]?.id || fake
  for (const [m, p, b] of [['GET', '/api/partner/events'], ['POST', `/api/partner/events/${ev}/purchases`, { buyerEmail: 'z@example.com', cardNumber: CARD('0001') }], ['GET', `/api/partner/tickets/${state.T2 || fake}`]]) {
    for (const k of [null, 'chave-errada']) { const r = await partner(m, p, b, k); check(16, `${m} ${p.replace(ev, '{id}')} ${k === null ? 'sem cabeçalho' : 'chave errada'}`, '401 unauthorized', `${r.status} ${r.json?.error}`, r.status === 401 && r.json?.error === 'unauthorized') }
  }
  const r1 = await partner('POST', `/api/partner/events/${ev}/purchases`, { buyerEmail: 'z@example.com', cardNumber: '123' })
  check(16, 'cardNumber 123 → 422 invalid_request', '422 invalid_request', `${r1.status} ${r1.json?.error}`, r1.status === 422 && r1.json?.error === 'invalid_request')
  const r2 = await partner('GET', `/api/partner/tickets/${fake}`)
  check(16, 'ticketId inexistente → 404 ticket_not_found', '404 ticket_not_found', `${r2.status} ${r2.json?.error}`, r2.status === 404 && r2.json?.error === 'ticket_not_found')
}

browser = await chromium.launch()
try {
  if (PHASE === 'p02_11') await p02_11()
  else if (PHASE === 'p12_14') await p12_14()
  else if (PHASE === 'p15prep') await p15prep(ARG)
  else if (PHASE === 'p15ui') await p15ui(ARG)
  else if (PHASE === 'p16') await p16()
  else throw new Error('fase inválida')
} catch (e) { failures++; log('error', { message: String(e?.stack || e).slice(0, 2000) }) } finally { await browser.close() }
log('end', { failures })
process.exit(failures ? 1 : 0)
