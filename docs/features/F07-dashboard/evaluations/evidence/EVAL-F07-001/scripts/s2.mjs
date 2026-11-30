// Itens com compras reais (tempos oficiais do gateway), executados em paralelo, cada um no seu evento novo.
import * as L from './lib.mjs';
import { browserCtx, readPanel, closeBrowser } from './ui.mjs';
import fs from 'node:fs';
const EV = '/home/user/evalwork/ev';
L.logTo(`${EV}/s2.log`);
const A = await L.orgA();
const ctxA = await browserCtx('organizador.a@catraca.test');
const R = {}; const events = {};
async function both(tag, ev, withUi = true) {
  const d = await L.dash(A, ev); const o = L.oracle(ev);
  let ui = null; if (withUi) { const pg = await ctxA.newPage(); ui = await readPanel(pg, ev, `${EV}/${tag}.png`); ui.at = L.now(); await pg.close(); }
  L.log(tag, 'API', d.at, d.body); L.log(tag, 'ORACLE', o.expected, 'event=' + o.eventStatus + ' cap=' + o.capacity, 'tickets=' + JSON.stringify(o.tickets)); if (ui) L.log(tag, 'UI', ui);
  return { at: d.at, api: d.body, oracle: o.expected, eventStatus: o.eventStatus, tickets: o.tickets, ui, match: L.same(d.body, o.expected) };
}
const buyWait = async (ev, card, want) => { const b = await L.apiBuy(ev, card); L.log('apiBuy', ev, card, b.status, b.body); const w = want ? await L.waitStatus(b.body.ticketId, want, 15000) : null; return { ...b, wait: w }; };
const webBuyWait = async (ev, card, want) => { const p = await L.newPart('web'); const b = await L.webBuy(p, ev, card); L.log('webBuy', ev, card, b.status, b.body); const w = want ? await L.waitStatus(b.body.ticketId, want, 15000) : null; return { ...b, wait: w, part: p }; };

