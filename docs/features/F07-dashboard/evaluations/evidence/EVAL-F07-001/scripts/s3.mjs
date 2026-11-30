// Fluxo oficial do brief: E1 (passos 2–11), E3 (12–14). Interface pelo Playwright, números pela API, banco e página.
import * as L from './lib.mjs';
import { browserCtx, readPanel, closeBrowser } from './ui.mjs';
import fs from 'node:fs';
const EV = '/home/user/evalwork/ev';
L.logTo(`${EV}/s3.log`);
const A = await L.orgA(), B = await L.orgB();
const ctxA = await browserCtx('organizador.a@catraca.test');
const R = {};
async function both(tag, ev) {
  const d = await L.dash(A, ev); const o = L.oracle(ev); const pg = await ctxA.newPage(); const ui = await readPanel(pg, ev, `${EV}/${tag}.png`); await pg.close();
  L.log(tag, 'API', d.body); L.log(tag, 'ORACLE', o.expected, o.eventStatus, JSON.stringify(o.tickets)); L.log(tag, 'UI', ui);
  return { at: d.at, api: d.body, oracle: o.expected, eventStatus: o.eventStatus, ui, match: L.same(d.body, o.expected) };
}
const inList = async (id) => ({ partner: (await L.partnerEvents()).find(e => e.id === id) ?? null, public: (await (await fetch(`${L.BASE}/api/public/events`)).json()).find(e => e.id === id) ?? null });
async function uiCheckin(ev, code, tag) {
  const pg = await ctxA.newPage(); await pg.goto(`/organizer/events/${ev}`);
  await pg.getByTestId('checkin-code-input').fill(code); await pg.getByTestId('checkin-submit').click();
  await pg.getByTestId('checkin-message').waitFor({ timeout: 10000 }); await pg.waitForTimeout(300);
  const msg = (await pg.getByTestId('checkin-message').innerText()).trim(); await pg.screenshot({ path: `${EV}/${tag}.png`, fullPage: true }); await pg.close();
  L.log('checkin UI', code, msg); return msg;
}
// ---------- E1 ----------
const e1 = {};
const E1 = await L.newEvent(A, 'E1 EVAL-F07-001', 2, 10000, false); e1.id = E1;
e1.s2_draftVisible = await inList(E1);
await A.call('POST', `/api/organizer/events/${E1}/publish`);
e1.s4_published = await inList(E1);
// passo 5: participante novo pela interface, compra na vitrine (cartão 0001)
const pctx = await browserCtx(null); const pp = await pctx.newPage();
const pEmail = `e1-${Date.now()}@eval-f07-001.test`;
await pp.goto('/register'); await pp.getByTestId('register-name').fill('Participante E1'); await pp.getByTestId('register-email').fill(pEmail); await pp.getByTestId('register-password').fill(L.PW);
await pp.getByTestId('register-submit').click(); await pp.getByTestId('auth-identity').waitFor({ timeout: 10000 });
await pp.goto(`/events/${E1}`); await pp.getByTestId('card-number').fill('4000000000000001'); await pp.getByTestId('buy-button').click();
await pp.getByTestId('purchase-code').waitFor({ timeout: 10000 }); const C1 = (await pp.getByTestId('purchase-code').innerText()).trim(); const tC1 = Date.now();
await pp.screenshot({ path: `${EV}/E1-s5-web-purchase.png`, fullPage: true });
const C1id = L.sql(`select id from tickets where code='${C1}'`).split('\n').map(s => s.trim()).find(s => /^[0-9a-f-]{36}$/.test(s));
e1.C1 = C1; e1.C1wait = await L.waitStatus(C1id, 'confirmed', 10000); e1.C1wait.sincePurchaseMs = Date.now() - tC1;
await pp.goto('/me/tickets'); await pp.waitForTimeout(800); await pp.screenshot({ path: `${EV}/E1-s5-my-tickets.png`, fullPage: true });
// passo 6: API 0004
const T2 = await L.apiBuy(E1, '0004', 't2@example.com'); e1.T2 = T2; const tT2 = Date.parse(T2.at);
e1.s6_list = await inList(E1);
e1.s6_dash = await both('E1-s6-pending-T2', E1);
// passo 7
const s7 = await L.apiBuy(E1, '0001'); e1.s7 = { status: s7.status, body: s7.body, sinceT2ms: Date.parse(s7.at) - tT2 };
await pp.goto(`/events/${E1}`); await pp.waitForTimeout(800); e1.s7_soldOutUi = await pp.getByText('Ingressos esgotados').count(); await pp.screenshot({ path: `${EV}/E1-s7-sold-out.png`, fullPage: true });
// passo 8
await L.sleep(Math.max(0, 45500 - (Date.now() - tT2)));
e1.s8_T2 = await L.partnerTicket(T2.body.ticketId); e1.s8_list = await inList(E1); e1.s8_dash = await both('E1-s8-after-decline', E1);
const T3 = await L.apiBuy(E1, '0001'); e1.T3 = { ...T3, wait: await L.waitStatus(T3.body.ticketId, 'confirmed', 5000) };
// passo 9
const r1 = await L.updateEvent(A, E1, { capacity: 1 }); e1.s9_reduce = { status: r1.status, body: r1.body };
const r2 = await L.updateEvent(A, E1, { capacity: 3, priceCents: 15000 }); e1.s9_update = { status: r2.status, capacity: r2.body?.capacity, priceCents: r2.body?.priceCents };
const T4 = await L.apiBuy(E1, '0001'); e1.T4 = { ...T4, wait: await L.waitStatus(T4.body.ticketId, 'confirmed', 10000) };
e1.s9_dash = await both('E1-s9-dashboard', E1);
e1.s9_prices = L.sql(`select code, channel, price_cents, status, checked_in from tickets where event_id='${E1}' order by created_at`);
// passo 10 (interface de check-in)
e1.s10 = { C1: await uiCheckin(E1, C1, 'E1-s10-C1'), C1again: await uiCheckin(E1, C1, 'E1-s10-C1-again'), C2: await uiCheckin(E1, T2.body.code, 'E1-s10-C2'), Z: await uiCheckin(E1, 'ZZZZZZZZ', 'E1-s10-ZZZ') };
e1.s10_dash = await both('E1-s10-dashboard', E1);
// passo 11 (autorização pela interface)
const urlE1 = `/organizer/events/${E1}`;
const view = async (email, tag) => { const c = await browserCtx(email); const pg = await c.newPage(); await pg.goto(urlE1); await pg.waitForTimeout(2500); const t = await pg.locator('body').innerText(); await pg.screenshot({ path: `${EV}/E1-s11-${tag}.png`, fullPage: true }); return { url: pg.url(), showsName: t.includes('E1 EVAL-F07-001'), metrics: await pg.getByTestId('dashboard-metrics').count(), checkinBox: await pg.getByTestId('checkin-code-input').count(), excerpt: t.slice(0, 200) }; };
e1.s11 = { B_list: (await B.call('GET', '/api/organizer/events')).body.some(e => e.id === E1), B_view: await view('organizador.b@catraca.test', 'orgB'), part_view: await view('participante@catraca.test', 'participant'), anon_view: await view(null, 'anon'),
  B_dash: (await L.dash(B, E1)).status };
