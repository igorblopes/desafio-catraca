// Verificações pela interface real (Playwright, Chromium pré-instalado). Uso: node ui.js '<json>'
const { chromium } = require('playwright');
const fs = require('fs');
const A = JSON.parse(process.argv[2]);
const BASE = A.base, OUT = '/home/user/xf-eval/out/screens';
const results = [];
const chk = (what, exp, obs) => {
  const ok = JSON.stringify(exp) === JSON.stringify(obs);
  results.push({ what, exp, obs, ok });
  console.log(`${ok ? 'OK ' : 'XX '} ${what}: exp=${JSON.stringify(exp)} obs=${JSON.stringify(obs)}`);
};
async function login(ctx, email, pw) {
  const p = await ctx.newPage();
  await p.goto(BASE + '/login');
  await p.fill('input[name=email]', email);
  await p.fill('input[name=password]', pw);
  await p.click('[data-testid=login-submit]');
  await p.waitForTimeout(1200);
  return p;
}
(async () => {
  fs.mkdirSync(OUT, { recursive: true });
  const b = await chromium.launch();
  // visitante
  const anon = await b.newContext();
  let p = await anon.newPage();
  await p.goto(BASE + '/'); await p.waitForTimeout(1500);
  let body = await p.textContent('body');
  chk('vitrine anônima não mostra rascunho', false, body.includes(A.draftName));
  chk('vitrine anônima não mostra cancelado', false, body.includes(A.cancelledName));
  chk('vitrine anônima lista o esgotado', true, body.includes(A.soldName));
  await p.screenshot({ path: OUT + '/ui-vitrine-anonima.png', fullPage: true });
  await p.goto(BASE + '/events/' + A.soldId); await p.waitForTimeout(1200);
  body = await p.textContent('body');
  chk('detalhe do esgotado (visitante): "Ingressos esgotados"', true, body.includes('Ingressos esgotados'));
  await p.goto(BASE + '/organizer/events/' + A.mgmtId); await p.waitForTimeout(1500);
  body = await p.textContent('body');
  chk('visitante na URL de gestão de A: sem nome/código', false, body.includes(A.mgmtName) || body.includes(A.mgmtCode));
  await p.screenshot({ path: OUT + '/ui-visitante-url-gestao.png', fullPage: true });
  // participante da seed
  const pc = await b.newContext();
  p = await login(pc, A.partEmail, A.pw);
  await p.goto(BASE + '/events/' + A.soldId); await p.waitForTimeout(1200);
  body = await p.textContent('body');
  chk('participante no esgotado: "Ingressos esgotados"', true, body.includes('Ingressos esgotados'));
  await p.screenshot({ path: OUT + '/ui-participante-esgotado.png', fullPage: true });
  await p.goto(BASE + '/organizer/events/' + A.mgmtId); await p.waitForTimeout(1500);
  body = await p.textContent('body');
  chk('participante na URL de gestão de A: sem nome/código', false, body.includes(A.mgmtName) || body.includes(A.mgmtCode));
  await p.screenshot({ path: OUT + '/ui-participante-url-gestao.png', fullPage: true });
  // participante novo compra pela vitrine
  const nc = await b.newContext();
  p = await nc.newPage();
  await p.goto(BASE + '/register'); await p.waitForTimeout(800);
  await p.fill('input[name=name]', 'Participante UI');
  await p.fill('input[name=email]', A.newEmail);
  await p.fill('input[name=password]', A.pw);
  await p.click('form button[type=submit]'); await p.waitForTimeout(1500);
  await p.goto(BASE + '/events/' + A.buyId); await p.waitForTimeout(1200);
  await p.fill('[data-testid=card-number]', '4000000000000001');
  const t0 = Date.now();
  await p.click('[data-testid=buy-button]'); await p.waitForTimeout(400);
  await p.goto(BASE + '/me/tickets'); await p.waitForTimeout(500);
  const st0 = await p.getAttribute('[data-testid=ticket-status]', 'data-status');
  const lbl0 = (await p.textContent('[data-testid=ticket-status]')).trim().toLowerCase();
  chk('Meus ingressos logo após a compra: pendente', ['pending', true], [st0, lbl0.includes('pendente')]);
  await p.screenshot({ path: OUT + '/ui-meus-ingressos-pendente.png', fullPage: true });
  let st = st0;
  while (st !== 'confirmed' && Date.now() - t0 < 7000) {
    await p.waitForTimeout(400); await p.reload(); await p.waitForTimeout(300);
    st = await p.getAttribute('[data-testid=ticket-status]', 'data-status');
  }
  const el = (Date.now() - t0) / 1000;
  const lbl1 = (await p.textContent('[data-testid=ticket-status]')).trim().toLowerCase();
  chk(`Meus ingressos: confirmado recarregando (${el.toFixed(1)} s desde o clique, inclui navegação)`, ['confirmed', true, true], [st, lbl1.includes('confirmado'), el <= 6]);
  const rowTxt = await p.textContent('[data-testid=ticket-row]');
  results.push({ what: 'linha de Meus ingressos', obs: rowTxt });
  await p.screenshot({ path: OUT + '/ui-meus-ingressos-confirmado.png', fullPage: true });
  const code = rowTxt.match(/[A-Z0-9]{8}/g).pop();
  // organizador A
  const ac = await b.newContext();
  p = await login(ac, A.orgA, A.pw);
  await p.goto(BASE + '/organizer/events/' + A.buyId); await p.waitForTimeout(1500);
  await p.fill('[data-testid=checkin-code-input]', code); await p.click('[data-testid=checkin-submit]'); await p.waitForTimeout(1000);
  body = await p.textContent('body');
  chk('check-in pela UI: "Entrada liberada"', true, body.includes('Entrada liberada'));
  await p.fill('[data-testid=checkin-code-input]', code); await p.click('[data-testid=checkin-submit]'); await p.waitForTimeout(1000);
  body = await p.textContent('body');
  chk('check-in pela UI repetido: "Ingresso já utilizado"', true, body.includes('Ingresso já utilizado'));
  await p.click('[data-testid=dashboard-refresh]'); await p.waitForTimeout(1000);
  await p.screenshot({ path: OUT + '/ui-gestao-checkin-painel.png', fullPage: true });
  for (const [eid, name, f] of A.dashShots) {
    await p.goto(BASE + '/organizer/events/' + eid); await p.waitForTimeout(1500);
    const vals = await p.$$eval('[data-testid=dashboard-metrics] dd', ds => ds.map(d => [d.getAttribute('data-testid'), d.getAttribute('data-value'), d.textContent]));
    results.push({ what: 'painel ' + name, obs: vals });
    console.log('painel', name, JSON.stringify(vals));
    await p.screenshot({ path: OUT + '/' + f, fullPage: true });
  }
  await p.goto(BASE + '/organizer/events/' + A.cancelledId); await p.waitForTimeout(1500);
  body = await p.textContent('body');
  const actions = await p.$$('[data-testid=management-edit-section] button, [data-testid=management-publish], [data-testid=management-action-cancel]');
  chk('gestão do cancelado: estado cancelado e nenhuma ação de editar/publicar/cancelar', [true, 0], [body.toLowerCase().includes('cancelado'), actions.length]);
  chk('gestão do cancelado: mensagem "Evento cancelado"', true, body.includes('Evento cancelado'));
  await p.screenshot({ path: OUT + '/ui-gestao-cancelado.png', fullPage: true });
  // organizador B
  const bc = await b.newContext();
  p = await login(bc, A.orgB, A.pw);
  await p.goto(BASE + '/organizer/events'); await p.waitForTimeout(1500);
  body = await p.textContent('body');
  chk('B: lista da área de organizador não mostra o evento de A', false, body.includes(A.mgmtName));
  await p.goto(BASE + '/organizer/events/' + A.mgmtId); await p.waitForTimeout(1500);
  body = await p.textContent('body');
  const metrics = (await p.$$('[data-testid=dashboard-metrics]')).length;
  chk('B na URL de gestão de A: sem nome, código nem painel', [false, 0], [body.includes(A.mgmtName) || body.includes(A.mgmtCode), metrics]);
  await p.screenshot({ path: OUT + '/ui-orgB-url-gestao-A.png', fullPage: true });
  await b.close();
  fs.writeFileSync('/home/user/xf-eval/out/results/S-UI.json', JSON.stringify({
    id: 'S-UI', title: 'Verificações pela interface (Playwright)',
    pass: results.filter(r => 'ok' in r).every(r => r.ok), checks: results }, null, 1));
})().catch(e => { console.error(e); process.exit(1); });
