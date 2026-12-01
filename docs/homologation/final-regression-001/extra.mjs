// Passo 23.2 — regressão complementar (fora do fluxo oficial): rajada mista vitrine × API no mesmo evento,
// isolamento entre participantes e verificações de segurança por amostragem. Uso: node extra.mjs <base> <out.json>
import { writeFileSync } from 'node:fs'
const [BASE, OUT] = process.argv.slice(2)
const PWD = 'catraca-local-123', KEY = 'catraca-local-partner-key-2026'
const log = []; const rec = (step, d) => { const e = { t: new Date().toISOString(), step, ...d }; log.push(e); console.log(JSON.stringify(e)) }
class C { constructor() { this.j = {} }
  async r(m, p, b, extra = {}) { const h = { Accept: 'application/json', ...extra }; const ck = Object.entries(this.j).map(([k, v]) => `${k}=${v}`).join('; '); if (ck) h.Cookie = ck; if (this.j['XSRF-TOKEN']) h['X-XSRF-TOKEN'] = decodeURIComponent(this.j['XSRF-TOKEN']); if (b !== undefined) h['Content-Type'] = 'application/json'
    const res = await fetch(BASE + p, { method: m, headers: h, body: b === undefined ? undefined : JSON.stringify(b) }); for (const c of res.headers.getSetCookie?.() ?? []) { const [x] = c.split(';'); const i = x.indexOf('='); this.j[x.slice(0, i)] = x.slice(i + 1) }
    const t = await res.text(); let json; try { json = JSON.parse(t) } catch { json = t.slice(0, 160) } return { status: res.status, json } }
  async login(e, pw = PWD) { await this.r('GET', '/api/public/csrf'); return (await this.r('POST', '/api/auth/login', { email: e, password: pw })).status } }
const partner = async (m, p, b) => { const r = await fetch(BASE + p, { method: m, headers: { 'X-Api-Key': KEY, 'Content-Type': 'application/json' }, body: b ? JSON.stringify(b) : undefined }); const t = await r.text(); let json; try { json = JSON.parse(t) } catch { json = t } return { status: r.status, json } }
const sleep = (ms) => new Promise((r) => setTimeout(r, ms))

const A = new C(); await A.login('organizador.a@catraca.test')
const startsAt = new Date(Date.now() + 30 * 864e5).toISOString().replace(/\.\d+Z$/, 'Z')
for (let round = 1; round <= 2; round++) {
  const ev = await A.r('POST', '/api/organizer/events', { name: `P23.2 misto ${round} ${Date.now()}`, startsAt, venue: 'Sala', capacity: 5, priceCents: 1000 }); await A.r('POST', `/api/organizer/events/${ev.json.id}/publish`)
  const buyers = []
  for (let i = 0; i < 15; i++) { const c = new C(); const email = `misto${round}-${i}-${Date.now()}@example.com`; await c.r('GET', '/api/public/csrf'); await c.r('POST', '/api/auth/register', { name: `Misto ${i}`, email, password: 'misto-senha-123' }); buyers.push(c) }
  const results = await Promise.all([
    ...buyers.map((c) => c.r('POST', `/api/me/events/${ev.json.id}/purchases`, { cardNumber: '4000000000000001' }).then((r) => ['web', r.status])),
    ...Array.from({ length: 15 }, (_, i) => partner('POST', `/api/partner/events/${ev.json.id}/purchases`, { buyerEmail: `mx${i}@example.com`, cardNumber: '4000000000000001' }).then((r) => ['api', r.status])),
  ])
  const count = {}; for (const [ch, s] of results) count[`${ch}-${s}`] = (count[`${ch}-${s}`] || 0) + 1
  await sleep(6000)
  const d = await A.r('GET', `/api/organizer/events/${ev.json.id}/dashboard`)
  const accepted = results.filter(([, s]) => s === 202).length
  rec('mixed-burst', { round, eventId: ev.json.id, count, accepted, dashboard: d.json, pass: accepted === 5 && d.json.confirmed === 5 && d.json.availableSeats === 0 })
}
// isolamento entre participantes
const P1 = new C(); await P1.login('participante@catraca.test')
const ev = await A.r('POST', '/api/organizer/events', { name: `P23.2 iso ${Date.now()}`, startsAt, venue: 'Sala', capacity: 3, priceCents: 1000 }); await A.r('POST', `/api/organizer/events/${ev.json.id}/publish`)
const b1 = await P1.r('POST', `/api/me/events/${ev.json.id}/purchases`, { cardNumber: '4000000000000001' })
const P2 = new C(); const e2 = `iso-${Date.now()}@example.com`; await P2.r('GET', '/api/public/csrf'); const reg = await P2.r('POST', '/api/auth/register', { name: 'Iso', email: e2, password: 'iso-senha-123' })
rec('participant-isolation', { register: reg.status, otherReadsTicket: (await P2.r('GET', `/api/me/tickets/${b1.json.ticketId}`)).status, otherListContains: JSON.stringify((await P2.r('GET', '/api/me/tickets')).json).includes(b1.json.ticketId) })
// perfis e rotas
const V = new C(); await V.r('GET', '/api/public/csrf')
rec('visitor-organizer-area', { status: (await V.r('GET', '/api/organizer/events')).status })
rec('participant-organizer-area', { status: (await P1.r('GET', '/api/organizer/events')).status })
rec('organizer-buys-storefront', { status: (await A.r('POST', `/api/me/events/${ev.json.id}/purchases`, { cardNumber: '4000000000000001' })).status })
rec('participant-checkin', { status: (await P1.r('POST', `/api/organizer/events/${ev.json.id}/check-ins`, { code: 'ZZZZZZZZ' })).status })
rec('login-wrong', { status: await new C().login('participante@catraca.test', 'errada-123456') })
rec('register-duplicate', { status: (await (async () => { const c = new C(); await c.r('GET', '/api/public/csrf'); return c.r('POST', '/api/auth/register', { name: 'Dup', email: 'participante@catraca.test', password: 'qualquer-123' }) })()).status })
rec('post-without-csrf', { status: (await fetch(BASE + `/api/me/events/${ev.json.id}/purchases`, { method: 'POST', headers: { 'Content-Type': 'application/json', Cookie: Object.entries(P1.j).filter(([k]) => k === 'JSESSIONID').map(([k, v]) => `${k}=${v}`).join('') }, body: JSON.stringify({ cardNumber: '4000000000000001' }) })).status })
rec('partner-invalid-email', await partner('POST', `/api/partner/events/${ev.json.id}/purchases`, { buyerEmail: 'nao-e-email', cardNumber: '4000000000000001' }))
rec('partner-nonexistent-event', await partner('POST', '/api/partner/events/00000000-0000-0000-0000-000000000000/purchases', { buyerEmail: 'a@example.com', cardNumber: '4000000000000001' }))
rec('partner-malformed-id', { status: (await partner('GET', '/api/partner/tickets/nao-e-uuid')).status })
rec('actuator-env-exposed', { status: (await fetch(BASE + '/actuator/env')).status })
writeFileSync(OUT, JSON.stringify(log, null, 2))
