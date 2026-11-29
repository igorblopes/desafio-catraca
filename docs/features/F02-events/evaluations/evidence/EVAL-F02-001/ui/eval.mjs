import { chromium } from '@playwright/test'
import fs from 'node:fs'
const BASE = 'http://web:8080', OUT = '/out', PW = process.env.SEED_PASSWORD
const ids = JSON.parse(fs.readFileSync('/out/ids.json', 'utf8'))
const log = []
const rec = (k, v) => { log.push(`${k}: ${typeof v === 'string' ? v.replace(/\n/g, ' | ') : JSON.stringify(v)}`); console.log(k, v) }
const pad = (n) => String(n).padStart(2, '0')
const localInput = (days) => { const d = new Date(Date.now() + days * 864e5); return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}` }
const browser = await chromium.launch()
async function ctx() { const c = await browser.newContext({ baseURL: BASE, viewport: { width: 1280, height: 900 } }); return [c, await c.newPage()] }
async function login(page, email) {
  await page.goto('/login'); await page.getByTestId('login-email').fill(email); await page.getByTestId('login-password').fill(PW)
  await page.getByTestId('login-submit').click(); await page.getByTestId('auth-identity').waitFor()
}
const shot = (page, name) => page.screenshot({ path: `${OUT}/${name}.png`, fullPage: true })
const text = (page) => page.locator('body').innerText()
try {
  // Passo 5.4 / CT-F02-001 (UI): orgA cria E1 pela interface
  let [cA, pA] = await ctx(); await login(pA, 'organizador.a@catraca.test')
  await pA.getByTestId('nav-my-events').click(); await pA.getByTestId('new-event-link').click()
  await pA.getByTestId('event-name').fill('EVAL-F02-001-E1'); await pA.getByTestId('event-starts-at').fill(localInput(31))
  await pA.getByTestId('event-venue').fill('Teatro Avaliacao'); await pA.getByTestId('event-capacity').fill('2'); await pA.getByTestId('event-price-input').fill('100,00')
  await shot(pA, 'ui-01-form-E1'); await pA.getByTestId('event-submit').click(); await pA.getByTestId('management-page').waitFor()
  const e1 = await pA.getByTestId('management-page').getAttribute('data-event-id'); const mgmtUrl = pA.url()
  rec('E1 id', e1); rec('E1 URL de gestao', mgmtUrl)
  rec('E1 status (UI)', await pA.getByTestId('management-status').getAttribute('data-status'))
  rec('E1 preco (UI)', await pA.getByTestId('management-price').innerText()); rec('E1 lotacao (UI)', await pA.getByTestId('management-capacity').innerText())
  rec('E1 botao publicar visivel (rascunho)', await pA.getByTestId('management-publish').isVisible())
  await shot(pA, 'ui-02-gestao-E1-rascunho')
  fs.writeFileSync(`${OUT}/e1.txt`, e1)
  await pA.getByTestId('auth-logout').click(); await pA.getByTestId('login-page').waitFor()
  // CT-F02-005 (E2E): visitante nao ve o rascunho
  const [cV, pV] = await ctx(); await pV.goto('/'); await pV.getByTestId('storefront-page').waitFor(); await pV.waitForLoadState('networkidle')
  rec('005 vitrine contem E1 (rascunho)?', (await text(pV)).includes('EVAL-F02-001-E1'))
  rec('005 vitrine contem EVAL-F02-011-A-rascunho?', (await text(pV)).includes('EVAL-F02-011-A-rascunho'))
  await shot(pV, 'ui-03-vitrine-sem-rascunho')
  await pV.goto(`/events/${e1}`); await pV.waitForLoadState('networkidle')
  rec('005 /events/<rascunho> not-found visivel', await pV.getByTestId('public-event-not-found').isVisible())
  rec('005 /events/<rascunho> expoe nome/local?', /EVAL-F02-001-E1|Teatro Avaliacao/.test(await text(pV)))
  await shot(pV, 'ui-04-detalhe-rascunho-404')
  // CT-F02-008: nova sessao do dono, URL digitada em aba nova, recarregar, editar na propria pagina, publicar
  const [cA2, pA2] = await ctx(); await login(pA2, 'organizador.a@catraca.test')
  const tab = await cA2.newPage(); await tab.goto(`/organizer/events/${e1}`); await tab.getByTestId('management-page').waitFor()
  rec('008 nome via URL direta', await tab.getByTestId('management-name').innerText()); rec('008 status', await tab.getByTestId('management-status').innerText())
  await shot(tab, 'ui-05-gestao-url-direta')
  await tab.reload(); await tab.getByTestId('management-page').waitFor(); rec('008 apos reload, nome', await tab.getByTestId('management-name').innerText())
  await shot(tab, 'ui-06-gestao-apos-reload')
  const urlBefore = tab.url()
  await tab.getByTestId('event-name').fill('EVAL-F02-001-E1 editado'); await tab.getByTestId('event-submit').click()
  await tab.getByTestId('management-message').waitFor(); rec('008 mensagem edicao', await tab.getByTestId('management-message').innerText())
  rec('008 URL inalterada apos editar', tab.url() === urlBefore); rec('008 nome apos edicao', await tab.getByTestId('management-name').innerText())
  await shot(tab, 'ui-07-gestao-editado')
  await tab.getByTestId('management-publish').click(); await tab.locator('[data-testid="management-status"][data-status="published"]').waitFor()
  rec('008/006 status apos publicar', await tab.getByTestId('management-status').innerText())
  rec('008 botao publicar some apos publicar', (await tab.getByTestId('management-publish').count()) === 0)
  rec('008 URL inalterada apos publicar', tab.url() === urlBefore)
  await shot(tab, 'ui-08-gestao-publicado')
  // CT-F02-011 (E2E) orgA
  await tab.goto('/organizer/events'); await tab.getByTestId('my-events-page').waitFor(); await tab.waitForLoadState('networkidle')
  const listA = await text(tab); rec('011 lista A contem evento de B?', /EVAL-F02-011-B-/.test(listA)); rec('011 linhas A', await tab.getByTestId('organizer-event-row').count())
  await shot(tab, 'ui-09-lista-orgA')
  // CT-F02-006 / 007 (E2E visitante)
  await pV.goto('/'); await pV.getByTestId('storefront-page').waitFor(); await pV.waitForLoadState('networkidle')
  const card = pV.getByTestId('event-card').filter({ hasText: 'EVAL-F02-001-E1 editado' })
  rec('006 card E1 publicado', await card.innerText())
  const sold = pV.getByTestId('event-card').filter({ hasText: 'EVAL-F02-001-007' })
  rec('007 card esgotado', await sold.innerText()); rec('007 badge texto', await sold.getByTestId('sold-out-badge').innerText())
  await shot(pV, 'ui-10-vitrine-publicado-e-esgotado')
  await pV.goto(`/events/${e1}`); await pV.getByTestId('public-event-page').waitFor(); rec('006 detalhe publico', await pV.getByTestId('public-event-page').innerText())
  await shot(pV, 'ui-11-detalhe-publico-E1')
  // CT-F02-011/012 orgB
  const [cB, pB] = await ctx(); await login(pB, 'organizador.b@catraca.test')
  await pB.goto('/organizer/events'); await pB.getByTestId('my-events-page').waitFor(); await pB.waitForLoadState('networkidle')
  const listB = await text(pB); rec('011 lista B contem evento de A?', /EVAL-F02-0(01|09|11-A)/.test(listB)); rec('011 linhas B', await pB.getByTestId('organizer-event-row').count())
  await shot(pB, 'ui-12-lista-orgB')
  for (const [lbl, id] of [['E1', e1], ['A-rascunho', ids.AD], ['A-publicado', ids.AP]]) {
    await pB.goto(`/organizer/events/${id}`); await pB.getByTestId('management-not-found').waitFor()
    rec(`012 B abre gestao de ${lbl}: not-found`, true); rec(`012 pagina expoe dados de A (${lbl})?`, /EVAL-F02-0|Teatro|Sala 1/.test(await text(pB)))
    await shot(pB, `ui-13-orgB-gestao-${lbl}`)
  }
  // CT-F02-013
  await pV.goto('/organizer/events'); await pV.waitForURL(/\/login/); rec('013 visitante /organizer/events -> URL', pV.url()); await shot(pV, 'ui-14-visitante-redirect-login')
  await pV.goto(`/organizer/events/${ids.AP}`); await pV.waitForURL(/\/login/); rec('013 visitante gestao direta -> URL', pV.url())
  const [cP, pP] = await ctx(); await login(pP, 'participante@catraca.test')
  await pP.goto('/organizer/events'); await pP.getByTestId('access-denied').waitFor(); rec('013 participante /organizer/events access-denied', await pP.getByTestId('access-denied').innerText())
  await shot(pP, 'ui-15-participante-acesso-negado')
  await pP.goto(`/organizer/events/${ids.AP}`); await pP.getByTestId('access-denied').waitFor(); rec('013 participante gestao direta expoe dados?', /EVAL-F02-0/.test(await text(pP)))
  await shot(pP, 'ui-16-participante-gestao-direta')
} catch (e) { rec('ERRO', String(e)); process.exitCode = 1 }
finally { fs.writeFileSync(`${OUT}/ui-log.txt`, log.join('\n') + '\n'); await browser.close() }
