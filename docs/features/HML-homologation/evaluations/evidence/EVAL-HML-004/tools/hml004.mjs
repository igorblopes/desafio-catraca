// EVAL-HML-004 — fluxo do avaliador (passos 2–16), adaptado de docs/audit/final-audit-001/tools/hml242.mjs (browser remoto via playwright run-server no container oficial).
// Uso: node hml242.mjs <dirEvidencias>   (ambiente já no ar por ./scripts/up.sh)
import { chromium } from 'playwright'
import fs from 'node:fs'
import { execFileSync } from 'node:child_process'
const CARD = (last4) => '400000000000' + last4 // cartões de teste do brief, sem o número completo no arquivo versionado

const OUT = process.argv[2]
fs.mkdirSync(`${OUT}/screens`, { recursive: true })
const WEB = 'http://localhost:8080'
const API = 'http://localhost:8080'
const KEY = 'catraca-local-partner-key-2026'
const PWD = 'catraca-local-123'
const A = 'organizador.a@catraca.test', B = 'organizador.b@catraca.test', P = 'participante@catraca.test'
const T0 = Date.now()
const ts = () => new Date().toISOString()
const log = (o) => fs.appendFileSync(`${OUT}/timeline.jsonl`, JSON.stringify({ t: ts(), ...o }) + '\n')
const results = {}
function check(step, name, ok, observed) {
  fs.appendFileSync(`${OUT}/checks.jsonl`, JSON.stringify({ t: ts(), step, name, ok: !!ok, observed }) + '\n')
  results[step] = results[step] ?? []
  results[step].push(!!ok)
  console.log(`${ok ? 'PASS' : 'FAIL'} [${step}] ${name} :: ${typeof observed === 'string' ? observed : JSON.stringify(observed)}`)
}
async function http(method, path, { key = KEY, body } = {}) {
  const headers = {}
  if (key !== null) headers['X-Api-Key'] = key
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  const r = await fetch(API + path, { method, headers, body: body === undefined ? undefined : typeof body === 'string' ? body : JSON.stringify(body) })
  const text = await r.text()
  let json = null
  try { json = JSON.parse(text) } catch {}
  fs.appendFileSync(`${OUT}/http.jsonl`, JSON.stringify({ t: ts(), method, path, key: key === KEY ? 'valid' : key === null ? 'none' : 'wrong', body, status: r.status, response: json ?? text }) + '\n')
  return { status: r.status, json }
}
const sleep = (ms) => new Promise((r) => setTimeout(r, ms))
const until = async (fn, ms, step = 200) => { const end = Date.now() + ms; let v; while (Date.now() < end) { v = await fn(); if (v) return v; await sleep(step) } return await fn() }
const listEvents = async () => (await http('GET', '/api/partner/events')).json
const findEv = async (id) => (await listEvents()).find((e) => e.id === id)
const ticket = async (id) => (await http('GET', `/api/partner/tickets/${id}`)).json
const buy = (id, email, card) => http('POST', `/api/partner/events/${id}/purchases`, { body: { buyerEmail: email, cardNumber: card } })

