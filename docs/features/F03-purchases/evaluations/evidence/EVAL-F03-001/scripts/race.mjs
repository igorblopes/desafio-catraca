// EVAL-F03-001: N compras simultâneas (participantes c01..cN) + PUT de lotação disparado após delayMs.
// uso: node race.mjs <eventId> <N> <novaLotacao> <delayMs> <outJson>
import fs from 'node:fs';
const [ev, N, cap, delay, out] = process.argv.slice(2);
const BASE = 'http://localhost:8104', J = '/tmp/claude-0/-home-user/23783414-6d4e-5194-9dd8-9b56f8a9004e/scratchpad/ev/jars';
const jar = f => { const ck = fs.readFileSync(f, 'utf8').split('\n').filter(l => l && (!l.startsWith('#') || l.startsWith('#HttpOnly_'))).map(l => l.replace(/^#HttpOnly_/, '').split('\t')).filter(p => p.length >= 7);
  return { cookie: ck.map(p => `${p[5]}=${p[6]}`).join('; '), 'x-xsrf-token': (ck.find(p => p[5] === 'XSRF-TOKEN') || [])[6], 'content-type': 'application/json' }; };
const org = jar(`${J}/orgA.jar`);
const ev0 = await (await fetch(`${BASE}/api/organizer/events/${ev}`, { headers: org })).json();
const putBody = JSON.stringify({ name: ev0.name, startsAt: ev0.startsAt, venue: ev0.venue, capacity: +cap, priceCents: ev0.priceCents });
const hs = Array.from({ length: +N }, (_, i) => jar(`${J}/c/p${String(i + 1).padStart(2, '0')}.jar`));
const t0 = performance.now();
const buys = hs.map(h => fetch(`${BASE}/api/me/events/${ev}/purchases`, { method: 'POST', headers: h, body: '{"cardNumber":"4000********0001"}' })
  .then(async r => ({ kind: 'buy', http: r.status, body: await r.json(), tEnd: +(performance.now() - t0).toFixed(1) })));
const put = new Promise(r => setTimeout(r, +delay)).then(() => { const ts = +(performance.now() - t0).toFixed(1); return fetch(`${BASE}/api/organizer/events/${ev}`, { method: 'PUT', headers: org, body: putBody })
  .then(async r => ({ kind: 'put', http: r.status, body: await r.json(), tStart: ts, tEnd: +(performance.now() - t0).toFixed(1) })); });
const res = await Promise.all([...buys, put]);
fs.writeFileSync(out, JSON.stringify(res, null, 1));
const b = res.filter(x => x.kind === 'buy'), p = res.find(x => x.kind === 'put');
const cnt = {}; b.forEach(x => { const k = x.http + (x.body.error ? ' ' + x.body.error : ''); cnt[k] = (cnt[k] || 0) + 1; });
const before = b.filter(x => x.tEnd < p.tStart).length, after = b.filter(x => x.tEnd > p.tEnd).length;
console.log(JSON.stringify({ compras: cnt, put: { http: p.http, capacity: p.body.capacity, error: p.body.error, tStart: p.tStart, tEnd: p.tEnd }, comprasConcluidasAntesDoPut: before, comprasConcluidasDepoisDoPut: after, ultimaCompraMs: Math.max(...b.map(x => x.tEnd)) }));
