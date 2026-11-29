// EVAL-F03-001 — verificações de interface (Playwright do ambiente; navegador Chromium headless)
const { chromium } = require('playwright');
const BASE='http://localhost:8104', OUT='/tmp/claude-0/-home-user/23783414-6d4e-5194-9dd8-9b56f8a9004e/scratchpad/ev/ui', PW=process.env.CATRACA_SEED_PASSWORD;
const E={ui:'64273fb5-c866-4554-8f64-3e5d789befb3',dec:'141ae546-cbbb-4724-9e7d-b5da0c1c5070',pend:'b931e7fd-67e5-4c46-baa5-31a903690995',e4:'d4ed3124-bc71-4462-be33-796bcbada246',e12:'6aee17aa-59ce-4649-8d14-f667c0ee3e23',e19:'37e7df72-5aee-4aad-b98e-086ccd91f5d7',t2:'498d501a-ccf1-4dba-b3f0-94a11dc144b4'};
const log=(...a)=>console.log(new Date().toISOString(),...a);
async function login(p,email){ await p.goto(BASE+'/login'); await p.getByTestId('login-email').fill(email); await p.getByTestId('login-password').fill(PW); await p.getByTestId('login-submit').click(); await p.getByTestId('auth-identity').waitFor(); }
(async()=>{
 const b=await chromium.launch(); const shot=(p,n)=>p.screenshot({path:OUT+'/'+n+'.png',fullPage:true});
 // CT-F03-019 visitante
 let c=await b.newContext(); let p=await c.newPage();
 await p.goto(BASE+'/events/'+E.e19); await p.getByTestId('public-event-page').waitFor();
 log('CT-019 visitante: card-number visível?', await p.getByTestId('card-number').count()>0, '| purchase-login:', (await p.getByTestId('purchase-login').innerText()).trim());
 await shot(p,'ct019-1-visitante-evento'); await p.getByTestId('purchase-login').locator('a').click(); await p.getByTestId('login-page').waitFor();
 log('CT-019 após clicar: URL', p.url()); await shot(p,'ct019-2-visitante-login');
 // CT-F03-012 visitante na vitrine
 await p.goto(BASE+'/'); await p.getByTestId('storefront-page').waitFor();
 const card12=p.locator('[data-testid=event-card][data-event-id="'+E.e12+'"]');
 log('CT-012 vitrine: card do evento esgotado:', (await card12.innerText()).replace(/\n/g,' | '));
 await card12.scrollIntoViewIfNeeded(); await card12.screenshot({path:OUT+'/ct012-vitrine-card-esgotado.png'}); await c.close();
 // P1
 c=await b.newContext(); p=await c.newPage(); await login(p,'participante@catraca.test');
 // CT-F03-004: sem campo de quantidade
 await p.goto(BASE+'/events/'+E.e4); await p.getByTestId('purchase-section').waitFor();
 const inputs=await p.getByTestId('purchase-section').locator('input,select,textarea').evaluateAll(es=>es.map(e=>e.tagName+'['+(e.getAttribute('type')||'')+'] name='+e.getAttribute('name')+' testid='+e.getAttribute('data-testid')));
 log('CT-004 campos do formulário de compra:', JSON.stringify(inputs), '| texto do botão:', await p.getByTestId('buy-button').innerText());
 await shot(p,'ct004-formulario-sem-quantidade');
 // CT-F03-015: compra pela tela com 0001
 await p.goto(BASE+'/events/'+E.ui); await p.getByTestId('card-number').fill('4000********0001');
 const t0=Date.now(); await p.getByTestId('buy-button').click(); await p.getByTestId('purchase-code').waitFor(); const tResp=Date.now();
 const code=(await p.getByTestId('purchase-code').innerText()).trim(); log('CT-015 compra pela tela: código', code, 'status na tela', await p.getByTestId('purchase-ticket-status').innerText(), 'em', tResp-t0,'ms');
 await shot(p,'ct015-1-compra-registrada');
 await p.goto(BASE+'/me/tickets'); await p.getByTestId('my-tickets-page').waitFor();
 let row=p.locator('[data-testid=ticket-row]').filter({hasText:code});
 const first=(await row.getByTestId('ticket-status').innerText()).trim(); log('CT-015 Meus ingressos logo após compra (t+'+(Date.now()-tResp)+'ms): linha =', (await row.innerText()).replace(/\s+/g,' '));
 await shot(p,'ct015-2-meus-ingressos-pendente');
 let label=first, tConf=null;
 while(Date.now()-tResp<5000){ await p.waitForTimeout(250); await p.reload(); await p.getByTestId('my-tickets-page').waitFor(); row=p.locator('[data-testid=ticket-row]').filter({hasText:code}); label=(await row.getByTestId('ticket-status').innerText()).trim(); if(label!=='pendente'&&label.toLowerCase()!=='pendente'){tConf=Date.now()-tResp;break;} }
 log('CT-015 após recarregar: rótulo', JSON.stringify(label), 'em t+'+tConf+'ms (limite 5000)'); await shot(p,'ct015-3-meus-ingressos-confirmado');
 const page=await p.content(); log('CT-015 HTML contém valores crus da API? pending:', />\s*pending\s*</.test(page), 'confirmed:', />\s*confirmed\s*</.test(page), 'declined:', />\s*declined\s*</.test(page));
 // 5.21: recusado e pendente via tela
 await p.goto(BASE+'/events/'+E.dec); await p.getByTestId('card-number').fill('4000********0002'); await p.getByTestId('buy-button').click(); const codeDec=(await p.getByTestId('purchase-code').innerText()).trim();
 await p.goto(BASE+'/events/'+E.pend); await p.getByTestId('card-number').fill('4000********0003'); await p.getByTestId('buy-button').click(); const codePend=(await p.getByTestId('purchase-code').innerText()).trim();
 await p.waitForTimeout(5200); await p.goto(BASE+'/me/tickets'); await p.getByTestId('my-tickets-page').waitFor();
 for(const [k,cd] of [['recusado',codeDec],['pendente',codePend],['confirmado',code]]){ const r=p.locator('[data-testid=ticket-row]').filter({hasText:cd}); log('5.21 linha esperada '+k+':', (await r.innerText()).replace(/\s+/g,' ')); }
 await shot(p,'e521-meus-ingressos-estados');
 // CT-016: P1 não vê ingresso de P2
 const rows=await p.locator('[data-testid=ticket-row]').evaluateAll(es=>es.map(e=>e.getAttribute('data-ticket-id')));
 log('CT-016 /me/tickets P1: linhas', rows.length, '| contém ticket de P2 ('+E.t2+')?', rows.includes(E.t2));
 await p.goto(BASE+'/api/me/tickets/'+E.t2); log('CT-016 navegador P1 GET /api/me/tickets/<P2>:', (await p.locator('body').innerText()).slice(0,120));
 await c.close(); await b.close();
})().catch(e=>{console.error('ERRO',e);process.exit(1)});
