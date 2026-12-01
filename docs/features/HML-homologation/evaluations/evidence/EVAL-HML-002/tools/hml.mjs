// Passo 22 — homologação oficial do Catraca. Script temporário de avaliação (não faz parte do produto).
// Executa os passos oficiais 2–16 pela interface (Playwright/Chromium) e pela API de parceiros (curl),
// gravando linha do tempo, respostas HTTP, verificações e screenshots em /work/evidence.
// Uso: node hml.mjs <fase>   fases: p02_05 | p06_08 | p09_11 | p12_14 | p15 <E4|E5>
import { chromium } from '@playwright/test'
import { execFileSync } from 'node:child_process'
import fs from 'node:fs'
import path from 'node:path'

const WEB = (process.env.WEB || 'http://host.docker.internal:8080').replace(/\/$/, '')
const API = WEB
const KEY = process.env.KEY
const OUT = '/work/evidence'
const STATE = '/work/state.json'
const PHASE = process.argv[2]
const PWD_SEED = process.env.SEED_PWD
const NEW_PWD = process.env.NEW_PWD
fs.mkdirSync(`${OUT}/screens`, { recursive: true })
fs.mkdirSync(`${OUT}/timeline`, { recursive: true })

const state = fs.existsSync(STATE) ? JSON.parse(fs.readFileSync(STATE, 'utf8')) : {}
const save = () => fs.writeFileSync(STATE, JSON.stringify(state, null, 2))
const t0proc = performance.now()
const iso = () => new Date().toISOString()
const tl = `${OUT}/timeline/${PHASE}${process.argv[3] ? '-' + process.argv[3] : ''}.jsonl`
function log(kind, data) {
  const line = { at: iso(), epochMs: Date.now(), kind, ...data }
  fs.appendFileSync(tl, JSON.stringify(line) + '\n')
  console.log(JSON.stringify(line))
  return line
}
function check(id, step, desc, expected, observed, pass, extra = {}) {
  const v = pass ? 'PASS' : 'FAIL'
  const rec = { id, step, desc, expected, observed, verdict: v, at: iso(), ...extra }
  fs.appendFileSync(`${OUT}/checks.jsonl`, JSON.stringify(rec) + '\n')
  console.log(`CHECK ${id} ${v} — ${desc} | esperado=${JSON.stringify(expected)} observado=${JSON.stringify(observed)}`)
  return pass
}
const sleep = (ms) => new Promise((r) => setTimeout(r, ms))

// ---------- API de parceiros via curl (mesma semântica dos comandos oficiais) ----------
function curl(method, route, { key = KEY, body, noKey = false, label } = {}) {
  const args = ['-s', '-S', '-X', method, `${API}${route}`, '-w', '\n__HTTP__%{http_code}', '--max-time', '20']
  if (!noKey) args.push('-H', `X-Api-Key: ${key}`)
  if (body !== undefined) args.push('-H', 'Content-Type: application/json', '-d', JSON.stringify(body))
  const sentEpoch = Date.now(); const sentIso = iso(); const m0 = performance.now()
  let out
  try { out = execFileSync('curl', args, { encoding: 'utf8' }) } catch (e) { out = (e.stdout || '') + '\n__HTTP__000' }
  const ms = Math.round(performance.now() - m0)
  const i = out.lastIndexOf('\n__HTTP__')
  const status = Number(out.slice(i + 9).trim())
  const raw = out.slice(0, i)
  let json = null; try { json = JSON.parse(raw) } catch { /* não JSON */ }
  const keyShown = noKey ? '(sem cabeçalho)' : key === KEY ? '$KEY' : key
  const rec = { label, method, route, header: keyShown, body, status, response: json ?? raw, sentAt: sentIso, sentEpoch, receivedAt: iso(), durationMs: ms }
  fs.appendFileSync(`${OUT}/http.jsonl`, JSON.stringify(rec) + '\n')
  log('http', { label, method, route, status, response: json ?? raw, durationMs: ms })
  return { status, json, raw, sentEpoch, sentIso, ms }
}
const listEvents = (label) => curl('GET', '/api/partner/events', { label })
const ticket = (id, label) => curl('GET', `/api/partner/tickets/${id}`, { label })
const buy = (eventId, email, card, label) => curl('POST', `/api/partner/events/${eventId}/purchases`, { body: { buyerEmail: email, cardNumber: card }, label })
const findEv = (list, id) => (Array.isArray(list) ? list.find((e) => e.id === id) : undefined)