function localDT(d) { const p = (n) => String(n).padStart(2, '0'); return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}T${p(d.getHours())}:${p(d.getMinutes())}` }
const nextMonth = () => { const d = new Date(); d.setMonth(d.getMonth() + 1); d.setHours(20, 0, 0, 0); return localDT(d) }
const yesterday = () => { const d = new Date(); d.setDate(d.getDate() - 1); d.setHours(20, 0, 0, 0); return localDT(d) }

const browser = await chromium.connect('ws://127.0.0.1:3333/')
async function session(email) {
  const ctx = await browser.newContext({ viewport: { width: 1280, height: 900 } })
  const page = await ctx.newPage()
  if (email) {
    await page.goto(`${WEB}/login`)
    await page.getByTestId('login-email').fill(email)
    await page.getByTestId('login-password').fill(PWD)
    await page.getByTestId('login-submit').click()
    await page.waitForURL((u) => !u.pathname.startsWith('/login'), { timeout: 15000 })
  }
  return page
}
const shot = (page, name) => page.screenshot({ path: `${OUT}/screens/${name}.png`, fullPage: true })
async function fillForm(page, { name, startsAt, venue, capacity, price }) {
  if (name !== undefined) await page.getByTestId('event-name').fill(name)
  if (startsAt !== undefined) await page.getByTestId('event-starts-at').fill(startsAt)
  if (venue !== undefined) await page.getByTestId('event-venue').fill(venue)
  if (capacity !== undefined) await page.getByTestId('event-capacity').fill(String(capacity))
  if (price !== undefined) await page.getByTestId('event-price-input').fill(price)
}
async function createEvent(page, data) {
  await page.goto(`${WEB}/organizer/events/new`)
  await fillForm(page, { venue: 'Auditório HML-004', ...data })
  await page.getByTestId('event-submit').click()
  await page.getByTestId('management-page').waitFor({ timeout: 15000 })
  return page.getByTestId('management-page').getAttribute('data-event-id')
}
async function publish(page, id) {
  await page.goto(`${WEB}/organizer/events/${id}`)
  await page.getByTestId('management-publish').click()
  await page.locator('[data-testid="management-status"][data-status="published"]').waitFor({ timeout: 15000 })
}
async function metrics(page, id) {
  await page.goto(`${WEB}/organizer/events/${id}`)
  await page.getByTestId('dashboard-metrics').waitFor({ timeout: 15000 })
  const m = {}
  for (const k of ['confirmed', 'pending', 'checkins', 'available', 'revenue', 'refunded']) {
    const el = page.getByTestId(`metric-${k}`)
    m[k] = { value: await el.getAttribute('data-value'), text: (await el.innerText()).trim() }
  }
  return m
}
async function checkin(page, code) {
  await page.getByTestId('checkin-code-input').fill(code)
  const prev = await page.getByTestId('checkin-message').count() ? await page.getByTestId('checkin-message').innerText() : null
  await page.getByTestId('checkin-submit').click()
  await page.waitForFunction(([p]) => { const e = document.querySelector('[data-testid="checkin-message"],[data-testid="checkin-error"]'); return e && (e.getAttribute('data-ts') || e.textContent) && !document.querySelector('[data-testid="checkin-submit"]').disabled }, [prev])
  await sleep(400)
  const el = page.locator('[data-testid="checkin-message"],[data-testid="checkin-error"]').first()
  return (await el.innerText()).trim()
}
async function storefrontIds(page) {
  await page.goto(`${WEB}/`)
  await page.getByTestId('storefront-page').waitFor()
  await page.waitForFunction(() => document.querySelector('[data-testid="event-card"],[data-testid="storefront-empty"]'), null, { timeout: 15000 })
  return page.locator('[data-testid="event-card"]').evaluateAll((els) => els.map((e) => e.getAttribute('data-event-id')))
}
const isP = (pg) => pg

try {
  const anon = await session(null)
  const pageA = await session(A)
  log({ step: 1, note: 'logins ok' })

  // ---------- Passo 2
  const E1 = await createEvent(pageA, { name: 'E1 HML-004', startsAt: nextMonth(), capacity: 2, price: '100,00' })
  const st2 = await pageA.getByTestId('management-status').getAttribute('data-status')
  check(2, 'E1 criado como rascunho', st2 === 'draft', { E1, status: st2 })
  await shot(pageA, 'p02-e1-rascunho')
  const sf2 = await storefrontIds(anon)
  check(2, 'vitrine deslogada sem E1', !sf2.includes(E1), { cards: sf2.length })
  await shot(anon, 'p02-vitrine-sem-e1')
  check(2, 'API sem E1', !(await listEvents()).some((e) => e.id === E1), 'listagem sem E1')

  // ---------- Passo 3
  await pageA.goto(`${WEB}/organizer/events/new`)
  await fillForm(pageA, { name: 'Evento ontem HML-004', startsAt: yesterday(), venue: 'X', capacity: 2, price: '10,00' })
  await pageA.getByTestId('event-submit').click()
  await pageA.getByTestId('event-form-error').waitFor({ timeout: 10000 })
  const err3 = (await pageA.getByTestId('event-form-error').innerText()).trim()
  check(3, 'data de ontem rejeitada', pageA.url().endsWith('/organizer/events/new') && err3.length > 0, err3)
  await shot(pageA, 'p03-data-ontem')
  const apiAll3 = await listEvents()
  check(3, 'nada criado (API)', !apiAll3.some((e) => e.name === 'Evento ontem HML-004'), 'sem evento de ontem')

  // ---------- Passo 4
  await publish(pageA, E1)
  const e1 = await findEv(E1)
  check(4, 'API E1 availableSeats 2 priceCents 10000', e1 && e1.availableSeats === 2 && e1.priceCents === 10000, e1)
  const sf4 = await storefrontIds(anon)
  const card = anon.locator(`[data-testid="event-card"][data-event-id="${E1}"]`)
  const cardText = sf4.includes(E1) ? (await card.innerText()).replace(/\s+/g, ' ') : ''
  check(4, 'E1 na vitrine com R$ 100,00 e 2 vagas', sf4.includes(E1) && /100,00/.test(cardText) && /2 vagas/.test(cardText), cardText)
  await shot(anon, 'p04-vitrine-com-e1')

  // ---------- Passo 5
  const part = await session(null)
  const newEmail = `novo.hml004.${Date.now()}@example.com`
  await part.goto(`${WEB}/register`)
  await part.getByTestId('register-name').fill('Participante Auditoria')
  await part.getByTestId('register-email').fill(newEmail)
  await part.getByTestId('register-password').fill('senha-hml-004-teste')
  await part.getByTestId('register-submit').click()
  await part.waitForURL((u) => !u.pathname.startsWith('/register'), { timeout: 15000 })
  check(5, 'conta nova criada pela interface', true, newEmail)
  await part.goto(`${WEB}/events/${E1}`)
  await part.getByTestId('card-number').fill(CARD('0001'))
  const tBuy5 = Date.now()
  await part.getByTestId('buy-button').click()
  await part.getByTestId('purchase-code').waitFor({ timeout: 10000 })
  const C1 = (await part.getByTestId('purchase-code').innerText()).trim()
  await part.goto(`${WEB}/me/tickets`)
  await part.getByTestId('ticket-row').first().waitFor()
  const st5a = await part.getByTestId('ticket-status').first().getAttribute('data-status')
  const lbl5a = (await part.getByTestId('ticket-status').first().innerText()).trim()
  const ms5a = Date.now() - tBuy5
  await shot(part, 'p05-meus-ingressos-pendente')
  check(5, 'ingresso aparece pendente', st5a === 'pending', { status: st5a, label: lbl5a, ms: ms5a })
  let st5b, ms5b
  while (Date.now() - tBuy5 < 5000) {
    await part.reload(); await part.getByTestId('ticket-row').first().waitFor()
    st5b = await part.getByTestId('ticket-status').first().getAttribute('data-status'); ms5b = Date.now() - tBuy5
    if (st5b === 'confirmed') break
    await sleep(300)
  }
  const row5 = (await part.getByTestId('ticket-row').first().innerText()).replace(/\s+/g, ' ')
  await shot(part, 'p05-meus-ingressos-confirmado')
  check(5, 'confirmado em até 5 s com evento, status e código', st5b === 'confirmed' && ms5b <= 5000 && row5.includes('E1 HML-004') && row5.includes(C1) && /Confirmado/.test(row5), { ms: ms5b, row: row5 })

  // ---------- Passo 6
  const r6 = await buy(E1, 't2@example.com', CARD('0004'))
  const t6 = Date.now()
  const T2 = r6.json?.ticketId, C2 = r6.json?.code
  check(6, '202 pending', r6.status === 202 && r6.json?.status === 'pending', r6)
  const e1b = await findEv(E1)
  check(6, 'E1 availableSeats 0', e1b?.availableSeats === 0, e1b)

  // ---------- Passo 7
  const r7 = await buy(E1, 'sold@example.com', CARD('0001'))
  check(7, '409 sold_out antes de 30 s', r7.status === 409 && r7.json?.error === 'sold_out' && Date.now() - t6 < 30000, { ...r7, ms: Date.now() - t6 })
  await part.goto(`${WEB}/events/${E1}`)
  await part.getByTestId('sold-out-badge').waitFor({ timeout: 10000 })
  const so = (await part.getByTestId('sold-out-badge').innerText()).trim()
  check(7, 'vitrine exibe Ingressos esgotados ao participante', so.includes('Ingressos esgotados') && Date.now() - t6 < 30000, { text: so, ms: Date.now() - t6 })
  await shot(part, 'p07-esgotado')
  await part.goto(`${WEB}/`); await part.waitForFunction(() => document.querySelector('[data-testid="event-card"]'))
  await shot(part, 'p07-vitrine-lista')

  // ---------- Passo 8
  await sleep(Math.max(0, 45000 - (Date.now() - t6)))
  const tk8 = await ticket(T2)
  const e1c = await findEv(E1)
  check(8, 'aos 45 s T2 declined e availableSeats 1', tk8?.status === 'declined' && e1c?.availableSeats === 1, { ms: Date.now() - t6, T2: tk8, availableSeats: e1c?.availableSeats })
  const r8 = await buy(E1, 't3@example.com', CARD('0001'))
  const t8 = Date.now()
  const T3 = r8.json?.ticketId
  const tk3 = await until(async () => { const t = await ticket(T3); return t?.status === 'confirmed' ? t : null }, 5000)
  check(8, 'T3 confirmed em até 5 s', r8.status === 202 && tk3?.status === 'confirmed', { ms: Date.now() - t8, T3: tk3 })

  // ---------- Passo 9
  await pageA.goto(`${WEB}/organizer/events/${E1}`)
  await pageA.getByTestId('management-edit-section').waitFor()
  await fillForm(pageA, { capacity: 1 })
  await pageA.getByTestId('event-submit').click()
  await pageA.locator('[data-testid="event-form-error"],[data-testid="management-message"]').first().waitFor({ timeout: 10000 })
  await sleep(500)
  const msg9 = (await pageA.locator('[data-testid="event-form-error"],[data-testid="management-message"]').first().innerText()).trim()
  await shot(pageA, 'p09-lotacao-1-recusada')
  const e1d = (await (await fetch(`${API}/api/partner/events`, { headers: { 'X-Api-Key': KEY } })).json()).find((e) => e.id === E1)
  await pageA.reload(); await pageA.getByTestId('management-capacity').waitFor()
  const cap9 = (await pageA.getByTestId('management-capacity').innerText()).trim()
  check(9, 'redução para 1 rejeitada', cap9 === '2', { message: msg9, capacity: cap9, api: e1d })
  await fillForm(pageA, { capacity: 3, price: '150,00' })
  await pageA.getByTestId('event-submit').click()
  await pageA.waitForFunction(() => document.querySelector('[data-testid="management-capacity"]')?.textContent?.trim() === '3', null, { timeout: 10000 }).catch(() => {})
  const cap9b = (await pageA.getByTestId('management-capacity').innerText()).trim()
  const price9 = (await pageA.getByTestId('management-price').innerText()).trim()
  await shot(pageA, 'p09-lotacao-3-preco-150')
  check(9, 'preço R$ 150,00 e lotação 3 aceitos', cap9b === '3' && /150,00/.test(price9), { capacity: cap9b, price: price9 })
  const r9 = await buy(E1, 't4@example.com', CARD('0001'))
  const T4 = r9.json?.ticketId
  const tk4 = await until(async () => { const t = await ticket(T4); return t?.status === 'confirmed' ? t : null }, 8000)
  check(9, 'T4 confirmado', r9.status === 202 && tk4?.status === 'confirmed', tk4)
  const m9 = await metrics(pageA, E1)
  await shot(pageA, 'p09-painel-e1')
  const v = (m) => Object.fromEntries(Object.entries(m).map(([k, x]) => [k, x.value]))
  const mv9 = v(m9)
  check(9, 'painel E1 3/0/0/0/R$ 350,00/0', mv9.confirmed === '3' && mv9.pending === '0' && mv9.checkins === '0' && mv9.available === '0' && mv9.revenue === '35000' && /350,00/.test(m9.revenue.text) && mv9.refunded === '0', m9)

  // ---------- Passo 10
  await pageA.goto(`${WEB}/organizer/events/${E1}`)
  await pageA.getByTestId('checkin-code-input').waitFor()
  const c10 = []
  for (const [code, exp] of [[C1, 'Entrada liberada'], [C1, 'Ingresso já utilizado'], [C2, 'Ingresso não confirmado'], ['ZZZZZZZZ', 'Ingresso inválido para este evento']]) {
    const msg = await checkin(pageA, code)
    c10.push({ code, msg })
    check(10, `check-in ${code} → ${exp}`, msg.includes(exp), msg)
    await shot(pageA, `p10-checkin-${c10.length}`)
  }
  const m10 = await metrics(pageA, E1)
  check(10, 'painel Check-ins 1', m10.checkins.value === '1', v(m10))
  await shot(pageA, 'p10-painel-e1')
  const mgmtUrl = `${WEB}/organizer/events/${E1}`

  // ---------- Passo 11
  const pageB = await session(B)
  await pageB.goto(`${WEB}/organizer/events`)
  await pageB.waitForFunction(() => document.querySelector('[data-testid="organizer-event-row"],[data-testid="my-events-empty"]'), null, { timeout: 15000 })
  const rowsB = await pageB.locator('[data-testid="organizer-event-row"]').evaluateAll((els) => els.map((e) => e.getAttribute('data-event-id')))
  check(11, 'lista de B sem E1', !rowsB.includes(E1), { rows: rowsB.length })
  await shot(pageB, 'p11-lista-b')
  const leak = async (pg) => { const body = await pg.locator('body').innerText(); return ['E1 HML-004', C1, C2, 'R$ 150,00'].filter((s) => body.includes(s)) }
  await pageB.goto(mgmtUrl); await sleep(1500)
  const lb = await leak(pageB)
  check(11, 'B no endereço de E1 não vê dados', lb.length === 0 && (await pageB.getByTestId('management-page').count()) === 0, { leaked: lb, text: (await pageB.locator('main').first().innerText()).slice(0, 120) })
  await shot(pageB, 'p11-b-url-e1')
  const E2 = await createEvent(pageB, { name: 'E2 HML-004 B', startsAt: nextMonth(), capacity: 1, price: '20,00' })
  await publish(pageB, E2)
  const e2 = await findEv(E2)
  check(11, 'E2 publicado na listagem da API', e2?.availableSeats === 1 && e2?.priceCents === 2000, e2)
  const r11 = await buy(E2, 'c3@example.com', CARD('0001'))
  const C3 = r11.json?.code
  check(11, 'compra de E2 pela API', r11.status === 202, r11)
  const pp = await session(P)
  await pp.goto(mgmtUrl); await sleep(1500)
  const lp = await leak(pp)
  const pText = (await pp.locator('body').innerText()).replace(/\s+/g, ' ').slice(0, 200)
  check(11, 'participante da seed não vê dados de E1', lp.length === 0 && (await pp.getByTestId('management-page').count()) === 0, { leaked: lp, text: pText })
  await shot(pp, 'p11-participante-url-e1')
  const an = await session(null)
  await an.goto(mgmtUrl); await sleep(1500)
  const la = await leak(an)
  check(11, 'deslogado não vê dados de E1', la.length === 0 && (await an.getByTestId('management-page').count()) === 0, { leaked: la, url: an.url() })
  await shot(an, 'p11-deslogado-url-e1')
  await pageA.goto(mgmtUrl); await pageA.getByTestId('checkin-code-input').waitFor()
  const m11 = await checkin(pageA, C3)
  check(11, 'C3 no check-in de E1 → Ingresso inválido para este evento', m11.includes('Ingresso inválido para este evento'), m11)
  await shot(pageA, 'p11-c3-em-e1')

  // ---------- Passo 12
  const E3 = await createEvent(pageA, { name: 'E3 HML-004', startsAt: nextMonth(), capacity: 5, price: '50,00' })
  await publish(pageA, E3)
  await pageA.goto(`${WEB}/organizer/events/${E3}`); await pageA.getByTestId('management-page').waitFor()
  const r12a = await buy(E3, 't5@example.com', CARD('0003'))
  const t5 = Date.now()
  const r12b = await buy(E3, 't6@example.com', CARD('0001'))
  const T5 = r12a.json?.ticketId, T6 = r12b.json?.ticketId, C6 = r12b.json?.code
  check(12, 'T5 e T6 → 202', r12a.status === 202 && r12b.status === 202, { T5: r12a.json, T6: r12b.json })
  const tk6 = await until(async () => { const t = await ticket(T6); return t?.status === 'confirmed' ? t : null }, 8000)
  check(12, 'T6 confirmed', tk6?.status === 'confirmed', { ms: Date.now() - t5 })
  await pageA.getByTestId('management-action-cancel').click()
  await pageA.getByTestId('cancel-confirm').click()
  await pageA.locator('[data-testid="management-status"][data-status="cancelled"]').waitFor({ timeout: 10000 })
  const tCancel = Date.now()
  check(12, 'E3 cancelado antes de 30 s da compra de T5', tCancel - t5 < 30000, { msSinceT5: tCancel - t5 })
  await shot(pageA, 'p12-e3-cancelado')

  // ---------- Passo 13
  const sf13 = await storefrontIds(anon)
  check(13, 'E3 fora da vitrine', !sf13.includes(E3), { cards: sf13.length })
  check(13, 'E3 fora da API', !(await findEv(E3)), 'ausente')
  const r13 = await buy(E3, 'late@example.com', CARD('0001'))
  check(13, 'compra E3 → 404 event_not_available', r13.status === 404 && r13.json?.error === 'event_not_available', r13)
  const ok13 = await until(async () => { const a = await ticket(T6), b = await ticket(T5); return a?.status === 'refunded' && b?.status === 'cancelled' ? { T6: a.status, T5: b.status } : null }, 10000 - (Date.now() - tCancel))
  check(13, 'em até 10 s T6 refunded e T5 cancelled', !!ok13, { ...ok13, msSinceCancel: Date.now() - tCancel })
  await pageA.goto(`${WEB}/organizer/events/${E3}`); await pageA.getByTestId('management-edit-section').waitFor()
  const hasForm = await pageA.getByTestId('event-form').count()
  check(13, 'gestão de E3 sem formulário de edição', hasForm === 0, { eventFormCount: hasForm, editSection: (await pageA.getByTestId('management-edit-section').innerText()).trim().slice(0, 120) })
  await shot(pageA, 'p13-e3-gestao')

  // ---------- Passo 14
  await sleep(Math.max(0, 45000 - (Date.now() - t5)))
  const tk5 = await ticket(T5)
  check(14, 'aos 45 s T5 continua cancelled', tk5?.status === 'cancelled', { ms: Date.now() - t5, T5: tk5 })
  await pageA.goto(`${WEB}/organizer/events/${E3}`); await pageA.getByTestId('management-page').waitFor()
  let m14msg
  if (await pageA.getByTestId('checkin-code-input').count()) m14msg = await checkin(pageA, C6)
  else m14msg = (await pageA.getByTestId('checkin-event-cancelled').innerText()).trim()
  check(14, 'C6 → Evento cancelado', m14msg.includes('Evento cancelado'), m14msg)
  const m14 = await metrics(pageA, E3)
  const mv14 = v(m14)
  check(14, 'painel E3 0/0/0/0/R$ 0,00/1', mv14.confirmed === '0' && mv14.pending === '0' && mv14.checkins === '0' && mv14.available === '0' && mv14.revenue === '0' && /0,00/.test(m14.revenue.text) && mv14.refunded === '1', m14)
  await shot(pageA, 'p14-painel-e3')

  // ---------- Passo 15
  for (const [label, n] of [['E4', 'E4 HML-004'], ['E5', 'E5 HML-004']]) {
    const id = await createEvent(pageA, { name: n, startsAt: nextMonth(), capacity: 5, price: '10,00' })
    await publish(pageA, id)
    const cmd = `seq 30 | xargs -P 30 -I{} curl -s -o /dev/null -w "%{http_code}\\n" \\\n  -X POST "$API/api/partner/events/$${label}/purchases" \\\n  -H "X-Api-Key: $KEY" -H "Content-Type: application/json" \\\n  -d '{"buyerEmail":"carga{}@example.com","cardNumber":"${CARD('0001')}"}' | sort | uniq -c`
    const tB = Date.now()
    const outp = execFileSync('bash', ['-c', cmd], { env: { ...process.env, API, KEY, [label]: id } }).toString()
    fs.writeFileSync(`${OUT}/p15-${label}-burst.txt`, `# ${ts()} evento ${id}\n$ ${cmd}\n${outp}`)
    const c202 = +(outp.match(/(\d+)\s+202/)?.[1] ?? 0), c409 = +(outp.match(/(\d+)\s+409/)?.[1] ?? 0)
    check(15, `${label}: exatamente 5×202 e 25×409`, c202 === 5 && c409 === 25 && outp.trim().split('\n').length === 2, outp.trim())
    let m15
    const ok15 = await until(async () => { m15 = await metrics(pageA, id); return m15.confirmed.value === '5' && m15.available.value === '0' }, 10000 - (Date.now() - tB), 500)
    check(15, `${label}: painel Confirmados 5 e Vagas 0 em até 10 s`, ok15, { ms: Date.now() - tB, ...v(m15) })
    await shot(pageA, `p15-painel-${label}`)
  }

  // ---------- Passo 16
  const routes = [['GET', '/api/partner/events'], ['POST', `/api/partner/events/${E1}/purchases`], ['GET', `/api/partner/tickets/${T3}`]]
  for (const [m, p] of routes) for (const key of [null, 'chave-errada-hml004']) {
    const r = await http(m, p, { key, body: m === 'POST' ? { buyerEmail: 'x@example.com', cardNumber: CARD('0001') } : undefined })
    check(16, `${m} ${p.split('/').slice(0, 4).join('/')} key=${key ?? 'none'} → 401 unauthorized`, r.status === 401 && r.json?.error === 'unauthorized', r)
  }
  const r16a = await buy(E2, 'x@example.com', '123')
  check(16, 'cardNumber 123 → 422 invalid_request', r16a.status === 422 && r16a.json?.error === 'invalid_request', r16a)
  const r16b = await http('GET', '/api/partner/tickets/00000000-0000-0000-0000-000000000000')
  check(16, 'ticket inexistente → 404 ticket_not_found', r16b.status === 404 && r16b.json?.error === 'ticket_not_found', r16b)

  fs.writeFileSync(`${OUT}/identifiers.json`, JSON.stringify({ E1, E2, E3, T2, T3, T4, T5, T6, C1, C2, C3, C6, newEmail, mgmtUrl, c10 }, null, 2))
} catch (e) {
  console.log('ERRO', e.stack)
  check('script', 'execução do script', false, String(e.stack).slice(0, 800))
} finally {
  await browser.close()
  const summary = Object.fromEntries(Object.entries(results).map(([k, a]) => [k, a.every(Boolean) ? 'PASS' : 'FAIL']))
  fs.writeFileSync(`${OUT}/summary.json`, JSON.stringify({ finishedAt: ts(), seconds: Math.round((Date.now() - T0) / 1000), summary }, null, 2))
  console.log(JSON.stringify(summary))
}
