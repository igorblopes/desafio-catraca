// EVAL-F03-001: compra + polling PROC-TIME. uso: node track.mjs <jar> <eventId> <card> <limitSec> <label>
import fs from 'node:fs';
const [jar, ev, card, limitS, label] = process.argv.slice(2);
const BASE = 'http://localhost:8104';
const ck = fs.readFileSync(jar, 'utf8').split('\n').filter(l => l && (!l.startsWith('#') || l.startsWith('#HttpOnly_'))).map(l => l.replace(/^#HttpOnly_/, '').split('\t')).filter(p => p.length >= 7);
const cookie = ck.map(p => `${p[5]}=${p[6]}`).join('; ');
const xsrf = (ck.find(p => p[5] === 'XSRF-TOKEN') || [])[6];
const h = { cookie, 'x-xsrf-token': xsrf, 'content-type': 'application/json' };
const t_req = Date.now() / 1000;
const r = await fetch(`${BASE}/api/me/events/${ev}/purchases`, { method: 'POST', headers: h, body: JSON.stringify({ cardNumber: card }) });
const t_resp = Date.now() / 1000;
const body = await r.json();
const out = { label, card_last4: card.slice(-4), eventId: ev, t_req, t_resp, resp_ms: Math.round((t_resp - t_req) * 1000), http: r.status, initial: body.status, ticketId: body.ticketId, code: body.code, priceCents: body.priceCents, obs: [] };
if (r.status === 202) {
  const lim = t_resp + Number(limitS);
  let last = body.status;
  while (Date.now() / 1000 < lim) {
    await new Promise(s => setTimeout(s, 250));
    const g = await fetch(`${BASE}/api/me/tickets/${body.ticketId}`, { headers: h });
    const tb = await g.json(); const t = Date.now() / 1000;
    if (tb.status !== last || out.obs.length === 0) out.obs.push({ t_rel: +(t - t_resp).toFixed(3), status: tb.status, code: tb.code, priceCents: tb.priceCents });
    out.lastPendingRel = tb.status === 'pending' ? +(t - t_resp).toFixed(3) : out.lastPendingRel;
    last = tb.status;
    if (tb.status !== 'pending') { out.t_obs = t; out.final = tb.status; out.t_obs_rel = +(t - t_resp).toFixed(3); out.finalCode = tb.code; out.finalPrice = tb.priceCents; break; }
  }
  if (!out.final) out.final = 'TIMEOUT(' + last + ')';
}
console.log(JSON.stringify(out));