// ---------- navegador ----------
let browser
async function ctx() {
  browser ??= await chromium.launch()
  return browser.newContext({ timezoneId: 'America/Sao_Paulo', locale: 'pt-BR', viewport: { width: 1280, height: 900 } })
}
async function shot(page, name) {
  const file = `${OUT}/screens/${name}.png`
  await page.screenshot({ path: file, fullPage: true })
  log('screenshot', { name, url: page.url() })
  return `screens/${name}.png`
}
async function login(page, email, password) {
  await page.goto(`${WEB}/login`)
  await page.getByTestId('login-email').fill(email)
  await page.getByTestId('login-password').fill(password)
  await page.getByTestId('login-submit').click()
  await page.getByTestId('auth-identity').waitFor({ timeout: 10000 })
  log('login', { email, identity: await page.getByTestId('auth-identity').innerText() })
}
async function logout(page) {
  await page.getByTestId('auth-logout').click()
  await page.waitForURL(/\/login$/)
  log('logout', {})
}
async function pageApi(page, method, p, body) {
  return page.evaluate(async ({ method, p, body }) => {
    const m = document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]*)/)
    const headers = { Accept: 'application/json' }
    if (body !== undefined) headers['Content-Type'] = 'application/json'
    if (m) headers['X-XSRF-TOKEN'] = decodeURIComponent(m[1])
    const r = await fetch(p, { method, headers, body: body === undefined ? undefined : JSON.stringify(body), credentials: 'same-origin' })
    const t = await r.text(); let j = null; try { j = JSON.parse(t) } catch {}
    return { status: r.status, body: j ?? t }
  }, { method, p, body })
}
function localDate(daysFromNow, hh = 20) {
  // data no fuso America/Sao_Paulo (UTC-3, sem horário de verão) para o <input type="datetime-local">
  const d = new Date(Date.now() - 3 * 3600e3 + daysFromNow * 86400e3)
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getUTCFullYear()}-${pad(d.getUTCMonth() + 1)}-${pad(d.getUTCDate())}T${pad(hh)}:00`
}
async function createEvent(page, ev) {
  await page.goto(`${WEB}/organizer/events/new`)
  await page.getByTestId('event-name').fill(ev.name)
  await page.getByTestId('event-starts-at').fill(ev.startsAt)
  await page.getByTestId('event-venue').fill(ev.venue)
  await page.getByTestId('event-capacity').fill(String(ev.capacity))
  await page.getByTestId('event-price-input').fill(ev.price)
}
async function submitCreate(page) {
  await page.getByTestId('event-submit').click()
  await page.getByTestId('management-page').waitFor({ timeout: 10000 })
  return page.getByTestId('management-page').getAttribute('data-event-id')
}
async function publish(page) {
  await page.getByTestId('management-publish').click()
  await page.getByTestId('management-message').waitFor()
  return page.getByTestId('management-message').innerText()
}
async function metrics(page) {
  await page.getByTestId('dashboard-metrics').waitFor({ timeout: 10000 })
  const r = {}
  for (const [k, id] of [['confirmed', 'metric-confirmed'], ['pending', 'metric-pending'], ['checkIns', 'metric-checkins'], ['availableSeats', 'metric-available'], ['revenueCents', 'metric-revenue'], ['refunded', 'metric-refunded']]) {
    const el = page.getByTestId(id)
    r[k] = Number(await el.getAttribute('data-value'))
    r[k + 'Text'] = await el.innerText()
  }
  return r
}
async function checkin(page, code) {
  await page.getByTestId('checkin-code-input').fill(code)
  await Promise.all([
    page.waitForResponse((r) => r.url().includes('/check-ins') && r.request().method() === 'POST'),
    page.getByTestId('checkin-submit').click(),
  ])
  await page.waitForTimeout(150)
  await page.waitForFunction(() => document.querySelector('[data-testid="checkin-submit"]')?.textContent === 'Fazer check-in' && (document.querySelector('[data-testid="checkin-message"]') || document.querySelector('[data-testid="checkin-error"]')))
  const msg = (await page.locator('[data-testid="checkin-message"],[data-testid="checkin-error"]').first().innerText()).trim()
  return msg
}
async function pollTicket(id, target, timeoutMs, everyMs, label) {
  const m0 = performance.now(); const obs = []
  while (true) {
    const r = ticket(id, label)
    const el = Math.round(performance.now() - m0)
    obs.push({ at: iso(), status: r.json?.status })
    if (r.json?.status === target) return { reached: true, at: iso(), epoch: Date.now(), obs }
    if (r.json?.status && r.json.status !== 'pending' && r.json.status !== target) return { reached: false, final: r.json.status, obs }
    if (el > timeoutMs) return { reached: false, final: r.json?.status, obs }
    await sleep(everyMs)
  }
}
const absentPrivate = async (page, name, codes) => {
  const text = await page.locator('body').innerText()
  return {
    nameShown: text.includes(name),
    metricsShown: (await page.getByTestId('dashboard-metrics').count()) > 0,
    codesShown: codes.filter((c) => c && text.includes(c)),
    managementShown: (await page.getByTestId('management-page').count()) > 0,
    url: page.url(),
    text: text.slice(0, 400),
  }
}

// ======================================================================= FASES
async function p01(tag) {
  const c = await ctx(); const pg = await c.newPage()
  await pg.goto(`${WEB}/`); await pg.getByTestId('storefront-page').waitFor()
  await shot(pg, `p01-${tag}-01-aplicacao`)
  check(`P01-${tag}-WEB`, tag === 'up1' ? 1 : 17, 'Aplicação web acessível', 'vitrine carregada', pg.url(), true)
  for (const [k, email] of [['A', 'organizador.a@catraca.test'], ['B', 'organizador.b@catraca.test'], ['P', 'participante@catraca.test']]) {
    await login(pg, email, PWD_SEED)
    const idt = await pg.getByTestId('auth-identity').innerText()
    await shot(pg, `p01-${tag}-login-${k}`)
    check(`P01-${tag}-LOGIN-${k}`, tag === 'up1' ? 1 : 17, `Login da seed ${email}`, k === 'P' ? 'Participante' : 'Organizador', idt, idt.includes(k === 'P' ? 'Participante' : 'Organizador'))
    await logout(pg)
  }
  if (state.newParticipant) {
    await login(pg, state.newParticipant, NEW_PWD)
    const idt = await pg.getByTestId('auth-identity').innerText()
    check(`P01-${tag}-LOGIN-NOVO`, 17, '[complementar] login do participante criado no passo 5 após reinício (dados preservados)', 'Participante', idt, idt.includes('Participante'))
    await logout(pg)
  }
  const l = listEvents(`P01 ${tag} chave de parceiro`)
  check(`P01-${tag}-KEY`, tag === 'up1' ? 1 : 17, 'Chave de parceiro da seed funcional', 'HTTP 200 com array', { http: l.status, itens: Array.isArray(l.json) ? l.json.length : null }, l.status === 200 && Array.isArray(l.json))
}

async function p02_05() {
  const run = state.run ?? (state.run = new Date().toISOString().replace(/[-:TZ.]/g, '').slice(0, 14))
  // ---------------- Passo 2
  const cA = await ctx(); const a = await cA.newPage()
  await login(a, 'organizador.a@catraca.test', PWD_SEED)
  const E1 = { name: `HML22 E1 Show ${run}`, startsAt: localDate(31), venue: 'Teatro da Homologação, Rua A 100', capacity: 2, price: '100,00' }
  await createEvent(a, E1)
  await shot(a, 'p02-01-form-e1')
  const e1 = await submitCreate(a)
  state.E1 = e1; state.E1name = E1.name; state.E1startsAt = E1.startsAt; save()
  const status = await a.getByTestId('management-status').getAttribute('data-status')
  await shot(a, 'p02-02-e1-criado-rascunho')
  check('P02-01', 2, 'E1 criado como rascunho', 'draft', status, status === 'draft', { E1: e1 })
  const cV = await ctx(); const v = await cV.newPage()
  await v.goto(`${WEB}/`); await v.getByTestId('storefront-page').waitFor(); await v.waitForTimeout(800)
  const inStore = await v.locator(`[data-event-id="${e1}"]`).count()
  const nameInStore = (await v.locator('body').innerText()).includes(E1.name)
  await shot(v, 'p02-03-vitrine-visitante-sem-e1')
  check('P02-02', 2, 'E1 (rascunho) ausente da vitrine', 'ausente', { cards: inStore, nome: nameInStore }, inStore === 0 && !nameInStore)
  const l = listEvents('P02 listagem com E1 em rascunho')
  check('P02-03', 2, 'E1 (rascunho) ausente de GET /api/partner/events', 'HTTP 200 sem E1', { status: l.status, presente: !!findEv(l.json, e1) }, l.status === 200 && !findEv(l.json, e1))
  await v.goto(`${WEB}/events/${e1}`); await v.waitForTimeout(800)
  const nf = await v.getByTestId('public-event-not-found').count()
  await shot(v, 'p02-04-detalhe-publico-rascunho')
  check('P02-04c', 2, '[complementar] detalhe público do rascunho não exibido', 'Evento não encontrado', nf > 0 ? 'Evento não encontrado' : 'exibido', nf > 0)

  // ---------------- Passo 3
  const before = await pageApi(a, 'GET', '/api/organizer/events')
  const yesterday = localDate(-1, 20)
  await createEvent(a, { name: `HML22 Data passada ${run}`, startsAt: yesterday, venue: 'Local válido, Rua B 200', capacity: 10, price: '30,00' })
  await a.getByTestId('event-submit').click()
  await a.getByTestId('event-form-error').waitFor({ timeout: 5000 }).catch(() => {})
  const errText = (await a.getByTestId('event-form-error').count()) ? await a.getByTestId('event-form-error').innerText() : '(sem mensagem)'
  await shot(a, 'p03-01-data-passada-rejeitada')
  const stillNew = a.url().endsWith('/organizer/events/new')
  const after = await pageApi(a, 'GET', '/api/organizer/events')
  const created = Array.isArray(after.body) ? after.body.filter((e) => e.name.startsWith('HML22 Data passada')).length : -1
  check('P03-01', 3, 'Criação com data de ontem rejeitada pela interface', 'mensagem de erro e permanência no formulário', { data: yesterday, mensagem: errText, url: a.url() }, stillNew && /futuro/i.test(errText))
  check('P03-02', 3, 'Nenhum evento inválido criado', 0, { antes: before.body?.length, depois: after.body?.length, comNomeDataPassada: created }, created === 0 && before.body?.length === after.body?.length)
  const yIso = new Date(Date.now() - 86400e3).toISOString()
  const srv = await pageApi(a, 'POST', '/api/organizer/events', { name: `HML22 Data passada servidor ${run}`, startsAt: yIso, venue: 'Local válido', capacity: 10, priceCents: 3000 })
  log('p03-server', srv)
  const after2 = await pageApi(a, 'GET', '/api/organizer/events')
  check('P03-03c', 3, '[complementar] serviço rejeita data passada sem a interface (R regra no servidor)', 'HTTP 4xx e nenhum evento criado', { status: srv.status, body: srv.body, eventos: after2.body?.length }, srv.status >= 400 && srv.status < 500 && after2.body?.length === before.body?.length)

  // ---------------- Passo 4
  await a.goto(`${WEB}/organizer/events/${e1}`); await a.getByTestId('management-page').waitFor()
  const pubMsg = await publish(a)
  await shot(a, 'p04-01-e1-publicado')
  const pubStatus = await a.getByTestId('management-status').getAttribute('data-status')
  check('P04-01', 4, 'Publicação de E1 pelo organizador A', 'published', { status: pubStatus, mensagem: pubMsg }, pubStatus === 'published')
  await v.goto(`${WEB}/`); await v.getByTestId('storefront-page').waitFor()
  const card = v.locator(`[data-testid="event-card"][data-event-id="${e1}"]`)
  await card.waitFor({ timeout: 5000 }).catch(() => {})
  const cardText = (await card.count()) ? await card.innerText() : ''
  await shot(v, 'p04-02-vitrine-com-e1')
  check('P04-02', 4, 'E1 aparece na vitrine com R$ 100,00 e 2 vagas', 'R$ 100,00 · 2 vagas disponíveis', cardText.replace(/\s+/g, ' '), cardText.includes(E1.name) && /R\$\s?100,00/.test(cardText) && cardText.includes('2 vagas disponíveis'))
  const l4 = listEvents('P04 listagem após publicação')
  const ev = findEv(l4.json, e1)
  const keys = ev ? Object.keys(ev).sort().join(',') : null
  check('P04-03', 4, 'E1 na API com estrutura contratual', 'id,name,startsAt,priceCents,availableSeats', { status: l4.status, item: ev, chaves: keys }, l4.status === 200 && keys === 'availableSeats,id,name,priceCents,startsAt' && typeof ev.id === 'string' && ev.name === E1.name)
  check('P04-04', 4, 'availableSeats = 2 e priceCents = 10000', { availableSeats: 2, priceCents: 10000 }, ev ? { availableSeats: ev.availableSeats, priceCents: ev.priceCents } : null, ev?.availableSeats === 2 && ev?.priceCents === 10000)
  state.E1startsAtIso = ev?.startsAt; save()

  // ---------------- Passo 5
  const cP = await ctx(); const p = await cP.newPage()
  const email = `participante.hml22.${run}@example.com`
  state.newParticipant = email; save()
  await p.goto(`${WEB}/register`)
  await p.getByTestId('register-name').fill('Participante Homologação 22')
  await p.getByTestId('register-email').fill(email)
  await p.getByTestId('register-password').fill(NEW_PWD)
  await shot(p, 'p05-01-cadastro-form')
  await p.getByTestId('register-submit').click()
  await p.getByTestId('auth-identity').waitFor({ timeout: 10000 }).catch(() => {})
  const ident = (await p.getByTestId('auth-identity').count()) ? await p.getByTestId('auth-identity').innerText() : null
  await shot(p, 'p05-02-cadastro-ok')
  check('P05-01', 5, 'Cadastro de participante novo pela interface', 'conta criada e sessão de participante', { email, identidade: ident }, !!ident && ident.includes('Participante'))
  // autenticar com a nova conta (sair e entrar de novo, como pede o fluxo)
  await logout(p); await login(p, email, NEW_PWD)
  check('P05-02', 5, 'Login com a conta nova', 'autenticado', await p.getByTestId('auth-identity').innerText(), true)
  await p.goto(`${WEB}/events/${e1}`); await p.getByTestId('card-number').waitFor()
  await p.getByTestId('card-number').fill('4000000000000001')
  await shot(p, 'p05-03-compra-form')
  const buySent = Date.now(); const buySentIso = iso(); const m0 = performance.now()
  const [resp] = await Promise.all([
    p.waitForResponse((r) => r.url().includes(`/api/me/events/${e1}/purchases`) && r.request().method() === 'POST'),
    p.getByTestId('buy-button').click(),
  ])
  const buyRecv = Date.now()
  const buyStatus = resp.status(); const buyBody = await resp.json().catch(() => null)
  log('p05-purchase', { status: buyStatus, body: buyBody, sentAt: buySentIso, receivedEpoch: buyRecv })
  await p.getByTestId('purchase-status').waitFor()
  const purchaseTxt = await p.getByTestId('purchase-status').innerText()
  await shot(p, 'p05-04-compra-aceita')
  check('P05-03', 5, 'Compra pela vitrine aceita', 'HTTP 202, pendente', { http: buyStatus, corpo: buyBody, tela: purchaseTxt }, buyStatus === 202 && buyBody?.status === 'pending')
  await p.goto(`${WEB}/me/tickets`)
  const observations = []
  let pendingSeen = null; let confirmedAt = null; let row
  for (let i = 0; i < 40; i++) {
    row = p.locator('[data-testid="ticket-row"]').filter({ hasText: E1.name })
    await row.first().waitFor({ timeout: 5000 })
    const st = await row.first().getByTestId('ticket-status').getAttribute('data-status')
    const label = await row.first().getByTestId('ticket-status').innerText()
    const el = Date.now() - buySent
    observations.push({ at: iso(), elapsedMsSinceSend: el, status: st, label })
    if (st === 'pending' && !pendingSeen) { pendingSeen = { el, label }; await shot(p, 'p05-05-meus-ingressos-pendente') }
    if (st === 'confirmed') { confirmedAt = el; await shot(p, 'p05-06-meus-ingressos-confirmado'); break }
    if (st !== 'pending') break
    await sleep(300)
    await p.reload()
  }
  log('p05-observations', { observations })
  const r0 = row.first()
  const T1 = await r0.getAttribute('data-ticket-id'); const C1 = (await r0.getByTestId('ticket-code').innerText()).trim()
  const evName = (await r0.getByTestId('ticket-event').innerText()).trim()
  state.T1 = T1; state.C1 = C1; state.T1sentEpoch = buySent; save()
  check('P05-04', 5, 'Ingresso aparece inicialmente como Pendente em Meus ingressos', 'Pendente', pendingSeen, !!pendingSeen && pendingSeen.label === 'Pendente')
  check('P05-05', 5, 'Ingresso confirmado em até 5 s (recarregando Meus ingressos)', '≤ 5000 ms desde o envio', { confirmadoEmMs: confirmedAt, observacoes: observations.length }, confirmedAt !== null && confirmedAt <= 5000)
  check('P05-06', 5, 'Meus ingressos mostra evento, status e código', 'evento E1, Confirmado, código', { evento: evName, codigo: C1, T1 }, evName === E1.name && !!C1)
  const t1 = ticket(T1, 'P05 complementar T1')
  check('P05-07c', 5, '[complementar] T1 consultado na API de parceiros', 'confirmed, mesmo código', t1.json, t1.json?.status === 'confirmed' && t1.json?.code === C1)
  // guarda a sessão do participante novo para o passo 7
  await cP.storageState({ path: '/work/participant-state.json' })
}

async function p06_08() {
  const E1 = state.E1
  // preparação: sessão do participante novo já na vitrine
  const cP = await ctx(); const p = await cP.newPage()
  await login(p, state.newParticipant, NEW_PWD)
  await p.goto(`${WEB}/`); await p.getByTestId('storefront-page').waitFor()
  log('prep', { msg: 'sessão do participante novo pronta; iniciando T2' })
  // ---------------- Passo 6
  const r = buy(E1, 't2@example.com', '4000000000000004', 'P06 compra T2 (0004, recusa lenta)')
  const t2Epoch = r.sentEpoch
  state.T2 = r.json?.ticketId; state.C2 = r.json?.code; state.T2sentEpoch = t2Epoch; state.T2sentIso = r.sentIso; save()
  check('P06-01', 6, 'Compra externa T2 aceita', 'HTTP 202 {ticketId, code, status: pending}', { http: r.status, corpo: r.json }, r.status === 202 && r.json?.status === 'pending' && !!r.json?.ticketId && !!r.json?.code && Object.keys(r.json).sort().join(',') === 'code,status,ticketId')
  const l = listEvents('P06 listagem imediatamente após T2')
  const ev = findEv(l.json, E1)
  check('P06-02', 6, 'E1 continua listado com availableSeats = 0 (pendente reserva a última vaga)', 0, { listado: !!ev, availableSeats: ev?.availableSeats, msDesdeT2: l.sentEpoch - t2Epoch }, !!ev && ev.availableSeats === 0)
  // ---------------- Passo 7
  const r7 = curl('POST', `/api/partner/events/${E1}/purchases`, { body: { buyerEmail: 'esgotado@example.com', cardNumber: '4000000000000001' }, label: 'P07 tentativa com E1 esgotado' })
  const el7 = r7.sentEpoch - t2Epoch
  check('P07-01', 7, 'Nova compra pela API durante T2 pendente', 'HTTP 409 {"error":"sold_out"}', { http: r7.status, corpo: r7.json, msDesdeT2: el7 }, r7.status === 409 && JSON.stringify(r7.json) === '{"error":"sold_out"}' && el7 < 30000)
  await p.reload(); await p.getByTestId('storefront-page').waitFor()
  const card = p.locator(`[data-testid="event-card"][data-event-id="${E1}"]`)
  await card.waitFor({ timeout: 5000 })
  const cardTxt = await card.innerText()
  const elV = Date.now() - t2Epoch
  await shot(p, 'p07-01-vitrine-esgotado-participante')
  await p.goto(`${WEB}/events/${E1}`); await p.getByTestId('public-event-page').waitFor()
  const detail = await p.locator('main').innerText()
  const buyForm = await p.getByTestId('buy-button').count()
  const elD = Date.now() - t2Epoch
  await shot(p, 'p07-02-detalhe-esgotado-participante')
  check('P07-02', 7, 'Vitrine mostra "Ingressos esgotados" para o participante do passo 5', 'Ingressos esgotados (antes de 30 s de T2)', { card: cardTxt.replace(/\s+/g, ' '), msDesdeT2Vitrine: elV, detalheTemTexto: detail.includes('Ingressos esgotados'), formularioDeCompra: buyForm, msDesdeT2Detalhe: elD }, cardTxt.includes('Ingressos esgotados') && elV < 30000)
  const t2now = ticket(state.T2, 'P07 T2 ainda pendente')
  check('P07-03', 7, 'Ambas as verificações ocorreram com T2 ainda pendente e antes de 30 s', 'T2 pending, < 30000 ms', { t2: t2now.json?.status, msDesdeT2: t2now.sentEpoch - t2Epoch }, t2now.json?.status === 'pending' && t2now.sentEpoch - t2Epoch < 30000)
  // ---------------- Passo 8 — observação até 45 s (amostragem a cada 2 s, só para registrar o instante da recusa)
  let declinedFirst = null
  while (Date.now() - t2Epoch < 45000) {
    await sleep(2000)
    if (Date.now() - t2Epoch >= 45000) break
    const s = ticket(state.T2, 'P08 amostragem T2 (observação)')
    if (!declinedFirst && s.json?.status === 'declined') declinedFirst = { msDesdeT2: s.sentEpoch - t2Epoch, at: s.sentIso }
  }
  while (Date.now() - t2Epoch < 45200) await sleep(50)
  const t2 = ticket(state.T2, 'P08 consulta oficial de T2 após 45 s')
  check('P08-01', 8, 'T2 recusado após 45 s', 'declined', { http: t2.status, corpo: t2.json, msDesdeT2: t2.sentEpoch - t2Epoch, primeiraObservacaoDeclined: declinedFirst }, t2.status === 200 && t2.json?.status === 'declined' && t2.sentEpoch - t2Epoch >= 45000)
  const l8 = listEvents('P08 listagem após a recusa')
  const ev8 = findEv(l8.json, E1)
  check('P08-02', 8, 'E1 volta a ter availableSeats = 1', 1, ev8?.availableSeats, ev8?.availableSeats === 1)
  await p.goto(`${WEB}/`); await p.getByTestId('storefront-page').waitFor(); await p.locator(`[data-event-id="${E1}"]`).waitFor()
  await shot(p, 'p08-01-vitrine-1-vaga')
  const r3 = buy(E1, 't3@example.com', '4000000000000001', 'P08 compra T3 (0001)')
  state.T3 = r3.json?.ticketId; state.C3x = r3.json?.code; save()
  check('P08-03', 8, 'Compra T3 aceita', 'HTTP 202 pending', { http: r3.status, corpo: r3.json }, r3.status === 202 && r3.json?.status === 'pending')
  const pol = await pollTicket(state.T3, 'confirmed', 8000, 250, 'P08 polling T3')
  const t3ms = pol.reached ? pol.epoch - r3.sentEpoch : null
  check('P08-04', 8, 'T3 confirmado em até 5 s', '≤ 5000 ms', { confirmadoEmMs: t3ms, amostras: pol.obs.length, final: pol.final }, pol.reached && t3ms <= 5000)
}

async function p09_11() {
  const E1 = state.E1
  const cA = await ctx(); const a = await cA.newPage()
  await login(a, 'organizador.a@catraca.test', PWD_SEED)
  const mgmt = `${WEB}/organizer/events/${E1}`
  // ---------------- Passo 9
  await a.goto(mgmt); await a.getByTestId('event-form').waitFor()
  await a.getByTestId('event-capacity').fill('1')
  await a.getByTestId('event-submit').click()
  await a.getByTestId('event-form-error').waitFor({ timeout: 5000 }).catch(() => {})
  const redErr = (await a.getByTestId('event-form-error').count()) ? await a.getByTestId('event-form-error').innerText() : null
  await shot(a, 'p09-01-reducao-lotacao-rejeitada')
  const ev1 = await pageApi(a, 'GET', `/api/organizer/events/${E1}`)
  check('P09-01', 9, 'Redução da lotação de E1 para 1 rejeitada', 'erro e lotação mantida em 2', { mensagem: redErr, lotacao: ev1.body?.capacity }, !!redErr && ev1.body?.capacity === 2)
  await a.goto(mgmt); await a.getByTestId('event-form').waitFor()
  await a.getByTestId('event-price-input').fill('150,00')
  await a.getByTestId('event-capacity').fill('3')
  await a.getByTestId('event-submit').click()
  await a.getByTestId('management-message').waitFor({ timeout: 5000 }).catch(() => {})
  const okMsg = (await a.getByTestId('management-message').count()) ? await a.getByTestId('management-message').innerText() : null
  const cap = await a.getByTestId('management-capacity').innerText(); const price = await a.getByTestId('management-price').innerText()
  await shot(a, 'p09-02-preco-150-lotacao-3')
  check('P09-02', 9, 'Alteração para R$ 150,00 e lotação 3 aceita', 'Alterações salvas; 3; R$ 150,00', { mensagem: okMsg, lotacao: cap, preco: price }, okMsg === 'Alterações salvas.' && cap.trim() === '3' && /150,00/.test(price))
  const r4 = buy(E1, 't4@example.com', '4000000000000001', 'P09 compra T4 (0001) após novo preço')
  state.T4 = r4.json?.ticketId; save()
  const pol = await pollTicket(state.T4, 'confirmed', 8000, 250, 'P09 polling T4')
  const t4ms = pol.reached ? pol.epoch - r4.sentEpoch : null
  check('P09-03', 9, 'Compra T4 aceita e confirmada', 'HTTP 202, confirmed ≤ 5 s', { http: r4.status, corpo: r4.json, confirmadoEmMs: t4ms }, r4.status === 202 && pol.reached)
  await a.goto(mgmt); const m = await metrics(a)
  await shot(a, 'p09-03-painel-e1-antes-checkin')
  const exp = { confirmed: 3, pending: 0, checkIns: 0, availableSeats: 0, revenueCents: 35000, refunded: 0 }
  const obs = { confirmed: m.confirmed, pending: m.pending, checkIns: m.checkIns, availableSeats: m.availableSeats, revenueCents: m.revenueCents, refunded: m.refunded }
  state.dashE1before = m; save()
  check('P09-04', 9, 'Painel de E1: 3 confirmados, 0 pendentes, 0 check-ins, 0 vagas, R$ 350,00, 0 estornados', exp, { ...obs, receitaTexto: m.revenueCentsText }, JSON.stringify(exp) === JSON.stringify(obs) && /350,00/.test(m.revenueCentsText))
  const st = [state.T1, state.T2, state.T3, state.T4].map((id) => ticket(id, 'P09 oráculo: estado dos ingressos de E1').json?.status)
  check('P09-05', 9, 'Oráculo independente: T1,T3,T4 confirmed e T2 declined → receita 100+100+150', ['confirmed', 'declined', 'confirmed', 'confirmed'], st, JSON.stringify(st) === JSON.stringify(['confirmed', 'declined', 'confirmed', 'confirmed']))
  // ---------------- Passo 10
  const seq = [['C1', state.C1, 'Entrada liberada'], ['C1 (repetido)', state.C1, 'Ingresso já utilizado'], ['C2', state.C2, 'Ingresso não confirmado'], ['ZZZZZZZZ', 'ZZZZZZZZ', 'Ingresso inválido para este evento']]
  let i = 1
  for (const [lbl, code, expMsg] of seq) {
    const msg = await checkin(a, code)
    await shot(a, `p10-0${i}-checkin-${lbl.replace(/\W+/g, '-')}`)
    check(`P10-0${i}`, 10, `Check-in com ${lbl}`, expMsg, msg, msg === expMsg)
    i++
  }
  await a.getByTestId('dashboard-refresh').click(); await a.waitForTimeout(800)
  const m2 = await metrics(a)
  await shot(a, 'p10-05-painel-e1-apos-checkin')
  const exp2 = { ...exp, checkIns: 1 }
  const obs2 = { confirmed: m2.confirmed, pending: m2.pending, checkIns: m2.checkIns, availableSeats: m2.availableSeats, revenueCents: m2.revenueCents, refunded: m2.refunded }
  state.dashE1after = m2; state.E1_MANAGEMENT_URL = `http://localhost:8080/organizer/events/${E1}`; save()
  check('P10-05', 10, 'Painel de E1 após check-in: 1 check-in, demais inalterados', exp2, { ...obs2, receitaTexto: m2.revenueCentsText }, JSON.stringify(exp2) === JSON.stringify(obs2))
  const t1 = ticket(state.T1, 'P10 complementar T1 checkedIn')
  check('P10-06c', 10, '[complementar] T1 com checkedIn=true na API', true, t1.json?.checkedIn, t1.json?.checkedIn === true)
  // ---------------- Passo 11
  const cB = await ctx(); const b = await cB.newPage()
  await login(b, 'organizador.b@catraca.test', PWD_SEED)
  await b.goto(`${WEB}/organizer/events`); await b.getByTestId('my-events-page').waitFor(); await b.waitForTimeout(800)
  const bList = await b.locator(`[data-event-id="${E1}"]`).count()
  const bTxt = await b.locator('main').innerText()
  await shot(b, 'p11-01-lista-privada-org-b')
  check('P11-01', 11, 'E1 não aparece na lista privada do organizador B', 'ausente', { linhas: bList, nome: bTxt.includes(state.E1name) }, bList === 0 && !bTxt.includes(state.E1name))
  await b.goto(mgmt); await b.waitForTimeout(1500)
  const abB = await absentPrivate(b, state.E1name, [state.C1, state.C2, state.C3x])
  await shot(b, 'p11-02-acesso-direto-org-b')
  check('P11-02', 11, 'Acesso direto de B a E1_MANAGEMENT_URL não expõe nome, indicadores nem ingressos', 'nada de E1', abB, !abB.nameShown && !abB.metricsShown && abB.codesShown.length === 0 && !abB.managementShown)
  const apiB = await pageApi(b, 'GET', `/api/organizer/events/${E1}/dashboard`)
  check('P11-03c', 11, '[complementar] B lendo o painel de E1 pela API interna', '404 sem dados', apiB, apiB.status === 404 && !JSON.stringify(apiB.body).includes('confirmed'))
  await createEvent(b, { name: `HML22 E2 Organizador B ${state.run}`, startsAt: localDate(40), venue: 'Bar do B, Rua C 300', capacity: 1, price: '20,00' })
  const e2 = await submitCreate(b)
  const pub2 = await publish(b)
  await shot(b, 'p11-03-e2-publicado-org-b')
  const l = listEvents('P11 listagem para capturar E2')
  const ev2 = findEv(l.json, e2)
  state.E2 = e2; state.E2name = `HML22 E2 Organizador B ${state.run}`; save()
  check('P11-04', 11, 'E2 criado e publicado por B, visível na API', 'lotação 1, priceCents 2000', ev2, ev2?.availableSeats === 1 && ev2?.priceCents === 2000)
  const rc3 = buy(e2, 'c3@example.com', '4000000000000001', 'P11 compra em E2 (C3)')
  state.TE2 = rc3.json?.ticketId; state.C3 = rc3.json?.code; save()
  const polE2 = await pollTicket(state.TE2, 'confirmed', 8000, 250, 'P11 polling ingresso de E2')
  check('P11-05', 11, 'Compra em E2 pela API, código C3', 'HTTP 202 e confirmed', { http: rc3.status, corpo: rc3.json, confirmado: polE2.reached }, rc3.status === 202 && polE2.reached)
  const cS = await ctx(); const s = await cS.newPage()
  await login(s, 'participante@catraca.test', PWD_SEED)
  await s.goto(mgmt); await s.waitForTimeout(1500)
  const abS = await absentPrivate(s, state.E1name, [state.C1, state.C2, state.C3x])
  await shot(s, 'p11-04-acesso-direto-participante-seed')
  check('P11-06', 11, 'Participante da seed em E1_MANAGEMENT_URL não vê dados privados', 'nada de E1', abS, !abS.nameShown && !abS.metricsShown && abS.codesShown.length === 0 && !abS.managementShown)
  await s.goto(`${WEB}/`); await logout(s)
  await s.goto(mgmt); await s.waitForTimeout(1500)
  const abV = await absentPrivate(s, state.E1name, [state.C1, state.C2, state.C3x])
  await shot(s, 'p11-05-acesso-direto-visitante')
  check('P11-07', 11, 'Visitante em E1_MANAGEMENT_URL não vê dados privados', 'nada de E1', abV, !abV.nameShown && !abV.metricsShown && abV.codesShown.length === 0 && !abV.managementShown)
  await a.goto(mgmt); await a.getByTestId('checkin-code-input').waitFor()
  const msgC3 = await checkin(a, state.C3)
  await shot(a, 'p11-06-checkin-c3-em-e1')
  check('P11-08', 11, 'C3 (ingresso de E2) no check-in de E1', 'Ingresso inválido para este evento', msgC3, msgC3 === 'Ingresso inválido para este evento')
}

