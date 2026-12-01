// Passo 23.2 — verificações HTTP do avaliador do harness (escritas nesta sessão; fora do clone avaliado).
// Uso: node p232-check.mjs <seed|smoke|gateway> <baseUrl> <out.json>
// Credenciais: valores de demonstração da seed (README §5); não são gravadas na saída.
import { writeFileSync } from 'node:fs';

const [mode, BASE, OUT] = process.argv.slice(2);
const PASSWORD = 'catraca-local-123';
const KEY = 'catraca-local-partner-key-2026';
const ACC = { orgA: 'organizador.a@catraca.test', orgB: 'organizador.b@catraca.test', participant: 'participante@catraca.test' };
const log = [];
const rec = (step, data = {}) => { const e = { t: new Date().toISOString(), step, ...data }; log.push(e); console.log(JSON.stringify(e)); };
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

class Client {
  constructor() { this.jar = {}; }
  async req(method, path, body) {
    const h = { Accept: 'application/json' };
    const ck = Object.entries(this.jar).map(([k, v]) => `${k}=${v}`).join('; ');
    if (ck) h.Cookie = ck;
    if (this.jar['XSRF-TOKEN']) h['X-XSRF-TOKEN'] = decodeURIComponent(this.jar['XSRF-TOKEN']);
    if (body !== undefined) h['Content-Type'] = 'application/json';
    const res = await fetch(BASE + path, { method, headers: h, body: body === undefined ? undefined : JSON.stringify(body) });
    for (const c of res.headers.getSetCookie?.() ?? []) { const [p] = c.split(';'); const i = p.indexOf('='); this.jar[p.slice(0, i)] = p.slice(i + 1); }
    const txt = await res.text(); let json; try { json = JSON.parse(txt); } catch { json = txt.slice(0, 200); }
    return { status: res.status, json };
  }
  async login(email, password = PASSWORD) {
    await this.req('GET', '/api/public/csrf');
    const r = await this.req('POST', '/api/auth/login', { email, password });
    const me = await this.req('GET', '/api/auth/me');
    return { login: r.status, me: me.status, role: me.json?.role };
  }
}
async function partner(method, path, body, key = KEY) {
  const h = { Accept: 'application/json' };
  if (key) h['X-Api-Key'] = key;
  if (body) h['Content-Type'] = 'application/json';
  const res = await fetch(BASE + path, { method, headers: h, body: body ? JSON.stringify(body) : undefined });
  const txt = await res.text(); let json; try { json = JSON.parse(txt); } catch { json = txt.slice(0, 200); }
  return { status: res.status, json };
}
async function until(fn, target, limit) {
  const s = Date.now(); let last;
  while (Date.now() - s < limit) { last = await fn(); if (last === target) return { ok: true, ms: Date.now() - s }; await sleep(200); }
  return { ok: false, ms: Date.now() - s, last };
}
async function newEvent(a, capacity, label) {
  const startsAt = new Date(Date.now() + 30 * 86400e3).toISOString().replace(/\.\d+Z$/, 'Z');
  const name = `P23.2 ${label} ${new Date().toISOString()}`;
  const c = await a.req('POST', '/api/organizer/events', { name, startsAt, venue: 'Sala de avaliação', capacity, priceCents: 10000 });
  const p = await a.req('POST', `/api/organizer/events/${c.json?.id}/publish`);
  rec('event', { label, create: c.status, publish: p.status, eventStatus: p.json?.status, capacity });
  return { id: c.json?.id, name };
}

async function seed() {
  for (const [k, e] of Object.entries(ACC)) rec('login', { account: k, ...(await new Client().login(e)) });
  rec('login-wrong-password', { status: (await new Client().login(ACC.orgA, 'senha-errada-xyz')).login });
  const p = await partner('GET', '/api/partner/events'); rec('partner-with-key', { status: p.status, isArray: Array.isArray(p.json) });
  rec('partner-no-key', await partner('GET', '/api/partner/events', undefined, null));
  rec('partner-bad-key', await partner('GET', '/api/partner/events', undefined, 'chave-invalida'));
  const h = await fetch(BASE + '/api/health'); rec('health', { status: h.status, body: await h.text() });
  const w = await fetch(BASE + '/'); const html = await w.text(); rec('web-root', { status: w.status, type: w.headers.get('content-type'), hasRoot: html.includes('id="root"') });
}

