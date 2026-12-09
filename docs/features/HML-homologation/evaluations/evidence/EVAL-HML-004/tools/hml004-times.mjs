// EVAL-HML-004 — CT-HML-014 (CT-F03-006, CT-F03-008) e CT-F06-011 em modo padrão (tempos oficiais).
// Uso: node hml004-times.mjs <dirEvidencias>   (ambiente no ar por ./scripts/up.sh; browser via playwright run-server)
import { chromium } from 'playwright'
import fs from 'node:fs'
import { execFileSync } from 'node:child_process'
const CARD = (last4) => '400000000000' + last4 // cartões de teste do brief, sem o número completo no arquivo versionado

const OUT = process.argv[2]
fs.mkdirSync(`${OUT}/screens`, { recursive: true })
const W = 'http://localhost:8080', KEY = 'catraca-local-partner-key-2026', PWD = 'catraca-local-123'
const REPO = '/home/user/eval-hml-004'
const ts = () => new Date().toISOString()
const log = (o) => { fs.appendFileSync(`${OUT}/timeline.jsonl`, JSON.stringify({ t: ts(), ...o }) + '\n'); console.log(JSON.stringify(o)) }
const sleep = (ms) => new Promise((r) => setTimeout(r, ms))
const sql = (q) => execFileSync(`${REPO}/scripts/db-sql.sh`, [q], { cwd: REPO }).toString()
async function partner(method, path, body) {
  const r = await fetch(W + path, { method, headers: { 'X-Api-Key': KEY, ...(body ? { 'Content-Type': 'application/json' } : {}) }, body: body ? JSON.stringify(body) : undefined })
  const text = await r.text(); let json = null; try { json = JSON.parse(text) } catch {}
  fs.appendFileSync(`${OUT}/http.jsonl`, JSON.stringify({ t: ts(), via: 'partner', method, path, body, status: r.status, response: json ?? text }) + '\n')
  return { status: r.status, json }
}
const browser = await chromium.connect('ws://127.0.0.1:3333/')
async function session(email) {
  const page = await (await browser.newContext({ viewport: { width: 1280, height: 900 } })).newPage()
  await page.goto(`${W}/login`)
  await page.getByTestId('login-email').fill(email); await page.getByTestId('login-password').fill(PWD)
  await page.getByTestId('login-submit').click()
  await page.waitForURL((u) => !u.pathname.startsWith('/login'), { timeout: 15000 })
  return page
}
// fetch no contexto da página logada (cookie de sessão + X-XSRF-TOKEN, como o httpClient do frontend)
async function api(page, method, path, body) {
  const r = await page.evaluate(async ([method, path, body]) => {
    const m = document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]*)/)
    const headers = { Accept: 'application/json' }
    if (m) headers['X-XSRF-TOKEN'] = decodeURIComponent(m[1])
    if (body !== null) headers['Content-Type'] = 'application/json'
    const res = await fetch(path, { method, headers, credentials: 'same-origin', body: body === null ? undefined : JSON.stringify(body) })
    const text = await res.text(); let json = null; try { json = JSON.parse(text) } catch {}
    return { status: res.status, json: json ?? text }
  }, [method, path, body ?? null])
  fs.appendFileSync(`${OUT}/http.jsonl`, JSON.stringify({ t: ts(), via: 'session', method, path, body, status: r.status, response: r.json }) + '\n')
  return r
}
const nextMonth = () => { const d = new Date(); d.setMonth(d.getMonth() + 1); d.setUTCHours(20, 0, 0, 0); return d.toISOString() }

const result = { checks: [] }
const check = (item, name, ok, observed) => { result.checks.push({ item, name, ok: !!ok, observed }); console.log(`${ok ? 'PASS' : 'FAIL'} [${item}] ${name} :: ${JSON.stringify(observed)}`) }

