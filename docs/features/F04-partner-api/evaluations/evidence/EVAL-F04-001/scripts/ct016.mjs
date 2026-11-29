// CT-F04-016: compras API 0001 e 0002 (lotação 2), polling 250 ms até 8 s (PROC-TIME), vagas ao fim.
const [,, base, key, ev] = process.argv; const H = { 'X-Api-Key': key, 'Content-Type': 'application/json' };
const card = s => '400000000000' + s; const now = () => Date.now();
async function buy(s) { const t_req = now(); const r = await fetch(`${base}/api/partner/events/${ev}/purchases`, { method: 'POST', headers: H, body: JSON.stringify({ buyerEmail: `ct016-${s}@example.com`, cardNumber: card(s) }) }); const b = await r.json(); return { final: s, t_req, t_resp: now(), http: r.status, body: b }; }
const seats = async () => (await (await fetch(`${base}/api/partner/events`, { headers: H })).json()).find(e => e.id === ev)?.availableSeats;
const res = await Promise.all(['0001', '0002'].map(buy));
for (const r of res) r.obs = [];
const end = now() + 8000; const seatObs = [];
while (now() < end && res.some(r => !r.final_status)) {
  for (const r of res) if (!r.final_status) { const t = now(); const j = await (await fetch(`${base}/api/partner/tickets/${r.body.ticketId}`, { headers: H })).json(); r.obs.push({ t_obs: t, dt_s: +((t - r.t_resp) / 1000).toFixed(3), status: j.status }); if (j.status !== 'pending') { r.final_status = j.status; r.t_final = t; } }
  seatObs.push({ t: new Date().toISOString(), availableSeats: await seats() });
  await new Promise(z => setTimeout(z, 250));
}
const out = { event: ev, purchases: res.map(r => ({ final: r.final, http: r.http, body: r.body, t_req: new Date(r.t_req).toISOString(), t_resp: new Date(r.t_resp).toISOString(), resp_ms: r.t_resp - r.t_req, final_status: r.final_status ?? 'TIMEOUT', t_final_obs_s: r.t_final ? +((r.t_final - r.t_resp) / 1000).toFixed(3) : null, last_pending_obs_s: Math.max(0, ...r.obs.filter(o => o.status === 'pending').map(o => o.dt_s)), n_obs: r.obs.length, obs: r.obs })), seats_after: { t: new Date().toISOString(), availableSeats: await seats() }, seat_samples: seatObs };
console.log(JSON.stringify(out, null, 1));
