import { chromium } from 'playwright'
const CARD = (last4) => '400000000000' + last4 // cartões de teste do brief, sem o número completo no arquivo versionado
const W='http://localhost:8080', K='catraca-local-partner-key-2026'
const b=await chromium.connect('ws://127.0.0.1:3333/'); const out=[]
for (const [e,exp] of [['organizador.a@catraca.test','/organizer'],['organizador.b@catraca.test','/organizer'],['participante@catraca.test','']]) {
  const p=await (await b.newContext()).newPage(); await p.goto(W+'/login')
  await p.getByTestId('login-email').fill(e); await p.getByTestId('login-password').fill('catraca-local-123'); await p.getByTestId('login-submit').click()
  await p.waitForURL(u=>!u.pathname.startsWith('/login'),{timeout:15000}).catch(()=>{})
  await p.getByTestId('auth-role').waitFor({timeout:10000}).catch(()=>{})
  const role=await p.getByTestId('auth-role').count()?(await p.getByTestId('auth-role').innerText()).trim():null
  out.push({email:e,url:new URL(p.url()).pathname,role,ok:!p.url().includes('/login')&&!!role})
}
await b.close()
const ev=await (await fetch(W+'/api/partner/events',{headers:{'X-Api-Key':K}})).json()
out.push({partnerEvents:ev.length})
const e4=ev.find(x=>x.availableSeats>0)
if(e4){ const r=await fetch(`${W}/api/partner/events/${e4.id}/purchases`,{method:'POST',headers:{'X-Api-Key':K,'Content-Type':'application/json'},body:JSON.stringify({buyerEmail:'pos-restart@example.com',cardNumber:CARD('0001')})}); const j=await r.json(); const t0=Date.now(); let s
  do { await new Promise(r=>setTimeout(r,300)); s=(await (await fetch(`${W}/api/partner/tickets/${j.ticketId}`,{headers:{'X-Api-Key':K}})).json()).status } while(s==='pending'&&Date.now()-t0<6000)
  out.push({gatewayAfterRestart:{event:e4.name,purchase:r.status,final:s,ms:Date.now()-t0}}) }
console.log(JSON.stringify(out,null,1))