try {
  const A = await session('organizador.a@catraca.test')
  const P = await session('participante@catraca.test')
  const mk = async (name, capacity, priceCents) => {
    const c = await api(A, 'POST', '/api/organizer/events', { name, startsAt: nextMonth(), venue: 'Sala HML-004', capacity, priceCents })
    const p = await api(A, 'POST', `/api/organizer/events/${c.json.id}/publish`)
    log({ created: name, id: c.json.id, create: c.status, publish: p.status })
    return c.json.id
  }

  // ---------- CT-F03-006 (3 × 0001) e CT-F03-008 (2 × 0003), compras pela vitrine (sessão do participante), polling 250 ms
  const ET = await mk('HML-004 tempos', 20, 1000)
  const buys = []
  for (const card of [CARD('0001'), CARD('0001'), CARD('0001'), CARD('0003'), CARD('0003')]) {
    const tReq = Date.now()
    const r = await api(P, 'POST', `/api/me/events/${ET}/purchases`, { cardNumber: card })
    buys.push({ card: card.slice(-4), tReq, tResp: Date.now(), status: r.status, ticketId: r.json?.ticketId, obs: [] })
  }
  const end = Date.now() + 46000
  while (Date.now() < end && buys.some((b) => !b.final)) {
    for (const b of buys) {
      if (b.final) continue
      const r = await api(P, 'GET', `/api/me/tickets/${b.ticketId}`)
      const ms = Date.now() - b.tReq
      b.obs.push([ms, r.json?.status])
      if (r.json?.status !== 'pending') { b.final = r.json?.status; b.finalMs = ms }
    }
    await sleep(250)
  }
  const ids = buys.map((b) => `'${b.ticketId}'`).join(',')
  const q = `select t.id, j.card_last4, j.simulated_outcome, t.status, round(extract(epoch from (j.due_at - t.created_at))::numeric,3) as due_minus_created_s, round(extract(epoch from (t.status_changed_at - j.due_at))::numeric,3) as changed_minus_due_s, j.state, j.result_note from tickets t join payment_jobs j on j.ticket_id=t.id where t.id in (${ids}) order by t.created_at`
  const sqlOut = sql(q)
  fs.writeFileSync(`${OUT}/times-sql.txt`, `# ${ts()}\n$ ./scripts/db-sql.sh "${q}"\n${sqlOut}`)
  const rows = Object.fromEntries(sqlOut.split('\n').filter((l) => /^\s*[0-9a-f]{8}-/.test(l)).map((l) => { const c = l.split('|').map((s) => s.trim()); return [c[0], { last4: c[1], status: c[3], dueMinusCreated: +c[4], changedMinusDue: +c[5] }] }))
  const table = []
  for (const b of buys) {
    const s = rows[b.ticketId] ?? {}
    const lastPendingMs = Math.max(-1, ...b.obs.filter(([, st]) => st === 'pending').map(([m]) => m))
    table.push({ card: b.card, ticketId: b.ticketId, http: b.status, firstObsMs: b.obs[0]?.[0], lastPendingObsMs: lastPendingMs, final: b.final, finalObsMs: b.finalMs, dueMinusCreatedS: s.dueMinusCreated, changedMinusDueS: s.changedMinusDue, observations: b.obs.length })
    if (b.card === '0001') {
      check('CT-F03-006', `0001 ${b.ticketId.slice(0, 8)}`, b.status === 202 && s.dueMinusCreated >= 2 && s.dueMinusCreated <= 4 && s.changedMinusDue >= 0 && s.changedMinusDue <= 1 && b.obs.filter(([m]) => m < 2000).every(([, st]) => st === 'pending') && b.final === 'confirmed' && b.finalMs <= 5000, table.at(-1))
    } else {
      check('CT-F03-008', `0003 ${b.ticketId.slice(0, 8)}`, b.status === 202 && s.dueMinusCreated >= 30 && s.dueMinusCreated <= 40 && b.obs.filter(([m]) => m < 30000).every(([, st]) => st === 'pending') && b.final === 'confirmed' && b.finalMs <= 41000, table.at(-1))
    }
  }
  fs.writeFileSync(`${OUT}/times-table.json`, JSON.stringify(table, null, 2))
  fs.writeFileSync(`${OUT}/times-observations.json`, JSON.stringify(buys, null, 1))

  // ---------- CT-F06-011
  const E = await mk('HML-004 CT-F06-011', 10, 10000)
  const tl = {}
  tl.t_req = Date.now()
  const slow = await partner('POST', `/api/partner/events/${E}/purchases`, { buyerEmail: 'slow.hml004@example.com', cardNumber: CARD('0003') })
  log({ step: 2, slow })
  // passo 3: compra pela vitrine (interface) com 0001
  await P.goto(`${W}/events/${E}`)
  await P.getByTestId('card-number').fill(CARD('0001'))
  await P.getByTestId('buy-button').click()
  await P.getByTestId('purchase-code').waitFor({ timeout: 10000 })
  const fastCode = (await P.getByTestId('purchase-code').innerText()).trim()
  tl.t_fast_req = Date.now()
  const mine = await api(P, 'GET', '/api/me/tickets')
  const fast = (Array.isArray(mine.json) ? mine.json : []).find((t) => t.code === fastCode)
  const fastId = fast?.ticketId ?? fast?.id
  log({ step: 3, fastCode, fastId })
  let fs4
  while (Date.now() - tl.t_fast_req < 6000) { fs4 = (await api(P, 'GET', `/api/me/tickets/${fastId}`)).json?.status; if (fs4 === 'confirmed') break; await sleep(250) }
  tl.t_fast_confirmed = Date.now()
  check('CT-F06-011', 'passo 4: T_fast confirmed ≤ 6 s', fs4 === 'confirmed', { ms: tl.t_fast_confirmed - tl.t_fast_req })
  const c5 = await api(A, 'POST', `/api/organizer/events/${E}/cancel`)
  tl.t_cancel = Date.now()
  check('CT-F06-011', 'passo 5: CANCEL antes de 25 s de t_req', c5.status === 200 && tl.t_cancel - tl.t_req < 25000, { status: c5.status, msSinceReq: tl.t_cancel - tl.t_req, body: c5.json })
  const pub = await (await fetch(`${W}/api/public/events`)).json()
  const par = (await partner('GET', '/api/partner/events')).json
  check('CT-F06-011', 'passo 6: ausente em /api/public/events e /api/partner/events', !JSON.stringify(pub).includes(E) && !par.some((e) => e.id === E), {})
  const n7a = await api(P, 'POST', `/api/me/events/${E}/purchases`, { cardNumber: CARD('0001') })
  const n7b = await partner('POST', `/api/partner/events/${E}/purchases`, { buyerEmail: 'late.hml004@example.com', cardNumber: CARD('0001') })
  check('CT-F06-011', 'passo 7: vitrine e API 404 event_not_available', n7a.status === 404 && n7a.json?.error === 'event_not_available' && n7b.status === 404 && JSON.stringify(n7b.json) === '{"error":"event_not_available"}', { vitrine: n7a, api: n7b })
  let f8, s9, s9api
  while (Date.now() - tl.t_cancel < 10000) {
    f8 = (await api(P, 'GET', `/api/me/tickets/${fastId}`)).json?.status
    s9api = (await partner('GET', `/api/partner/tickets/${slow.json.ticketId}`)).json?.status
    if (f8 === 'refunded' && s9api === 'cancelled') break
    await sleep(250)
  }
  tl.t_89 = Date.now()
  s9 = sql(`select status from tickets where id='${slow.json.ticketId}'`)
  check('CT-F06-011', 'passos 8–9: T_fast refunded e T_slow cancelled (SQL e API) ≤ 10 s', f8 === 'refunded' && s9api === 'cancelled' && /cancelled/.test(s9), { msSinceCancel: tl.t_89 - tl.t_cancel, fast: f8, slowApi: s9api, slowSql: s9.split('\n')[2]?.trim() })
  const ev = (await api(A, 'GET', `/api/organizer/events/${E}`)).json
  const p10 = await api(A, 'PUT', `/api/organizer/events/${E}`, { name: ev.name, startsAt: ev.startsAt, venue: ev.venue, capacity: 11, priceCents: ev.priceCents })
  const b10 = await api(A, 'POST', `/api/organizer/events/${E}/publish`)
  check('CT-F06-011', 'passo 10: PUT e publish → 409 event_cancelled', p10.status === 409 && p10.json?.error === 'event_cancelled' && b10.status === 409 && b10.json?.error === 'event_cancelled', { put: p10, publish: b10 })
  await A.goto(`${W}/organizer/events/${E}`); await A.getByTestId('management-page').waitFor()
  let m11
  if (await A.getByTestId('checkin-code-input').count()) {
    await A.getByTestId('checkin-code-input').fill(fastCode); await A.getByTestId('checkin-submit').click(); await sleep(1500)
    m11 = (await A.locator('[data-testid="checkin-message"],[data-testid="checkin-error"]').first().innerText()).trim()
  } else m11 = (await A.getByTestId('checkin-event-cancelled').innerText()).trim()
  const m11api = await api(A, 'POST', `/api/organizer/events/${E}/check-ins`, { code: fastCode })
  await A.screenshot({ path: `${OUT}/screens/ct-f06-011-checkin.png`, fullPage: true })
  check('CT-F06-011', 'passo 11: check-in de T_fast → Evento cancelado', m11.includes('Evento cancelado'), { ui: m11, api: m11api })
  await sleep(Math.max(0, 45000 - (Date.now() - tl.t_req)))
  tl.t_45 = Date.now()
  const s12 = (await partner('GET', `/api/partner/tickets/${slow.json.ticketId}`)).json
  const j12 = sql(`select t.status, j.state, j.simulated_outcome, j.result_note, j.due_at, j.processed_at, t.status_changed_at from tickets t join payment_jobs j on j.ticket_id=t.id where t.event_id='${E}' order by t.created_at`)
  fs.writeFileSync(`${OUT}/ct-f06-011-sql.txt`, `# ${ts()} evento ${E}\n${j12}`)
  check('CT-F06-011', 'passo 12: aos 45 s T_slow cancelled e job ignored_not_pending', s12?.status === 'cancelled' && /ignored_not_pending/.test(j12), { msSinceReq: tl.t_45 - tl.t_req, slow: s12 })
  const logs = execFileSync(`${REPO}/scripts/logs.sh`, ['api'], { cwd: REPO }).toString().split('\n').filter((l) => l.includes('late_response_ignored') && l.includes(slow.json.ticketId))
  fs.writeFileSync(`${OUT}/ct-f06-011-log-late-response.txt`, logs.join('\n') + '\n')
  check('CT-F06-011', 'log payment.late_response_ignored do T_slow', logs.length > 0, { lines: logs.length })
  fs.writeFileSync(`${OUT}/ct-f06-011-timeline.json`, JSON.stringify({ event: E, slow: slow.json, fastCode, fastId, ...Object.fromEntries(Object.entries(tl).map(([k, v]) => [k, new Date(v).toISOString()])) }, null, 2))
} catch (e) {
  console.log('ERRO', e.stack); check('script', 'execução', false, String(e.stack).slice(0, 600))
} finally {
  await browser.close()
  fs.writeFileSync(`${OUT}/summary.json`, JSON.stringify({ finishedAt: ts(), checks: result.checks }, null, 2))
}
