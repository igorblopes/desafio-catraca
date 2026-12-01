import { chromium } from 'playwright'
const W='http://localhost:8080', K='catraca-local-partner-key-2026'
const b=await chromium.launch(); const p=await (await b.newContext()).newPage()
await p.goto(W+'/login'); await p.getByTestId('login-email').fill('organizador.a@catraca.test'); await p.getByTestId('login-password').fill('catraca-local-123'); await p.getByTestId('login-submit').click(); await p.waitForURL(u=>!u.pathname.startsWith('/login'))
await p.goto(W+'/organizer/events/new'); const d=new Date(); d.setMonth(d.getMonth()+1)
const dt=`${d.getFullYear()}-${String(d.getMonth()+1).padStart(2,'0')}-${String(d.getDate()).padStart(2,'0')}T20:00`
await p.getByTestId('event-name').fill('E6 pós-reinício 24.2'); await p.getByTestId('event-starts-at').fill(dt); await p.getByTestId('event-venue').fill('X'); await p.getByTestId('event-capacity').fill('1'); await p.getByTestId('event-price-input').fill('10,00'); await p.getByTestId('event-submit').click()
await p.getByTestId('management-publish').click(); await p.locator('[data-testid="management-status"][data-status="published"]').waitFor()
const id=await p.getByTestId('management-page').getAttribute('data-event-id'); await b.close()
const r=await fetch(`${W}/api/partner/events/${id}/purchases`,{method:'POST',headers:{'X-Api-Key':K,'Content-Type':'application/json'},body:JSON.stringify({buyerEmail:'pos-restart@example.com',cardNumber:'4000000000000001'})}); const j=await r.json(); const t0=Date.now(); let s
do { await new Promise(r=>setTimeout(r,300)); s=(await (await fetch(`${W}/api/partner/tickets/${j.ticketId}`,{headers:{'X-Api-Key':K}})).json()).status } while(s==='pending'&&Date.now()-t0<6000)
console.log(JSON.stringify({event:id,purchase:r.status,initial:j.status,final:s,ms:Date.now()-t0}))