const E2 = await L.newEvent(B, 'E2 EVAL-F07-001', 1, 2000); const C3 = await L.apiBuy(E2, '0001');
e1.s11.C3_on_E1 = await uiCheckin(E1, C3.body.code, 'E1-s11-C3');
e1.s11_dash = await both('E1-s11-dashboard', E1);
R.E1 = e1; L.log('E1 done');
// ---------- E3 ----------
const e3 = {};
const E3 = await L.newEvent(A, 'E3 EVAL-F07-001', 5, 5000); e3.id = E3;
const pg3 = await ctxA.newPage(); await pg3.goto(`/organizer/events/${E3}`); await pg3.getByTestId('management-action-cancel').waitFor();
const T5 = await L.apiBuy(E3, '0003'); const T6 = await L.apiBuy(E3, '0001'); const tT5 = Date.parse(T5.at); e3.T5 = T5; e3.T6 = T6;
e3.T6wait = await L.waitStatus(T6.body.ticketId, 'confirmed', 10000);
e3.preCancel = await both('E3-before-cancel', E3);
await pg3.getByTestId('management-action-cancel').click(); await pg3.getByTestId('cancel-confirm').click();
const tCancel = Date.now(); e3.cancelSinceT5ms = tCancel - tT5;
await pg3.getByTestId('management-status').filter({ hasText: 'Cancelado' }).waitFor({ timeout: 10000 }); await pg3.screenshot({ path: `${EV}/E3-after-cancel-ui.png`, fullPage: true });
e3.editable = await pg3.getByTestId('event-form').count();
e3.afterCancel = { list: await inList(E3), buy: await L.apiBuy(E3, '0001') };
e3.T5w = await L.waitStatus(T5.body.ticketId, 'cancelled', 10000); e3.T6w = await L.waitStatus(T6.body.ticketId, 'refunded', 10000); e3.convergedMsAfterCancel = Date.now() - tCancel;
e3.dashAfterCancel = await both('E3-after-cancel', E3);
await L.sleep(Math.max(0, 45500 - (Date.now() - tT5)));
e3.T5at45 = await L.partnerTicket(T5.body.ticketId); e3.sinceT5ms = Date.now() - tT5;
e3.T5job = L.sql(`select state, simulated_outcome, processed_at, result_note from payment_jobs where ticket_id='${T5.body.ticketId}'`);
e3.C6 = await uiCheckin(E3, T6.body.code, 'E3-C6').catch(async () => { const pg = await ctxA.newPage(); await pg.goto(`/organizer/events/${E3}`); await pg.waitForTimeout(1000); const t = await pg.getByTestId('checkin-event-cancelled').innerText().catch(() => null); await pg.screenshot({ path: `${EV}/E3-C6.png`, fullPage: true }); await pg.close(); return 'UI(no field): ' + t; });
e3.C6api = (await L.checkin(A, E3, T6.body.code)).body;
e3.dashFinal = await both('E3-final', E3);
e3.eventRow = L.sql(`select status, cancelled_at is not null as has_cancelled_at from events where id='${E3}'`);
R.E3 = e3;
fs.writeFileSync(`${EV}/s3-results.json`, JSON.stringify(R, null, 2));
await closeBrowser();
