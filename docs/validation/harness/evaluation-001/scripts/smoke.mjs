// Passo 21 — verificações HTTP do avaliador (fora do clone avaliado). Uso:
//   node smoke.mjs <seed|smoke|smoke-single> <baseUrl> <outFile.json>
// Credenciais: as documentadas no README §5 (valores simulados locais). Não são impressas.
import { writeFileSync } from 'node:fs';

const [mode, BASE = 'http://localhost:8080', OUT = 'out.json'] = process.argv.slice(2);
const PASSWORD = 'catraca-local-123';
const KEY = 'catraca-local-partner-key-2026';
const ACCOUNTS = {
  orgA: 'organizador.a@catraca.test',
  orgB: 'organizador.b@catraca.test',
  participant: 'participante@catraca.test',
};
const log = [];
const t0 = Date.now();
const rec = (step, data) => { const e = { t: new Date().toISOString(), step, ...data }; log.push(e); console.log(JSON.stringify(e)); };
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

class Session {
  constructor(name) { this.name = name; this.cookies = {}; }
  absorb(res) {
    for (const c of res.headers.getSetCookie?.() ?? []) {
      const [pair] = c.split(';'); const i = pair.indexOf('=');
      this.cookies[pair.slice(0, i)] = pair.slice(i + 1);
    }
  }
  async req(method, path, body) {
    const headers = { Accept: 'application/json' };
    const ck = Object.entries(this.cookies).filter(([, v]) => v).map(([k, v]) => `${k}=${v}`).join('; ');
    if (ck) headers.Cookie = ck;
    if (this.cookies['XSRF-TOKEN']) headers['X-XSRF-TOKEN'] = decodeURIComponent(this.cookies['XSRF-TOKEN']);
    if (body !== undefined) headers['Content-Type'] = 'application/json';
    const res = await fetch(BASE + path, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) });
    this.absorb(res);
    const text = await res.text(); let json; try { json = JSON.parse(text); } catch { json = text.slice(0, 200); }
    return { status: res.status, json };
  }
  async login(email) {
    await this.req('GET', '/api/auth/me'); // obtém o cookie XSRF-TOKEN
    if (!this.cookies['XSRF-TOKEN']) await this.req('GET', '/api/public/events');
    const r = await this.req('POST', '/api/auth/login', { email, password: PASSWORD });
    const me = await this.req('GET', '/api/auth/me');
    return { login: r.status, me: me.status, role: me.json?.role, email: me.json?.email };
  }
}
async function partner(method, path, body, key = KEY) {
  const headers = { Accept: 'application/json' };
  if (key) headers['X-Api-Key'] = key;
  if (body) headers['Content-Type'] = 'application/json';
  const res = await fetch(BASE + path, { method, headers, body: body ? JSON.stringify(body) : undefined });
  const text = await res.text(); let json; try { json = JSON.parse(text); } catch { json = text.slice(0, 200); }
  return { status: res.status, json };
}
async function waitStatus(fn, target, limitMs) {
  const start = Date.now(); let last;
  while (Date.now() - start < limitMs) { last = await fn(); if (last === target) return { ok: true, ms: Date.now() - start }; await sleep(250); }
  return { ok: false, ms: Date.now() - start, last };
}

async function seedCheck() {
  const out = {};
  for (const [k, email] of Object.entries(ACCOUNTS)) {
    const s = new Session(k); out[k] = await s.login(email); rec('login', { account: k, ...out[k] });
  }
  const wrong = new Session('wrong');
  await wrong.req('GET', '/api/auth/me');
  const w = await wrong.req('POST', '/api/auth/login', { email: ACCOUNTS.orgA, password: 'senha-errada-xyz' });
  rec('login-wrong-password', { status: w.status });
  const p = await partner('GET', '/api/partner/events'); rec('partner-events-with-key', { status: p.status, count: Array.isArray(p.json) ? p.json.length : null });
  const n = await partner('GET', '/api/partner/events', undefined, null); rec('partner-events-no-key', { status: n.status, body: n.json });
  const i = await partner('GET', '/api/partner/events', undefined, 'chave-invalida'); rec('partner-events-bad-key', { status: i.status, body: i.json });
  const h = await fetch(BASE + '/api/health'); rec('health', { status: h.status, body: await h.text() });
  const web = await fetch(BASE + '/'); const html = await web.text();
  rec('web-root', { status: web.status, contentType: web.headers.get('content-type'), hasRoot: html.includes('id="root"') });
  const pub = await fetch(BASE + '/api/public/events'); rec('public-events', { status: pub.status });
  return out;
}

