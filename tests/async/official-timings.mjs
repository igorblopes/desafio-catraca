#!/usr/bin/env node
// ASYNC-07 — tempos OFICIAIS do gateway simulado medidos no ambiente real (GATE-17; F03 CT-F03-002,
// 006..011). Roda contra a aplicação subida pelo ./scripts/up.sh no perfil padrão (nunca o perfil
// test): aprovação/recusa rápidas sorteadas em 2–4 s e lentas em 30–40 s, mais o polling do worker.
//
// Fluxo: o organizador A da seed cria e publica um evento novo; o participante da seed compra pela
// rota da vitrine (POST /api/me/events/{id}/purchases) com os finais 0001, 0002, 0003, 0004 e 0099
// e mais cinco 0001 simultâneos; cada ingresso é consultado a cada 250 ms (GET /api/me/tickets/{id})
// até sair de pending. O tempo medido vai da resposta 202 até a primeira leitura do estado final.
//
// Uso: node tests/async/official-timings.mjs --base-url http://web:8080 [--password <seed>] [--output x.json]
// Saída: tabela legível no stderr e JSON (cartões só com os 4 últimos dígitos) no --output ou stdout.
// Código de saída: 0 = todos os limites respeitados; 1 = algum limite violado ou erro; 2 = uso.

import { writeFileSync } from 'node:fs'

const args = Object.fromEntries(
  process.argv.slice(2).reduce((acc, cur, i, all) => (cur.startsWith('--') ? [...acc, [cur.slice(2), all[i + 1]]] : acc), []),
)
const BASE = args['base-url']
if (!BASE) {
  console.error('uso: node tests/async/official-timings.mjs --base-url <URL> [--password <senha da seed>] [--output arquivo.json]')
  process.exit(2)
}
const PASSWORD = args.password ?? process.env.CATRACA_SEED_PASSWORD ?? 'catraca-local-123'
const POLL_MS = 250
// Limites oficiais (spec §8; BRF-02). A margem superior cobre o polling do worker (500 ms) e o
// polling desta medição (250 ms); a inferior prova que o perfil reduzido NÃO está ativo.
const LIMITS = {
  '0001': { final: 'confirmed', minMs: 1_900, maxMs: 5_000 },
  '0002': { final: 'declined', minMs: 1_900, maxMs: 5_000 },
  '0003': { final: 'confirmed', minMs: 29_900, maxMs: 41_500 },
  '0004': { final: 'declined', minMs: 29_900, maxMs: 41_500 },
  '0099': { final: 'declined', minMs: 1_900, maxMs: 5_000 },
}

const card = (last4) => `400000000000${last4}`
const mask = (text) => String(text).replace(/\d{12}(\d{4})/g, '************$1')

class Session {
  constructor() {
    this.cookies = new Map()
  }
  async request(method, path, body) {
    const headers = { Accept: 'application/json' }
    if (body !== undefined) headers['Content-Type'] = 'application/json'
    if (method !== 'GET') {
      if (!this.cookies.has('XSRF-TOKEN')) await this.request('GET', '/api/public/events')
      headers['X-XSRF-TOKEN'] = decodeURIComponent(this.cookies.get('XSRF-TOKEN') ?? '')
    }
    headers.Cookie = [...this.cookies].map(([k, v]) => `${k}=${v}`).join('; ')
    const res = await fetch(BASE + path, { method, headers, body: body === undefined ? undefined : JSON.stringify(body), redirect: 'manual' })
    for (const set of res.headers.getSetCookie?.() ?? []) {
      const [pair] = set.split(';')
      const eq = pair.indexOf('=')
      this.cookies.set(pair.slice(0, eq).trim(), pair.slice(eq + 1).trim())
    }
    const text = await res.text()
    let json
    try {
      json = text ? JSON.parse(text) : undefined
    } catch {
      json = undefined
    }
    return { status: res.status, json }
  }
  async login(email) {
    const r = await this.request('POST', '/api/auth/login', { email, password: PASSWORD })
    if (r.status !== 200) throw new Error(`login de ${email} falhou: HTTP ${r.status}`)
  }
}

const sleep = (ms) => new Promise((r) => setTimeout(r, ms))