async function p12_14() {
  const cA = await ctx(); const a = await cA.newPage()
  await login(a, 'organizador.a@catraca.test', PWD_SEED)
  const cV = await ctx(); const v = await cV.newPage()
  // preparação: E3 criado e publicado, página de gestão aberta
  await createEvent(a, { name: `HML22 E3 Cancelamento ${state.run}`, startsAt: localDate(45), venue: 'Auditório do Cancelamento, Rua D 400', capacity: 5, price: '50,00' })
  const e3 = await submitCreate(a); await publish(a)
  state.E3 = e3; state.E3name = `HML22 E3 Cancelamento ${state.run}`; save()
  const l0 = listEvents('P12 listagem para capturar E3')
  check('P12-01', 12, 'E3 criado e publicado (lotação 5, R$ 50,00)', 'na API com 5 vagas e 5000', findEv(l0.json, e3), findEv(l0.json, e3)?.availableSeats === 5 && findEv(l0.json, e3)?.priceCents === 5000)
  await a.goto(`${WEB}/organizer/events/${e3}`); await a.getByTestId('management-action-cancel').waitFor()
  await shot(a, 'p12-01-gestao-e3-antes')
  await v.goto(`${WEB}/`); await v.getByTestId('storefront-page').waitFor()
  log('prep', { msg: 'E3 pronto, página de gestão aberta; iniciando T5' })
  // ---------------- Passo 12
  const r5 = buy(e3, 't5@example.com', '4000000000000003', 'P12 compra T5 (0003, aprovação lenta)')
  const t5 = r5.sentEpoch; state.T5 = r5.json?.ticketId; state.C5 = r5.json?.code; state.T5sentEpoch = t5; save()
  check('P12-02', 12, 'T5 iniciado (0003) e pendente', 'HTTP 202 pending', { http: r5.status, corpo: r5.json, enviadoEm: r5.sentIso }, r5.status === 202 && r5.json?.status === 'pending')
  const r6 = buy(e3, 't6@example.com', '4000000000000001', 'P12 compra T6 (0001)')
  state.T6 = r6.json?.ticketId; state.C6 = r6.json?.code; state.T6sentEpoch = r6.sentEpoch; save()
  check('P12-03', 12, 'T6 iniciado (0001) e pendente', 'HTTP 202 pending', { http: r6.status, corpo: r6.json, msDesdeT5: r6.sentEpoch - t5 }, r6.status === 202 && r6.json?.status === 'pending')
  const pol6 = await pollTicket(state.T6, 'confirmed', 10000, 200, 'P12 polling T6')
  const t6conf = pol6.epoch
  check('P12-04', 12, 'T6 confirmado', 'confirmed', { confirmado: pol6.reached, msDesdeCompraT6: pol6.reached ? t6conf - r6.sentEpoch : null, msDesdeT5: pol6.reached ? t6conf - t5 : null }, pol6.reached)
  const t5pre = ticket(state.T5, 'P12 T5 imediatamente antes do cancelamento')
  const clickEpoch = Date.now(); const clickIso = iso()
  await a.getByTestId('management-action-cancel').click()
  await a.getByTestId('cancel-confirm').click()
  await a.getByTestId('management-message').waitFor({ timeout: 10000 })
  const effEpoch = Date.now(); const effIso = iso()
  const cancelMsg = await a.getByTestId('management-message').innerText()
  const evStatus = await a.getByTestId('management-status').getAttribute('data-status')
  log('p12-cancel', { clickIso, effIso, cancelMsg, evStatus, t5Iso: new Date(t5).toISOString(), t6Iso: r6.sentIso, t6ConfIso: new Date(t6conf || 0).toISOString() })
  state.cancelClickEpoch = clickEpoch; state.cancelEffEpoch = effEpoch; save()
  await shot(a, 'p12-02-e3-cancelado-gestao')
  check('P12-05', 12, 'T5 ainda pendente no momento do cancelamento', 'pending', { t5: t5pre.json?.status, msDesdeT5: t5pre.sentEpoch - t5 }, t5pre.json?.status === 'pending')
  check('P12-06', 12, 'Cancelamento pela página de gestão efetivado antes de 30 s de T5', '< 30000 ms', { clique: clickIso, efetivado: effIso, cliqueMsDesdeT5: clickEpoch - t5, efetivadoMsDesdeT5: effEpoch - t5, mensagem: cancelMsg, status: evStatus }, evStatus === 'cancelled' && effEpoch - t5 < 30000)
  // ---------------- Passo 13
  const first = { T5: null, T6: null }
  const p13 = performance.now()
  while (performance.now() - p13 < 10000 && (!first.T5 || !first.T6)) {
    const s5 = ticket(state.T5, 'P13 polling T5'); const s6 = ticket(state.T6, 'P13 polling T6')
    if (!first.T5 && s5.json?.status === 'cancelled') first.T5 = s5.sentEpoch - effEpoch
    if (!first.T6 && s6.json?.status === 'refunded') first.T6 = s6.sentEpoch - effEpoch
    if (!first.T5 || !first.T6) await sleep(250)
  }
  check('P13-01', 13, 'T5 pending → cancelled em até 10 s', 'cancelled ≤ 10000 ms após a efetivação', { msAposEfetivacao: first.T5 }, first.T5 !== null && first.T5 <= 10000)
  check('P13-02', 13, 'T6 confirmed → refunded em até 10 s', 'refunded ≤ 10000 ms após a efetivação', { msAposEfetivacao: first.T6 }, first.T6 !== null && first.T6 <= 10000)
  await v.reload(); await v.getByTestId('storefront-page').waitFor(); await v.waitForTimeout(600)
  const inStore = await v.locator(`[data-event-id="${e3}"]`).count()
  await shot(v, 'p13-01-vitrine-sem-e3')
  check('P13-03', 13, 'E3 ausente da vitrine', 'ausente', { cards: inStore, msAposEfetivacao: Date.now() - effEpoch }, inStore === 0)
  const l = listEvents('P13 listagem após cancelamento')
  check('P13-04', 13, 'E3 ausente de GET /api/partner/events', 'ausente', { http: l.status, presente: !!findEv(l.json, e3) }, l.status === 200 && !findEv(l.json, e3))
  const rb = buy(e3, 'apos-cancelamento@example.com', '4000000000000001', 'P13 compra em E3 cancelado')
  check('P13-05', 13, 'Nova compra em E3', 'HTTP 404 {"error":"event_not_available"}', { http: rb.status, corpo: rb.json }, rb.status === 404 && JSON.stringify(rb.json) === '{"error":"event_not_available"}')
  await a.reload(); await a.getByTestId('management-page').waitFor()
  const forms = await a.getByTestId('event-form').count()
  const editTxt = await a.getByTestId('management-edit-section').innerText()
  await shot(a, 'p13-02-gestao-e3-sem-edicao')
  check('P13-06', 13, 'Página de gestão não permite editar E3', 'sem formulário de edição', { formularios: forms, texto: editTxt.replace(/\s+/g, ' ') }, forms === 0)
  const put = await pageApi(a, 'PUT', `/api/organizer/events/${e3}`, { name: 'tentativa', startsAt: new Date(Date.now() + 40 * 86400e3).toISOString(), venue: 'x', capacity: 5, priceCents: 5000 })
  check('P13-07c', 13, '[complementar] serviço recusa edição de E3 cancelado', 'HTTP 4xx', put, put.status >= 400 && put.status < 500)
  // ---------------- Passo 14
  while (Date.now() - t5 < 45200) await sleep(100)
  const s5 = ticket(state.T5, 'P14 consulta de T5 após 45 s'); const s6 = ticket(state.T6, 'P14 consulta de T6 após 45 s')
  check('P14-01', 14, 'T5 continua cancelled após 45 s (aprovação tardia ignorada)', 'cancelled', { corpo: s5.json, msDesdeT5: s5.sentEpoch - t5 }, s5.json?.status === 'cancelled' && s5.sentEpoch - t5 >= 45000)
  check('P14-02', 14, 'T6 permanece refunded', 'refunded', s6.json, s6.json?.status === 'refunded')
  await a.reload(); await a.getByTestId('management-page').waitFor()
  const cancelledMsg = (await a.getByTestId('checkin-event-cancelled').count()) ? await a.getByTestId('checkin-event-cancelled').innerText() : null
  const field = await a.getByTestId('checkin-code-input').count()
  await shot(a, 'p14-01-checkin-e3-evento-cancelado')
  check('P14-03', 14, 'Check-in de C6 em E3: "Evento cancelado" no lugar do campo', 'Evento cancelado', { mensagem: cancelledMsg, campoDeCodigo: field }, cancelledMsg === 'Evento cancelado' && field === 0)
  const ci = await pageApi(a, 'POST', `/api/organizer/events/${e3}/check-ins`, { code: state.C6 })
  check('P14-04c', 14, '[complementar] check-in de C6 pela API interna', 'recusado como Evento cancelado, sem liberar entrada', ci, JSON.stringify(ci.body).includes('Evento cancelado') && !JSON.stringify(ci.body).includes('ENTRY_ALLOWED'))
  const m = await metrics(a)
  await shot(a, 'p14-02-painel-e3')
  const exp = { confirmed: 0, pending: 0, checkIns: 0, availableSeats: 0, revenueCents: 0, refunded: 1 }
  const obs = { confirmed: m.confirmed, pending: m.pending, checkIns: m.checkIns, availableSeats: m.availableSeats, revenueCents: m.revenueCents, refunded: m.refunded }
  state.dashE3 = m; save()
  check('P14-05', 14, 'Painel de E3: 0/0/0/0/R$ 0,00/1 estornado', exp, { ...obs, receitaTexto: m.revenueCentsText }, JSON.stringify(exp) === JSON.stringify(obs))
  const t6c = ticket(state.T6, 'P14 T6 checkedIn')
  check('P14-06', 14, 'Nenhum ingresso reativado; só T6 estornado; check-in não registrado', 'T5 cancelled, T6 refunded checkedIn=false', { T5: s5.json?.status, T6: t6c.json?.status, T6checkedIn: t6c.json?.checkedIn }, s5.json?.status === 'cancelled' && t6c.json?.status === 'refunded' && t6c.json?.checkedIn === false)
}

