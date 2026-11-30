// CT-F07-009 + etapa 6.24: painel aberto; compra 0001 em outra sessão; 6 s; recarregar; navegar e voltar.
import * as L from './lib.mjs'; import { browserCtx, readPanel, closeBrowser } from './ui.mjs'; import fs from 'node:fs';
const EV = '/home/user/evalwork/ev'; L.logTo(`${EV}/ct009.log`);
const A = await L.orgA(); const ev = await L.newEvent(A, 'Recarregar EVAL-F07-001-CT-009', 5, 10000); const other = await L.newEvent(A, 'Outro EVAL-F07-001-CT-009', 3, 5000);
const ctx = await browserCtx('organizador.a@catraca.test'); const pg = await ctx.newPage();
const before = await readPanel(pg, ev, `${EV}/CT-F07-009-before.png`);
const p = await L.newPart('ct009'); const b = await L.webBuy(p, ev, '0001'); L.log('webBuy', b.status, b.body);
await L.sleep(6000);
const stale = { confirmed: (await pg.getByTestId('metric-confirmed').innerText()).trim(), pending: (await pg.getByTestId('metric-pending').innerText()).trim() };
await pg.reload(); await pg.getByTestId('metric-revenue').waitFor(); await pg.waitForTimeout(300);
const afterReload = {}; for (const id of ['confirmed', 'pending', 'checkins', 'available', 'revenue', 'refunded']) afterReload[id] = (await pg.getByTestId('metric-' + id).innerText()).trim();
await pg.screenshot({ path: `${EV}/CT-F07-009-after-reload.png`, fullPage: true });
const otherPanel = await readPanel(pg, other, `${EV}/step-6.24-other-event.png`);
const back = await readPanel(pg, ev, `${EV}/step-6.24-back.png`);
const api = (await L.dash(A, ev)).body; const oracle = L.oracle(ev).expected;
const r = { ev, other, before, staleWithoutReload: stale, afterReload, otherPanel, back, api, oracle };
L.log(r); fs.writeFileSync(`${EV}/ct009-results.json`, JSON.stringify(r, null, 2)); await closeBrowser();
