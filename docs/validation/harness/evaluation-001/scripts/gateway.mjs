// Passo 21 — observa o gateway simulado no modo padrão (sem alterar tempos). Uso: node gateway.mjs <base> <out.json>
import { writeFileSync } from 'node:fs';
const [BASE = 'http://localhost:8080', OUT = 'gateway.json'] = process.argv.slice(2);
const KEY = 'catraca-local-partner-key-2026';
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const cookies = {};
async function req(method, path, body) {
  const h = { Accept: 'application/json' };
  const ck = Object.entries(cookies).map(([k, v]) => `${k}=${v}`).join('; '); if (ck) h.Cookie = ck;
  if (cookies['XSRF-TOKEN']) h['X-XSRF-TOKEN'] = decodeURIComponent(cookies['XSRF-TOKEN']);
  if (body) h['Content-Type'] = 'application/json';
  const r = await fetch(BASE + path, { method, headers: h, body: body ? JSON.stringify(body) : undefined });
  for (const c of r.headers.getSetCookie()) { const [p] = c.split(';'); const i = p.indexOf('='); cookies[p.slice(0, i)] = p.slice(i + 1); }
  const t = await r.text(); try { return { status: r.status, json: JSON.parse(t) }; } catch { return { status: r.status, json: t }; }
}
const partner = async (method, path, body) => {
  const r = await fetch(BASE + path, { method, headers: { 'X-Api-Key': KEY, 'Content-Type': 'application/json' }, body: body ? JSON.stringify(body) : undefined });
  return { status: r.status, json: await r.json() };
};
await req('GET', '/api/auth/me');
await req('POST', '/api/auth/login', { email: 'organizador.a@catraca.test', password: 'catraca-local-123' });
const startsAt = new Date(Date.now() + 40 * 86400e3).toISOString().replace(/\.\d+Z$/, 'Z');
const ev = await req('POST', '/api/organizer/events', { name: `P21 gateway ${new Date().toISOString()}`, startsAt, venue: 'Bar do Teste', capacity: 10, priceCents: 5000 });
await req('POST', `/api/organizer/events/${ev.json.id}/publish`);
const cards = { '0001': '4000000000000001', '0002': '4000000000000002', '0003': '4000000000000003', '0004': '4000000000000004', '0009': '4000000000000009' };
const t = {};
for (const [k, card] of Object.entries(cards)) {
  const r = await partner('POST', `/api/partner/events/${ev.json.id}/purchases`, { buyerEmail: `gw${k}@example.com`, cardNumber: card });
  t[k] = { id: r.json.ticketId, start: Date.now(), initial: r.json.status, http: r.status };
}
const bad = await partner('POST', `/api/partner/events/${ev.json.id}/purchases`, { buyerEmail: 'x@example.com', cardNumber: '400000001' });
const deadline = Date.now() + 60000;
while (Date.now() < deadline && Object.values(t).some((x) => !x.final)) {
  for (const x of Object.values(t)) {
    if (x.final) continue;
    const r = await partner('GET', `/api/partner/tickets/${x.id}`);
    if (r.json.status !== 'pending') { x.final = r.json.status; x.observedMs = Date.now() - x.start; }
  }
  await sleep(250);
}
const result = { eventId: ev.json.id, invalidCard: { status: bad.status, body: bad.json }, cards: Object.fromEntries(Object.entries(t).map(([k, x]) => [k, { http: x.http, initial: x.initial, final: x.final ?? 'pending(timeout)', observedMs: x.observedMs }])) };
console.log(JSON.stringify(result, null, 2));
writeFileSync(OUT, JSON.stringify(result, null, 2));