async function p15(which) {
  const cA = await ctx(); const a = await cA.newPage()
  await login(a, 'organizador.a@catraca.test', PWD_SEED)
  const name = `HML22 ${which} Concorrência ${state.run}`
  await createEvent(a, { name, startsAt: localDate(which === 'E4' ? 50 : 55), venue: 'Arena da Concorrência, Rua E 500', capacity: 5, price: '10,00' })
  const id = await submitCreate(a); await publish(a)
  state[which] = id; state[which + 'name'] = name; save()
  const l = listEvents(`P15 listagem para capturar ${which}`)
  check(`P15-${which}-01`, 15, `${which} criado e publicado (5 vagas, R$ 10,00)`, '5 vagas, 1000', findEv(l.json, id), findEv(l.json, id)?.availableSeats === 5 && findEv(l.json, id)?.priceCents === 1000)
  await a.goto(`${WEB}/organizer/events/${id}`); await metrics(a)
  fs.writeFileSync(`/work/ready-${which}`, id)
  log('prep', { msg: `${which} pronto; aguardando a rajada do host`, id })
  const trig = `/work/trigger-${which}`
  const w0 = Date.now()
  while (!fs.existsSync(trig)) { await sleep(50); if (Date.now() - w0 > 300000) throw new Error('rajada não chegou') }
  const t = JSON.parse(fs.readFileSync(trig, 'utf8'))
  const endEpoch = t.burstEndEpoch
  log('trigger', { ...t, seenLagMs: Date.now() - endEpoch })
  let pass = null; const samples = []
  while (true) {
    await a.getByTestId('dashboard-refresh').click()
    await a.waitForFunction(() => !document.querySelector('[data-testid="dashboard-refresh"]')?.disabled)
    const m = await metrics(a); const el = Date.now() - endEpoch
    samples.push({ msAposFimDaRajada: el, confirmed: m.confirmed, pending: m.pending, availableSeats: m.availableSeats })
    if (m.confirmed === 5 && m.availableSeats === 0 && !pass) { pass = { ...m, el }; await shot(a, `p15-${which}-painel-5-confirmados`); break }
    if (el > 10000) break
    await sleep(400)
  }
  if (!pass) await shot(a, `p15-${which}-painel-apos-10s`)
  log('p15-samples', { which, samples })
  check(`P15-${which}-03`, 15, `Painel de ${which}: 5 confirmados e 0 vagas em até 10 s do fim da rajada`, 'confirmed=5, available=0, ≤ 10000 ms', pass ? { msAposFimDaRajada: pass.el, confirmados: pass.confirmed, vagas: pass.availableSeats } : { amostras: samples.slice(-1) }, !!pass && pass.el <= 10000)
  if (pass) {
    const exp = { pending: 0, checkIns: 0, revenueCents: 5000, refunded: 0 }
    const obs = { pending: pass.pending, checkIns: pass.checkIns, revenueCents: pass.revenueCents, refunded: pass.refunded }
    check(`P15-${which}-04c`, 15, `[complementar R12] painel de ${which}: 0 pendentes, 0 check-ins, R$ 50,00, 0 estornados`, exp, { ...obs, receitaTexto: pass.revenueCentsText }, JSON.stringify(exp) === JSON.stringify(obs))
    state['dash' + which] = pass; save()
  }
}

try {
  log('phase-start', { phase: PHASE, arg: process.argv[3], WEB })
  if (PHASE === 'p01') await p01(process.argv[3])
  else if (PHASE === 'p02_05') await p02_05()
  else if (PHASE === 'p06_08') await p06_08()
  else if (PHASE === 'p09_11') await p09_11()
  else if (PHASE === 'p12_14') await p12_14()
  else if (PHASE === 'p15') await p15(process.argv[3])
  else throw new Error('fase desconhecida')
  log('phase-end', { phase: PHASE })
} catch (e) {
  log('phase-error', { phase: PHASE, error: String(e?.stack || e) })
  process.exitCode = 1
} finally {
  save()
  await browser?.close()
}
