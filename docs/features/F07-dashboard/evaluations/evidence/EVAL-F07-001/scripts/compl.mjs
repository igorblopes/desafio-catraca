// Complementares: screenshots E4/E5; leituras do painel durante cancelamento com check-ins (6.21).
import * as L from './lib.mjs'; import { browserCtx, readPanel, closeBrowser } from './ui.mjs'; import fs from 'node:fs';
const EV = '/home/user/evalwork/ev'; L.logTo(`${EV}/compl.log`);
const A = await L.orgA(); const ctx = await browserCtx('organizador.a@catraca.test'); const pg = await ctx.newPage();
const out = {};
for (const R of ['E4', 'E5']) { const ev = fs.readFileSync(`${EV}/conc-${R}/event-id.txt`, 'utf8').trim(); out[R] = await readPanel(pg, ev, `${EV}/conc-${R}/panel.png`); L.log(R, out[R]); }
const ev = await L.newEvent(A, 'Leitura x cancelamento EVAL-F07-001-6.21', 5, 10000);
const bs = []; for (let i = 0; i < 4; i++) bs.push(await L.apiBuy(ev, '0001'));
for (const b of bs) await L.waitStatus(b.body.ticketId, 'confirmed', 10000);
await L.checkin(A, ev, bs[0].body.code); await L.checkin(A, ev, bs[1].body.code);
const samples = []; let stop = false;
const reader = (async () => { while (!stop) { const d = await L.dash(A, ev); samples.push({ at: d.at, ...d.body }); } })();
await L.sleep(300); const c = await L.cancel(A, ev); await L.sleep(500); stop = true; await reader;
const distinct = [...new Set(samples.map(L.fmt))];
out.cancelReads = { ev, cancel: c.body, n: samples.length, distinct, allowed: ['4/0/2/1/40000/0', '0/0/0/0/0/4'] };
L.log('cancel reads', out.cancelReads);
fs.writeFileSync(`${EV}/compl-results.json`, JSON.stringify({ ...out, samples }, null, 1)); await closeBrowser();
