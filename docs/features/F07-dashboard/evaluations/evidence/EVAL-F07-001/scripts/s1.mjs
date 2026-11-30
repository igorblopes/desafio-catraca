// Itens com fixture e itens rápidos: CT-F07-001, 002, 004, 005, 006 + etapas 6.4, 6.22, 6.23(parte fixture)
import * as L from './lib.mjs';
import { browserCtx, readPanel, closeBrowser } from './ui.mjs';
import fs from 'node:fs';
const EV = '/home/user/evalwork/ev';
L.logTo(`${EV}/s1.log`);
const A = await L.orgA(), B = await L.orgB(), P = await L.seedPart(), V = new L.Session('anon');
const uiA = await (await browserCtx('organizador.a@catraca.test')).newPage();
const fixRow = (ev, status, price, checked) => `(gen_random_uuid(), 'F7' || upper(substr(md5(random()::text),1,6)), '${ev}', (select id from users where email='participante@catraca.test'), null, 'storefront', ${price}, null, '${status}', ${checked}, ${checked ? 'now()' : 'null'}, now(), now())`;
const ins = (rows) => `INSERT INTO tickets (id, code, event_id, participant_id, partner_id, channel, price_cents, buyer_email, status, checked_in, checked_in_at, created_at, status_changed_at) VALUES ${rows.join(', ')}`;
const res = {};
async function both(tag, ev, org = A, page = uiA) {
  const d = await L.dash(org, ev); const o = L.oracle(ev); const ui = await readPanel(page, ev, `${EV}/${tag}.png`);
  L.log(tag, 'API', d.status, d.body, 'cache-control=' + d.cacheControl); L.log(tag, 'ORACLE', o.expected, 'eventStatus=' + o.eventStatus, 'tickets=' + JSON.stringify(o.tickets)); L.log(tag, 'UI', ui);
  return { d: d.body, o: o.expected, ui, match: L.same(d.body, o.expected) };
}
// 6.4 evento sem ingressos, lotação 5
const e0 = await L.newEvent(A, 'Vazio EVAL-F07-001-6.4', 5, 10000);
res['6.4'] = await both('step-6.4-empty', e0);
// CT-F07-001: seis rótulos na própria página
res['CT-001'] = { labels: res['6.4'].ui.labels, url: res['6.4'].ui.url };
// CT-F07-002 (a)
const ea = await L.newEvent(A, 'Fixture A EVAL-F07-001-CT-002', 10, 10000);
const sqlA = ins([fixRow(ea,'pending',10000,false), fixRow(ea,'pending',10000,false), fixRow(ea,'confirmed',10000,true), fixRow(ea,'confirmed',10000,false), fixRow(ea,'confirmed',15000,false),
  fixRow(ea,'declined',10000,false), fixRow(ea,'declined',10000,false), fixRow(ea,'declined',10000,false), fixRow(ea,'declined',10000,false), fixRow(ea,'cancelled',10000,false), fixRow(ea,'refunded',10000,true)]);
