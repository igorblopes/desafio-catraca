// EVAL-HML-004 — CT-HML-011: reexecução manual dos itens XAC sem teste automatizado marcado (CT-F04-021, CT-F07-014).
import { chromium } from 'playwright'
import fs from 'node:fs'
const OUT = process.argv[2]; fs.mkdirSync(OUT, { recursive: true })
const W = 'http://localhost:8080', KEY = 'catraca-local-partner-key-2026', CARD = (s) => '400000000000' + s
const ts = () => new Date().toISOString(), sleep = (ms) => new Promise((r) => setTimeout(r, ms))
const rec = (o) => { fs.appendFileSync(`${OUT}/xac-manual.jsonl`, JSON.stringify({ t: ts(), ...o }) + '\n'); console.log(JSON.stringify(o)) }
const partner = async (method, path, body) => { const r = await fetch(W + path, { method, headers: { 'X-Api-Key': KEY, ...(body ? { 'Content-Type': 'application/json' } : {}) }, body: body ? JSON.stringify(body) : undefined }); return { status: r.status, json: await r.json().catch(() => null) } }
const browser = await chromium.connect('ws://127.0.0.1:3333/')
const A = await (await browser.newContext()).newPage()
await A.goto(`${W}/login`); await A.getByTestId('login-email').fill('organizador.a@catraca.test'); await A.getByTestId('login-password').fill('catraca-local-123'); await A.getByTestId('login-submit').click(); await A.waitForURL((u) => !u.pathname.startsWith('/login'))
const api = (method, path, body) => A.evaluate(async ([method, path, body]) => { const m = document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]*)/); const h = { 'Content-Type': 'application/json' }; if (m) h['X-XSRF-TOKEN'] = decodeURIComponent(m[1]); const r = await fetch(path, { method, headers: h, body: body ? JSON.stringify(body) : undefined }); return { status: r.status, json: await r.json().catch(() => null) } }, [method, path, body])
const d = new Date(); d.setMonth(d.getMonth() + 1); d.setUTCHours(20, 0, 0, 0)
const mk = async (name, capacity, priceCents) => { const c = await api('POST', '/api/organizer/events', { name, startsAt: d.toISOString(), venue: 'Sala XAC HML-004', capacity, priceCents }); await api('POST', `/api/organizer/events/${c.json.id}/publish`); return c.json.id }
const results = {}
try {
  // CT-F04-021
  const E = await mk('HML-004 CT-F04-021', 5, 1000)
  const b = await partner('POST', `/api/partner/events/${E}/purchases`, { buyerEmail: 'ct-f04-021@example.com', cardNumber: CARD('0001') })
  let t; for (let i = 0; i < 30; i++) { t = (await partner('GET', `/api/partner/tickets/${b.json.ticketId}`)).json; if (t.status === 'confirmed') break; await sleep(250) }
  rec({ item: 'CT-F04-021', step: 'antes do check-in', purchase: b, ticket: t })
  const ci = await api('POST', `/api/organizer/events/${E}/check-ins`, { code: b.json.code })
  rec({ item: 'CT-F04-021', step: 'check-in pela rota da F05', response: ci })
  const t2 = (await partner('GET', `/api/partner/tickets/${b.json.ticketId}`)).json
  rec({ item: 'CT-F04-021', step: 'depois do check-in', ticket: t2 })
  results['CT-F04-021'] = t.status === 'confirmed' && t.checkedIn === false && ci.json?.message === 'Entrada liberada' && t2.checkedIn === true && t2.status === 'confirmed' ? 'PASS' : 'FAIL'
  // CT-F07-014
  const E2 = await mk('HML-004 CT-F07-014', 5, 10000)
  const t0 = Date.now()
  for (const c of ['0001', '0002', '0003']) rec({ item: 'CT-F07-014', buy: c, r: await partner('POST', `/api/partner/events/${E2}/purchases`, { buyerEmail: `ct-f07-014-${c}@example.com`, cardNumber: CARD(c) }) })
  const dash = async () => (await api('GET', `/api/organizer/events/${E2}/dashboard`)).json
  const v = (x) => x && [x.confirmed, x.pending, x.checkIns ?? x.checkins, x.availableSeats ?? x.available, x.revenueCents ?? x.revenue, x.refunded].join(' / ')
  const d0 = await dash(); rec({ item: 'CT-F07-014', at: 'logo após', ms: Date.now() - t0, dash: d0, tuple: v(d0) })
  await sleep(Math.max(0, 5000 - (Date.now() - t0))); const d5 = await dash(); rec({ item: 'CT-F07-014', at: '5 s', ms: Date.now() - t0, dash: d5, tuple: v(d5) })
  await sleep(Math.max(0, 41000 - (Date.now() - t0))); const d41 = await dash(); rec({ item: 'CT-F07-014', at: '41 s', ms: Date.now() - t0, dash: d41, tuple: v(d41) })
  results['CT-F07-014'] = { d0: v(d0), d5: v(d5), d41: v(d41) }
} catch (e) { rec({ error: String(e.stack).slice(0, 500) }) }
await browser.close()
fs.writeFileSync(`${OUT}/xac-manual-summary.json`, JSON.stringify({ finishedAt: ts(), results }, null, 2)); console.log(JSON.stringify(results))
