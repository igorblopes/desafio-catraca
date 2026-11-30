// Leitura visual do painel (Playwright do container da sessão): login pela API no contexto do navegador,
// abre /organizer/events/:id, extrai os data-testid metric-* e salva screenshot.
import { createRequire } from 'node:module';
const require = createRequire('/opt/node-tools/node_modules/');
let pw; try { pw = require('playwright'); } catch (e) { throw e; }
import { BASE, PW } from './lib.mjs';
let browser;
export async function browserCtx(email) {
  browser ??= await pw.chromium.launch();
  const ctx = await browser.newContext({ baseURL: BASE, viewport: { width: 1280, height: 1000 } });
  if (email) {
    await ctx.request.get('/api/auth/me');
    const xsrf = (await ctx.cookies()).find(c => c.name === 'XSRF-TOKEN')?.value;
    const r = await ctx.request.post('/api/auth/login', { data: { email, password: PW }, headers: { 'X-XSRF-TOKEN': xsrf } });
    if (r.status() !== 200) throw new Error('ui login ' + r.status());
  }
  return ctx;
}
export async function readPanel(page, ev, shot) {
  await page.goto(`/organizer/events/${ev}`);
  await page.getByTestId('metric-revenue').waitFor({ timeout: 15000 });
  await page.waitForTimeout(300);
  const ids = ['confirmed', 'pending', 'checkins', 'available', 'revenue', 'refunded'];
  const out = {};
  for (const id of ids) out[id] = (await page.getByTestId('metric-' + id).innerText()).replace(/\s+/g, ' ').trim();
  out.labels = await page.$$eval('[data-testid=dashboard-metrics] dt', els => els.map(e => e.textContent.trim()));
  out.url = page.url();
  if (shot) await page.screenshot({ path: shot, fullPage: true });
  return out;
}
export async function closeBrowser() { await browser?.close(); browser = undefined; }