fs.appendFileSync(`${EV}/fixtures.sql`, `-- CT-F07-002(a) evento ${ea}\n${sqlA};\n`); L.log('CT-002a SQL', L.sql(sqlA).trim());
res['CT-002a'] = await both('CT-F07-002a', ea);
// (b)
const eb = await L.newEvent(A, 'Fixture B EVAL-F07-001-CT-002', 10, 10000);
const sqlB = ins([fixRow(eb,'pending',10000,false), fixRow(eb,'declined',10000,false), fixRow(eb,'cancelled',10000,false), fixRow(eb,'refunded',10000,false)]);
fs.appendFileSync(`${EV}/fixtures.sql`, `-- CT-F07-002(b) evento ${eb}\n${sqlB};\n`); L.log('CT-002b SQL', L.sql(sqlB).trim());
res['CT-002b'] = await both('CT-F07-002b', eb);
// CT-F07-004: lotação 5 sem ingressos marcado cancelled por fixture
const ec = await L.newEvent(A, 'Fixture cancelado EVAL-F07-001-CT-004', 5, 10000);
const sqlC = `UPDATE events SET status = 'cancelled', cancelled_at = now() WHERE id = '${ec}'`;
fs.appendFileSync(`${EV}/fixtures.sql`, `-- CT-F07-004\n${sqlC};\n`); L.log('CT-004 SQL', L.sql(sqlC).trim());
res['CT-004'] = await both('CT-F07-004', ec);
// CT-F07-005: 2 x 10000 + 1 x 15000
const ed = await L.newEvent(A, 'Fixture receita EVAL-F07-001-CT-005', 10, 10000);
const sqlD = ins([fixRow(ed,'confirmed',10000,false), fixRow(ed,'confirmed',10000,false), fixRow(ed,'confirmed',15000,false)]);
fs.appendFileSync(`${EV}/fixtures.sql`, `-- CT-F07-005 evento ${ed}\n${sqlD};\n`); L.log('CT-005 SQL', L.sql(sqlD).trim());
res['CT-005'] = await both('CT-F07-005', ed);
// complementar: precisão monetária por fixture 1999 + 3547
const em = await L.newEvent(A, 'Fixture centavos EVAL-F07-001-6.10', 10, 1999);
const sqlM = ins([fixRow(em,'confirmed',1999,false), fixRow(em,'confirmed',3547,false)]);
fs.appendFileSync(`${EV}/fixtures.sql`, `-- 6.10 complementar evento ${em}\n${sqlM};\n`); L.sql(sqlM);
res['6.10-fixture'] = await both('step-6.10-fixture', em);
// complementar: ocupação acima da lotação (estado proibido por R03/R07) — só para observar o max(0, …)
const eo = await L.newEvent(A, 'Fixture overflow EVAL-F07-001-ADR010', 1, 1000);
const sqlO = ins([fixRow(eo,'confirmed',1000,false), fixRow(eo,'confirmed',1000,false)]);
fs.appendFileSync(`${EV}/fixtures.sql`, `-- complementar ADR-010 max(0) evento ${eo}\n${sqlO};\n`); L.sql(sqlO);
res['ADR010-overflow'] = await both('compl-adr010-overflow', eo);
// CT-F07-006 + 6.22 autorização
const url = `/organizer/events/${ea}`;
const az = {};
az.B_list = (await B.call('GET', '/api/organizer/events')).body.some?.(e => e.id === ea);
az.B_api = await L.dash(B, ea); az.P_api = await L.dash(P, ea); az.V_api = await L.dash(V, ea);
az.key_api = await (async () => { const r = await fetch(`${L.BASE}/api/organizer/events/${ea}/dashboard`, { headers: { 'X-Api-Key': L.KEY } }); return { status: r.status, body: await r.text() }; })();
az.B_event = await B.call('GET', `/api/organizer/events/${ea}`);
az.malformed = await L.dash(A, 'not-a-uuid'); az.unknown = await L.dash(A, '00000000-0000-0000-0000-000000000000');
for (const [who, email] of [['B', 'organizador.b@catraca.test'], ['P', 'participante@catraca.test'], ['V', null]]) {
  const pg = await (await browserCtx(email)).newPage();
  await pg.goto(url); await pg.waitForTimeout(2500);
  const text = await pg.locator('body').innerText();
  await pg.screenshot({ path: `${EV}/CT-F07-006-${who}.png`, fullPage: true });
  az['ui_' + who] = { url: pg.url(), hasEventName: text.includes('Fixture A EVAL-F07-001'), hasMetrics: await pg.getByTestId('dashboard-metrics').count(), excerpt: text.slice(0, 300) };
}
L.log('AUTHZ', az); res.authz = az;
fs.writeFileSync(`${EV}/s1-results.json`, JSON.stringify({ events: { e0, ea, eb, ec, ed, em, eo }, res }, null, 2));
await closeBrowser();