async function smoke(single) {
  const a = new Session('orgA'); const b = new Session('orgB'); const p = new Session('participant');
  rec('login', { account: 'orgA', ...(await a.login(ACCOUNTS.orgA)) });
  rec('login', { account: 'orgB', ...(await b.login(ACCOUNTS.orgB)) });
  rec('login', { account: 'participant', ...(await p.login(ACCOUNTS.participant)) });
  const startsAt = new Date(Date.now() + 30 * 86400e3).toISOString().replace(/\.\d+Z$/, 'Z');
  const name = `P21 smoke ${new Date().toISOString()}`;
  const c = await a.req('POST', '/api/organizer/events', { name, startsAt, venue: 'Bar do Teste', capacity: 2, priceCents: 10000 });
  rec('create-event', { status: c.status, id: c.json?.id, eventStatus: c.json?.status, capacity: c.json?.capacity, priceCents: c.json?.priceCents });
  const id = c.json?.id;
  const pubR = await a.req('POST', `/api/organizer/events/${id}/publish`); rec('publish', { status: pubR.status, eventStatus: pubR.json?.status });
  const vit = await fetch(BASE + '/api/public/events').then((r) => r.json());
  const inVit = vit.find?.((e) => e.id === id); rec('storefront-has-event', { found: !!inVit, availableSeats: inVit?.availableSeats, priceCents: inVit?.priceCents });
  const pe = await partner('GET', '/api/partner/events'); const inApi = pe.json.find?.((e) => e.id === id);
  rec('partner-has-event', { status: pe.status, found: !!inApi, availableSeats: inApi?.availableSeats });
  const bView = await b.req('GET', `/api/organizer/events/${id}`); rec('orgB-reads-orgA-event', { status: bView.status });
  const bDash = await b.req('GET', `/api/organizer/events/${id}/dashboard`); rec('orgB-reads-orgA-dashboard', { status: bDash.status });
  const bList = await b.req('GET', '/api/organizer/events'); rec('orgB-list-excludes-orgA-event', { status: bList.status, containsOrgAEvent: Array.isArray(bList.json) ? bList.json.some((e) => e.id === id) : null });
  // compra na vitrine, cartão 0001
  const tBuy = Date.now();
  const buy = await p.req('POST', `/api/me/events/${id}/purchases`, { cardNumber: '4000000000000001' });
  rec('storefront-purchase', { status: buy.status, ticketStatus: buy.json?.status, hasCode: !!buy.json?.code, priceCents: buy.json?.priceCents });
  const tid = buy.json?.ticketId;
  const w1 = await waitStatus(async () => (await p.req('GET', `/api/me/tickets/${tid}`)).json?.status, 'confirmed', 15000);
  rec('storefront-confirmation', { ...w1, sincePurchaseMs: Date.now() - tBuy });
  const mine = await p.req('GET', '/api/me/tickets'); const row = mine.json.find?.((t) => t.ticketId === tid);
  rec('my-tickets', { status: mine.status, ticketStatus: row?.status, hasCode: !!row?.code, eventName: row?.eventName === name });
  if (single) { writeFileSync(OUT, JSON.stringify({ mode, BASE, eventId: id, log }, null, 2)); return; }
  // compra pela API
  const tP = Date.now();
  const pb = await partner('POST', `/api/partner/events/${id}/purchases`, { buyerEmail: 'ana@example.com', cardNumber: '4000000000000001' });
  rec('partner-purchase', { status: pb.status, ticketStatus: pb.json?.status, hasCode: !!pb.json?.code });
  const ptid = pb.json?.ticketId;
  const w2 = await waitStatus(async () => (await partner('GET', `/api/partner/tickets/${ptid}`)).json?.status, 'confirmed', 15000);
  rec('partner-confirmation', { ...w2, sincePurchaseMs: Date.now() - tP });
  const pt = await partner('GET', `/api/partner/tickets/${ptid}`); rec('partner-ticket', { status: pt.status, body: { ...pt.json, code: pt.json?.code ? '<presente>' : null } });
  const d = await a.req('GET', `/api/organizer/events/${id}/dashboard`); rec('dashboard', { status: d.status, ...d.json });
  const third = await partner('POST', `/api/partner/events/${id}/purchases`, { buyerEmail: 'bia@example.com', cardNumber: '4000000000000001' });
  rec('partner-purchase-sold-out', { status: third.status, body: third.json });
  writeFileSync(OUT, JSON.stringify({ mode, BASE, eventId: id, partnerTicketId: ptid, ticketId: tid, log }, null, 2));
}

try {
  if (mode === 'seed') { await seedCheck(); writeFileSync(OUT, JSON.stringify({ mode, BASE, log }, null, 2)); }
  else await smoke(mode === 'smoke-single');
  rec('done', { elapsedMs: Date.now() - t0 });
} catch (e) { rec('error', { message: String(e) }); writeFileSync(OUT, JSON.stringify({ mode, BASE, log }, null, 2)); process.exit(1); }