async function purchase(session, eventId, last4, label) {
  const sentAt = performance.now()
  const r = await session.request('POST', `/api/me/events/${eventId}/purchases`, { cardNumber: card(last4) })
  const acceptedAt = performance.now()
  if (r.status !== 202 || r.json?.status !== 'pending') {
    throw new Error(`compra ${label} (final ${last4}) não foi aceita como pending: HTTP ${r.status} ${mask(JSON.stringify(r.json))}`)
  }
  return { label, last4, ticketId: r.json.ticketId, code: r.json.code, responseMs: Math.round(acceptedAt - sentAt), acceptedAt }
}

async function awaitFinal(session, item, deadlineMs) {
  const samples = []
  for (;;) {
    const r = await session.request('GET', `/api/me/tickets/${item.ticketId}`)
    const elapsed = Math.round(performance.now() - item.acceptedAt)
    const status = r.json?.status
    if (samples.length === 0 || samples[samples.length - 1].status !== status) samples.push({ elapsedMs: elapsed, status })
    if (status && status !== 'pending') return { ...item, final: status, elapsedMs: elapsed, transitions: samples }
    if (elapsed > deadlineMs) return { ...item, final: 'pending', elapsedMs: elapsed, transitions: samples }
    await sleep(POLL_MS)
  }
}

async function main() {
  const org = new Session()
  await org.login('organizador.a@catraca.test')
  const startsAt = new Date(Date.now() + 30 * 86_400_000).toISOString()
  const created = await org.request('POST', '/api/organizer/events', {
    name: `ASYNC-07 tempos oficiais ${Date.now()}`, startsAt, venue: 'Gates', capacity: 20, priceCents: 1000,
  })
  if (created.status !== 201) throw new Error(`criação do evento falhou: HTTP ${created.status}`)
  const eventId = created.json.id
  const pub = await org.request('POST', `/api/organizer/events/${eventId}/publish`)
  if (pub.status !== 200) throw new Error(`publicação falhou: HTTP ${pub.status}`)

  const buyer = new Session()
  await buyer.login('participante@catraca.test')
  const items = []
  for (const last4 of Object.keys(LIMITS)) items.push(await purchase(buyer, eventId, last4, `final-${last4}`))
  const burst = await Promise.all([1, 2, 3, 4, 5].map((i) => purchase(buyer, eventId, '0001', `simultanea-${i}-final-0001`)))
  items.push(...burst)

  const results = await Promise.all(items.map((item) => awaitFinal(buyer, item, LIMITS[item.last4].maxMs + 5_000)))
  const rows = results.map((r) => {
    const limit = LIMITS[r.last4]
    const ok = r.final === limit.final && r.elapsedMs >= limit.minMs && r.elapsedMs <= limit.maxMs && r.responseMs < 1_000
    return {
      label: r.label, card: `************${r.last4}`, ticketId: r.ticketId, responseMs: r.responseMs,
      expected: `${limit.final} em ${limit.minMs}..${limit.maxMs} ms`, final: r.final, elapsedMs: r.elapsedMs,
      transitions: r.transitions, ok,
    }
  })
  for (const row of rows) {
    console.error(`${row.ok ? 'OK  ' : 'FAIL'} ${row.label.padEnd(26)} resposta ${String(row.responseMs).padStart(5)} ms · ${row.final.padEnd(9)} em ${String(row.elapsedMs).padStart(6)} ms (esperado ${row.expected})`)
  }
  const failed = rows.filter((r) => !r.ok).length
  console.error(`Resultado: ${failed === 0 ? 'PASS' : 'FAIL'} — ${rows.length - failed}/${rows.length} dentro dos limites oficiais`)
  const json = JSON.stringify({ scenario: 'ASYNC-07', baseUrl: BASE, eventId, pollMs: POLL_MS, limits: LIMITS, results: rows }, null, 2)
  if (args.output) writeFileSync(args.output, json)
  else process.stdout.write(json)
  process.exit(failed === 0 ? 0 : 1)
}

main().catch((e) => {
  console.error(`official-timings: ${mask(e.message)}`)
  process.exit(1)
})
