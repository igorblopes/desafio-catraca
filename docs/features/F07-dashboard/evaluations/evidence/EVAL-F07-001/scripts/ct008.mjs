// CT-F07-008: 30 compras simultâneas (API, lotação 5) e, em paralelo, 50 leituras do painel a cada 50 ms.
import * as L from './lib.mjs'; import fs from 'node:fs';
const EV = '/home/user/evalwork/ev'; L.logTo(`${EV}/ct008.log`);
const A = await L.orgA(); const out = {};
for (const round of [1, 2]) {
  const ev = await L.newEvent(A, `Leitura concorrente R${round} EVAL-F07-001-CT-008`, 5, 10000);
  const samples = [];
  const reader = (async () => { for (let i = 0; i < 50; i++) { const t = Date.now(); const d = await L.dash(A, ev); samples.push({ i, at: d.at, ...d.body }); const w = 50 - (Date.now() - t); if (w > 0) await L.sleep(w); } })();
  await L.sleep(100);
  const buys = await Promise.all(Array.from({ length: 30 }, (_, i) => L.apiBuy(ev, '0001', `ct008r${round}-${i}@example.com`)));
  await reader;
  // segunda janela: leituras enquanto o worker confirma
  const samples2 = []; for (let i = 0; i < 100; i++) { const d = await L.dash(A, ev); samples2.push({ at: d.at, ...d.body }); await L.sleep(50); }
  const all = [...samples, ...samples2];
  const bad = all.filter(s => s.availableSeats < 0 || s.pending + s.confirmed > 5 || s.availableSeats !== 5 - s.pending - s.confirmed || s.revenueCents !== s.confirmed * 10000);
  const codes = buys.reduce((a, b) => (a[b.status] = (a[b.status] || 0) + 1, a), {});
  out['R' + round] = { ev, codes, n: all.length, bad, samples: all };
  L.log('round', round, ev, codes, 'samples', all.length, 'violations', bad.length, 'distinct', [...new Set(all.map(L.fmt))]);
}
fs.writeFileSync(`${EV}/CT-F07-008-samples.json`, JSON.stringify(out, null, 1));
