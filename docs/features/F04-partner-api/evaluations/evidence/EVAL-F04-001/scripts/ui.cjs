const { chromium } = require('playwright');
(async () => {
  const ev = process.argv[2], out = '/tmp/claude-0/eval/ev/ui';
  const b = await chromium.launch(); const p = await b.newPage({ viewport: { width: 1280, height: 900 } });
  const log = m => console.log(new Date().toISOString(), m);
  await p.goto('http://127.0.0.1:8094/'); await p.waitForLoadState('networkidle');
  const card = p.locator(`text=CT014b-EVAL-F04-001`).first(); await card.scrollIntoViewIfNeeded();
  const container = card.locator('xpath=ancestor::*[self::li or self::article or self::section][1]');
  const txt = (await container.count()) ? await container.innerText() : await p.innerText('body');
  log('visitante em / ; card do evento CT014b: ' + JSON.stringify(txt));
  log('"Ingressos esgotados" no card: ' + txt.includes('Ingressos esgotados'));
  await p.screenshot({ path: out + '/ct014b-vitrine-esgotado.png', fullPage: true });
  await b.close();
})().catch(e => { console.error(e); process.exit(1); });
