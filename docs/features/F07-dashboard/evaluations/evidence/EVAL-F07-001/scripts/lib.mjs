// Helpers do avaliador EVAL-F07-001 (escritos nesta sessão; não reutilizam scripts do implementador).
import { execFileSync } from 'node:child_process';
import fs from 'node:fs';
export const BASE = process.env.BASE || 'http://127.0.0.1:8097';
export const KEY = 'catraca-local-partner-key-2026';
export const PW = 'catraca-local-123';
export const REPO = process.env.REPO || '/home/user/eval-f07';
export const now = () => new Date().toISOString();
export const sleep = (ms) => new Promise(r => setTimeout(r, ms));
let LOG = null;
export function logTo(file) { LOG = file; fs.writeFileSync(file, ''); }
export function log(...a) { const l = `[${now()}] ` + a.map(x => typeof x === 'string' ? x : JSON.stringify(x)).join(' '); console.log(l); if (LOG) fs.appendFileSync(LOG, l + '\n'); }

export class Session {
  constructor(label) { this.label = label; this.jar = {}; }
  cookieHeader() { return Object.entries(this.jar).map(([k, v]) => `${k}=${v}`).join('; '); }
  absorb(res) { for (const c of res.headers.getSetCookie?.() || []) { const [kv] = c.split(';'); const i = kv.indexOf('='); const k = kv.slice(0, i), v = kv.slice(i + 1); if (v === '' ) delete this.jar[k]; else this.jar[k] = v; } }
  async call(method, path, body, extra = {}) {
    const h = { 'Content-Type': 'application/json', ...extra };
    if (Object.keys(this.jar).length) h.Cookie = this.cookieHeader();
    if (this.jar['XSRF-TOKEN']) h['X-XSRF-TOKEN'] = this.jar['XSRF-TOKEN'];
    const at = now();
    const res = await fetch(BASE + path, { method, headers: h, body: body === undefined ? undefined : JSON.stringify(body), redirect: 'manual' });
    this.absorb(res);
    const text = await res.text(); let json = null; try { json = JSON.parse(text); } catch {}
    return { status: res.status, body: json ?? text, at, cacheControl: res.headers.get('cache-control') };
  }
  async login(email, pw = PW) { await this.call('GET', '/api/auth/me'); const r = await this.call('POST', '/api/auth/login', { email, password: pw }); if (r.status !== 200) throw new Error('login ' + email + ' ' + r.status); this.email = email; return r; }
  async register(name, email, pw = PW) { await this.call('GET', '/api/auth/me'); const r = await this.call('POST', '/api/auth/register', { name, email, password: pw }); if (r.status !== 201) throw new Error('register ' + r.status + JSON.stringify(r.body)); this.email = email; return r; }
}
export async function orgA() { const s = new Session('orgA'); await s.login('organizador.a@catraca.test'); return s; }
export async function orgB() { const s = new Session('orgB'); await s.login('organizador.b@catraca.test'); return s; }
export async function seedPart() { const s = new Session('part'); await s.login('participante@catraca.test'); return s; }
let pc = 0;
export async function newPart(tag) { const s = new Session('p'); const e = `p${Date.now()}${pc++}-${tag}@eval-f07-001.test`.toLowerCase(); await s.register('Part ' + tag, e); return s; }
export async function newEvent(org, name, capacity, priceCents, publish = true) {
  const startsAt = new Date(Date.now() + 30 * 864e5).toISOString();
  const r = await org.call('POST', '/api/organizer/events', { name, startsAt, venue: 'Local de teste EVAL-F07-001', capacity, priceCents });
  if (r.status !== 201) throw new Error('create ' + r.status + JSON.stringify(r.body));
  if (publish) { const p = await org.call('POST', `/api/organizer/events/${r.body.id}/publish`); if (p.status !== 200) throw new Error('publish ' + p.status); }
  return r.body.id;
}
export async function getEvent(org, id) { return (await org.call('GET', `/api/organizer/events/${id}`)).body; }
export async function updateEvent(org, id, changes) {
  const e = await getEvent(org, id);
  return org.call('PUT', `/api/organizer/events/${id}`, { name: e.name, startsAt: e.startsAt, venue: e.venue, capacity: e.capacity, priceCents: e.priceCents, ...changes });
}
export async function dash(org, id) { const r = await org.call('GET', `/api/organizer/events/${id}/dashboard`); return r; }
export const fmt = (d) => `${d.confirmed}/${d.pending}/${d.checkIns}/${d.availableSeats}/${d.revenueCents}/${d.refunded}`;
export async function apiBuy(ev, card, email = `buyer${Date.now()}${pc++}@example.com`) {
  const at = now();
  const res = await fetch(`${BASE}/api/partner/events/${ev}/purchases`, { method: 'POST', headers: { 'X-Api-Key': KEY, 'Content-Type': 'application/json' }, body: JSON.stringify({ buyerEmail: email, cardNumber: '400000000000' + card }) });
  const t = await res.text(); let j; try { j = JSON.parse(t); } catch { j = t; }
  return { status: res.status, body: j, at };
}
export async function webBuy(part, ev, card) { return part.call('POST', `/api/me/events/${ev}/purchases`, { cardNumber: '400000000000' + card }); }
export async function partnerTicket(id) { const r = await fetch(`${BASE}/api/partner/tickets/${id}`, { headers: { 'X-Api-Key': KEY } }); return { status: r.status, body: await r.json().catch(() => null), at: now() }; }
export async function partnerEvents() { const r = await fetch(`${BASE}/api/partner/events`, { headers: { 'X-Api-Key': KEY } }); return r.json(); }
export async function publicEvent(id) { const r = await fetch(`${BASE}/api/public/events/${id}`); return { status: r.status, body: await r.json().catch(() => null) }; }
export async function checkin(org, ev, code) { return org.call('POST', `/api/organizer/events/${ev}/check-ins`, { code }); }
export async function cancel(org, ev) { return org.call('POST', `/api/organizer/events/${ev}/cancel`); }
export function sql(q) { return execFileSync('bash', [`${REPO}/scripts/db-sql.sh`, q], { cwd: REPO, encoding: 'utf8' }); }
export async function waitStatus(id, want, timeoutMs = 10000) { const t0 = Date.now(); while (Date.now() - t0 < timeoutMs) { const r = await partnerTicket(id); if (r.body?.status === want) return { ok: true, ms: Date.now() - t0, at: r.at }; await sleep(250); } return { ok: false, ms: Date.now() - t0 }; }
// Oráculo independente: recalcula os seis números a partir das linhas de tickets/events no banco.
export function oracle(ev) {
  const out = sql(`select e.status||'|'||e.capacity||'|'||coalesce((select string_agg(t.status||':'||t.checked_in||':'||t.price_cents, ',' order by t.created_at) from tickets t where t.event_id=e.id),'') from events e where e.id='${ev}'`);
  const line = out.split('\n').map(s => s.trim()).find(s => s.includes('|'));
  const [st, cap, rows] = line.split('|');
  const ts = rows ? rows.split(',').map(r => { const [s, c, p] = r.split(':'); return { s, c: c === 't' || c === 'true', p: +p }; }) : [];
  const confirmed = ts.filter(t => t.s === 'confirmed').length, pending = ts.filter(t => t.s === 'pending').length;
  const exp = { confirmed, pending, checkIns: ts.filter(t => t.s === 'confirmed' && t.c).length,
    availableSeats: st === 'cancelled' ? 0 : (+cap - confirmed - pending),
    revenueCents: ts.filter(t => t.s === 'confirmed').reduce((a, t) => a + t.p, 0), refunded: ts.filter(t => t.s === 'refunded').length };
  return { eventStatus: st, capacity: +cap, tickets: ts, expected: exp };
}
export function same(a, b) { return ['confirmed','pending','checkIns','availableSeats','revenueCents','refunded'].every(k => a[k] === b[k]); }