const jobs = {
 async 'CT-003_6.12'() {
  const ev = events['CT-003'] = await L.newEvent(A, 'Check-in EVAL-F07-001-CT-003', 5, 10000);
  const t1 = await buyWait(ev, '0001', 'confirmed'); const t2 = await buyWait(ev, '0001', 'confirmed');
  const before = await both('CT-F07-003-before', ev);
  const c1 = await L.checkin(A, ev, t1.body.code); L.log('checkin', c1.status, c1.body);
  const after = await both('CT-F07-003-after', ev);
  const c2 = await L.checkin(A, ev, t1.body.code); L.log('checkin-repeat', c2.status, c2.body);
  const after2 = await both('step-6.12-after-repeat', ev);
  return { before, c1: c1.body, after, c2: c2.body, after2 };
 },
 async '6.13'() {
  const ev = events['6.13'] = await L.newEvent(A, 'Check-ins rejeitados EVAL-F07-001-6.13', 6, 10000);
  const other = await L.newEvent(A, 'Outro evento EVAL-F07-001-6.13', 3, 10000);
  const ok = await buyWait(ev, '0001', 'confirmed'); const dec = await buyWait(ev, '0002', 'declined'); const pend = await buyWait(ev, '0003');
  const oth = await buyWait(other, '0001', 'confirmed');
  const c0 = await L.checkin(A, ev, ok.body.code);
  const before = await both('step-6.13-before', ev, false);
  const tries = {};
  for (const [k, code] of [['inexistente', 'ZZZZZZZZ'], ['outro-evento', oth.body.code], ['pendente', pend.body.code], ['recusado', dec.body.code], ['ja-utilizado', ok.body.code]]) { const r = await L.checkin(A, ev, code); tries[k] = { status: r.status, body: r.body }; L.log('checkin', k, r.status, r.body); }
  const after = await both('step-6.13-after', ev);
  return { firstCheckin: c0.body, before, tries, after };
 },
 async 'CT-010_6.9'() {
  const ev = events['CT-010'] = await L.newEvent(A, 'Receita historica EVAL-F07-001-CT-010', 3, 10000);
  const b1 = await buyWait(ev, '0001', 'confirmed'); const b2 = await buyWait(ev, '0001', 'confirmed');
  const up = await L.updateEvent(A, ev, { priceCents: 15000 }); L.log('price->15000', up.status, up.body);
  const b3 = await buyWait(ev, '0001', 'confirmed');
  const first = await both('CT-F07-010-first', ev);
  const c1 = await L.checkin(A, ev, b1.body.code); const c2 = await L.checkin(A, ev, b1.body.code);
  L.log('checkins', c1.body, c2.body);
  const second = await both('CT-F07-010-after-checkins', ev);
  const prices = L.sql(`select code, channel, price_cents, status, checked_in from tickets where event_id='${ev}' order by created_at`); L.log('price_cents\n' + prices);
  const up2 = await L.updateEvent(A, ev, { priceCents: 20000 }); L.log('price->20000 (sem vendas)', up2.status);
  const third = await both('step-6.9-after-price-change', ev);
  return { first, c1: c1.body, c2: c2.body, second, prices, third };
 },
 async 'CT-011a_6.16'() {
  const ev = events['CT-011a'] = await L.newEvent(A, 'Cancelamento P04 EVAL-F07-001-CT-011a', 2, 10000);
  const b1 = await buyWait(ev, '0001', 'confirmed'); const b2 = await buyWait(ev, '0003');
  const pre = await both('CT-F07-011a-before-cancel', ev, false);
  const t0 = Date.now(); const c = await L.cancel(A, ev); L.log('cancel', c.status, c.body);
  const w1 = await L.waitStatus(b1.body.ticketId, 'refunded', 10000), w2 = await L.waitStatus(b2.body.ticketId, 'cancelled', 10000);
  const after = await both('CT-F07-011a-after-cancel', ev); after.convergenceMs = Date.now() - t0; after.w = { w1, w2 };
  const wait = 46000 - (Date.now() - Date.parse(b2.at)); if (wait > 0) await L.sleep(wait);
  const late = await both('step-6.16-after-late-approval', ev); late.sincePurchaseMs = Date.now() - Date.parse(b2.at);
  late.t = await L.partnerTicket(b2.body.ticketId);
  late.job = L.sql(`select state, simulated_outcome, processed_at, result_note from payment_jobs where ticket_id='${b2.body.ticketId}'`);
  return { pre, cancel: c.body, after, late };
 },
 async '6.16-decline'() {
  const ev = events['6.16d'] = await L.newEvent(A, 'Recusa tardia EVAL-F07-001-6.16', 3, 10000);
  const b = await buyWait(ev, '0004');
  const pre = await both('step-6.16d-pending', ev, false);
  const c = await L.cancel(A, ev);
  await L.waitStatus(b.body.ticketId, 'cancelled', 10000);
  const after = await both('step-6.16d-after-cancel', ev, false);
  const wait = 46000 - (Date.now() - Date.parse(b.at)); if (wait > 0) await L.sleep(wait);
  const late = await both('step-6.16d-after-late-decline', ev); late.t = await L.partnerTicket(b.body.ticketId);
  late.job = L.sql(`select state, simulated_outcome, processed_at, result_note from payment_jobs where ticket_id='${b.body.ticketId}'`);
  return { pre, cancel: c.body, after, late };
 },
 async 'CT-011b'() {
  const ev = events['CT-011b'] = await L.newEvent(A, 'Cancelamento PRD EVAL-F07-001-CT-011b', 4, 10000);
  await buyWait(ev, '0001', 'confirmed'); await buyWait(ev, '0001', 'confirmed');
  await L.updateEvent(A, ev, { priceCents: 15000 }); await buyWait(ev, '0001', 'confirmed'); await buyWait(ev, '0003');
  const pre = await both('CT-F07-011b-before-cancel', ev, false);
  const t0 = Date.now(); const c = await L.cancel(A, ev); L.log('cancel', c.status, c.body);
  let after; for (;;) { after = await both('CT-F07-011b-poll', ev, false); if (after.oracle.pending === 0 && after.oracle.confirmed === 0 || Date.now() - t0 > 10000) break; await L.sleep(500); }
  after = await both('CT-F07-011b-after-cancel', ev); after.convergenceMs = Date.now() - t0;
  return { pre, cancel: c.body, after };
 },
 async 'CT-012'() {
  const ev = events['CT-012'] = await L.newEvent(A, 'Estornado com check-in EVAL-F07-001-CT-012', 3, 10000);
  const b = await buyWait(ev, '0001', 'confirmed'); const c = await L.checkin(A, ev, b.body.code);
  const pre = await both('CT-F07-012-before-cancel', ev, false);
  const k = await L.cancel(A, ev); await L.waitStatus(b.body.ticketId, 'refunded', 10000);
  const after = await both('CT-F07-012-after-cancel', ev);
  after.row = L.sql(`select status, checked_in, checked_in_at is not null as has_at, price_cents from tickets where id='${b.body.ticketId}'`);
  return { checkin: c.body, pre, cancel: k.body, after };
 },
 async 'CT-013'() {
  const ev = events['CT-013'] = await L.newEvent(A, 'Lotacao editada EVAL-F07-001-CT-013', 5, 10000);
  await buyWait(ev, '0001', 'confirmed'); await buyWait(ev, '0001', 'confirmed');
  const pg = await ctxA.newPage(); await pg.goto(`/organizer/events/${ev}`);
  await pg.getByTestId('event-capacity').fill('8'); await pg.getByTestId('event-submit').click();
  await pg.waitForTimeout(1500); await pg.screenshot({ path: `${EV}/CT-F07-013-after-edit.png`, fullPage: true });
  const capUi = await pg.getByTestId('management-capacity').innerText(); await pg.close();
  const after = await both('CT-F07-013-panel', ev);
  return { capUi, after };
 },
 async 'CT-014'() {
  const ev = events['CT-014'] = await L.newEvent(A, 'Status reais EVAL-F07-001-CT-014', 5, 10000);
  const bs = await Promise.all(['0001', '0002', '0003'].map(c => L.apiBuy(ev, c))); const tBuy = Date.now(); L.log('buys', bs.map(b => [b.status, b.at]));
  const r0 = await both('CT-F07-014-immediate', ev, false); r0.sinceMs = Date.now() - tBuy;
  await L.sleep(Math.max(0, 5500 - (Date.now() - tBuy))); const r5 = await both('CT-F07-014-5s', ev, false); r5.sinceMs = Date.now() - tBuy;
  await L.sleep(Math.max(0, 41500 - (Date.now() - tBuy))); const r41 = await both('CT-F07-014-41s', ev); r41.sinceMs = Date.now() - tBuy;
  return { r0, r5, r41 };
 },
 async 'CT-015'() {
  const ev = events['CT-015'] = await L.newEvent(A, 'Mesmas vagas EVAL-F07-001-CT-015', 6, 10000);
  const b1 = await webBuyWait(ev, '0001'); const b2 = await buyWait(ev, '0003'); const b3 = await webBuyWait(ev, '0002');
  const read = async (tag) => { const pub = await L.publicEvent(ev); const par = (await L.partnerEvents()).find(e => e.id === ev); const d = await both(tag, ev, tag.endsWith('6s')); return { at: d.at, public: pub.body?.availableSeats, partner: par?.availableSeats, panel: d.api.availableSeats, oracle: d.oracle.availableSeats, d }; };
  const r0 = await read('CT-F07-015-immediate'); await L.sleep(6000); const r6 = await read('CT-F07-015-6s');
  return { r0, r6 };
 },
 async 'CT-016'() {
  const ev = events['CT-016'] = await L.newEvent(A, 'Dois canais EVAL-F07-001-CT-016', 5, 12500);
  const w = await webBuyWait(ev, '0001', 'confirmed'); const a = await buyWait(ev, '0001', 'confirmed');
  const after = await both('CT-F07-016', ev);
  after.rows = L.sql(`select channel, participant_id is not null as has_participant, partner_id is not null as has_partner, buyer_email is not null as has_email, price_cents, status from tickets where event_id='${ev}' order by created_at`);
  return { web: w.body, api: a.body, after };
 },
 async '6.5-6.7'() {
  const ev = events['6.5'] = await L.newEvent(A, 'Pendente/confirmacao/recusa EVAL-F07-001-6.5', 5, 10000);
  const r0 = await both('step-6.5-base', ev, false);
  const s = await L.apiBuy(ev, '0003'); const d = await L.apiBuy(ev, '0004'); const t = Date.parse(s.at);
  const r1 = await both('step-6.5-pending', ev); r1.sinceMs = Date.now() - t;
  const wS = await L.waitStatus(s.body.ticketId, 'confirmed', 45000); const wD = await L.waitStatus(d.body.ticketId, 'declined', 45000);
  const r2 = await both('step-6.6-6.7-resolved', ev); r2.sinceMs = Date.now() - t; r2.w = { wS, wD };
  return { r0, r1, r2 };
 },
 async '6.8'() {
  const ev = events['6.8'] = await L.newEvent(A, 'Canais com pendente EVAL-F07-001-6.8', 5, 8000);
  const w = await webBuyWait(ev, '0001', 'confirmed'); const a = await buyWait(ev, '0001', 'confirmed'); const p = await buyWait(ev, '0003');
  const r = await both('step-6.8', ev);
  r.rows = L.sql(`select channel, participant_id is not null as has_participant, buyer_email, price_cents, status from tickets where event_id='${ev}' order by created_at`);
  return r;
 },
 async '6.10-real'() {
  const ev = events['6.10'] = await L.newEvent(A, 'Centavos EVAL-F07-001-6.10', 5, 1999);
  await buyWait(ev, '0001', 'confirmed'); await L.updateEvent(A, ev, { priceCents: 3547 }); await buyWait(ev, '0001', 'confirmed');
  const r = await both('step-6.10-real', ev); r.rows = L.sql(`select price_cents, status from tickets where event_id='${ev}' order by created_at`); return r;
 },
 async '6.11'() {
  const ev = events['6.11'] = await L.newEvent(A, 'Lotacao 2 EVAL-F07-001-6.11', 2, 10000);
  await buyWait(ev, '0001', 'confirmed'); await buyWait(ev, '0001', 'confirmed');
  const pre = await both('step-6.11-before', ev, false);
  const down = await L.updateEvent(A, ev, { capacity: 1 }); L.log('cap->1', down.status, down.body);
  const up = await L.updateEvent(A, ev, { capacity: 3 }); L.log('cap->3', up.status, up.body?.capacity);
  const after = await both('step-6.11-after', ev);
  return { pre, down: { status: down.status, body: down.body }, up: up.status, after };
 },
 async '6.23'() {
  const x = events['6.23x'] = await L.newEvent(A, 'Isolamento X EVAL-F07-001-6.23', 4, 2000);
  const y = events['6.23y'] = await L.newEvent(A, 'Isolamento Y EVAL-F07-001-6.23', 6, 3000);
  const x1 = await buyWait(x, '0001', 'confirmed'); await buyWait(x, '0001', 'confirmed'); await buyWait(x, '0003'); await L.checkin(A, x, x1.body.code);
  const y1 = await buyWait(y, '0001', 'confirmed'); await buyWait(y, '0002', 'declined');
  const xb = await both('step-6.23-X-before', x, false), yb = await both('step-6.23-Y-before', y, false);
  await L.cancel(A, x); await L.sleep(10000);
  const xa = await both('step-6.23-X-after-cancel', x), ya = await both('step-6.23-Y-after-X-cancel', y);
  return { xb, yb, xa, ya };
 },
};
const which = process.argv.slice(2); const sel = which.length ? which : Object.keys(jobs);
await Promise.all(sel.map(async k => { try { R[k] = await jobs[k](); } catch (e) { R[k] = { error: String(e.stack || e) }; L.log('ERROR', k, String(e)); } }));
fs.writeFileSync(`${EV}/s2-results${which.length ? '-' + which.join('_') : ''}.json`, JSON.stringify({ events, R }, null, 2));
await closeBrowser();