async function smoke() {
  const a = new Client(); const b = new Client(); const p = new Client();
  rec('login', { account: 'orgA', ...(await a.login(ACC.orgA)) });
  rec('login', { account: 'orgB', ...(await b.login(ACC.orgB)) });
  rec('login', { account: 'participant', ...(await p.login(ACC.participant)) });
  const ev = await newEvent(a, 2, 'smoke');
  const vit = await (await fetch(BASE + '/api/public/events')).json();
  const v = vit.find?.((e) => e.id === ev.id); rec('storefront-has-event', { found: !!v, availableSeats: v?.availableSeats, priceCents: v?.priceCents });
  const pe = await partner('GET', '/api/partner/events'); const pv = pe.json.find?.((e) => e.id === ev.id);
  rec('partner-has-event', { status: pe.status, found: !!pv, availableSeats: pv?.availableSeats });
  rec('orgB-reads-orgA-event', { status: (await b.req('GET', `/api/organizer/events/${ev.id}`)).status });
  rec('orgB-reads-orgA-dashboard', { status: (await b.req('GET', `/api/organizer/events/${ev.id}/dashboard`)).status });
  const t0 = Date.now();
  const buy = await p.req('POST', `/api/me/events/${ev.id}/purchases`, { cardNumber: '4000000000000001' });
  rec('storefront-purchase', { status: buy.status, ticketStatus: buy.json?.status, hasCode: !!buy.json?.code });
  const tid = buy.json?.ticketId;
  rec('storefront-confirmation', { ...(await until(async () => (await p.req('GET', `/api/me/tickets/${tid}`)).json?.status, 'confirmed', 15000)), sincePurchaseMs: Date.now() - t0 });
  const mine = await p.req('GET', '/api/me/tickets'); const row = mine.json.find?.((t) => t.ticketId === tid);
  rec('my-tickets', { status: mine.status, ticketStatus: row?.status, hasCode: !!row?.code });
  const t1 = Date.now();
  const pb = await partner('POST', `/api/partner/events/${ev.id}/purchases`, { buyerEmail: 'comprador@example.com', cardNumber: '4000000000000001' });
  rec('partner-purchase', { status: pb.status, ticketStatus: pb.json?.status, hasCode: !!pb.json?.code });
  const ptid = pb.json?.ticketId;
  rec('partner-confirmation', { ...(await until(async () => (await partner('GET', `/api/partner/tickets/${ptid}`)).json?.status, 'confirmed', 15000)), sincePurchaseMs: Date.now() - t1 });
  const d = await a.req('GET', `/api/organizer/events/${ev.id}/dashboard`); rec('dashboard', { status: d.status, ...d.json });
  const third = await partner('POST', `/api/partner/events/${ev.id}/purchases`, { buyerEmail: 'outro@example.com', cardNumber: '4000000000000001' });
  rec('third-purchase-sold-out', { status: third.status, body: third.json });
  return { eventId: ev.id };
}

async function gateway() {
  const a = new Client(); const p = new Client();
  await a.login(ACC.orgA); await p.login(ACC.participant);
  const ev = await newEvent(a, 10, 'gateway');
  const cases = [['0001', 'confirmed', 2000, 5000], ['0002', 'declined', 2000, 5000], ['0009', 'declined', 2000, 5000], ['0003', 'confirmed', 30000, 40000], ['0004', 'declined', 30000, 40000]];
  const runs = await Promise.all(cases.map(async ([fin, want, lo, hi]) => {
    const t = Date.now();
    const r = await p.req('POST', `/api/me/events/${ev.id}/purchases`, { cardNumber: `400000000000${fin}` });
    const id = r.json?.ticketId; let st = r.json?.status;
    while (Date.now() - t < hi + 8000 && (st === 'pending')) { await sleep(200); st = (await p.req('GET', `/api/me/tickets/${id}`)).json?.status; }
    const ms = Date.now() - t;
    const out = { final: fin, purchase: r.status, expected: want, observed: st, ms, window: `${lo}-${hi}ms (+ latência de observação)`, pass: st === want && ms >= lo && ms <= hi + 1000 };
    rec('gateway', out); return out;
  }));
  const bad = await p.req('POST', `/api/me/events/${ev.id}/purchases`, { cardNumber: '400000001' });
  rec('gateway-invalid-card', { status: bad.status, body: bad.json });
  return { eventId: ev.id, runs };
}

const fn = { seed, smoke, gateway }[mode];
if (!fn) { console.error('modo inválido'); process.exit(2); }
const result = await fn();
writeFileSync(OUT, JSON.stringify({ mode, BASE, result, log }, null, 2));
