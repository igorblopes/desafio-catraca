// Script do avaliador EVAL-F05-001 (independente da suíte do implementador).
// Executa pela interface real os casos de CT-F05-003, 009, 011 e 012 e grava screenshots + results.json.
import { chromium } from '@playwright/test'
import fs from 'node:fs'

const BASE = process.env.BASE
const OUT = '/out'
const PW = 'catraca-local-123'
const E = JSON.parse(process.env.EVAL_IDS)
const results = []
const rec = (r) => { results.push(r); console.log(JSON.stringify(r)) }

const browser = await chromium.launch()

async function ctxFor(email) {
  const context = await browser.newContext({ baseURL: BASE, viewport: { width: 1280, height: 900 } })
  const page = await context.newPage()
  if (email) {
    await page.goto('/login')
    await page.getByTestId('login-email').fill(email)
    await page.getByTestId('login-password').fill(PW)
    await page.getByTestId('login-submit').click()
    await page.getByTestId('auth-identity').waitFor()
  }
  return { context, page }
}

async function checkin(page, label, eventId, code, expected) {
  const url = `/organizer/events/${eventId}`
  if (!page.url().endsWith(url)) await page.goto(url)
  await page.getByTestId('checkin-code-input').waitFor()
  await page.getByTestId('checkin-code-input').fill(code)
  const resp = page.waitForResponse((r) => r.url().includes(`/api/organizer/events/${eventId}/check-ins`))
  await page.getByTestId('checkin-submit').click()
  const r = await resp
  const msg = page.getByTestId('checkin-message')
  await msg.waitFor()
  await page.waitForFunction(() => document.querySelector('[data-testid="checkin-message"]')?.textContent?.trim().length > 0)
  const shown = (await msg.textContent()).trim()
  const shot = `ui-${label}.png`
  await page.screenshot({ path: `${OUT}/${shot}`, fullPage: true })
  rec({ label, eventId, code, expected, shown, exact: shown === expected, httpStatus: r.status(), httpBody: await r.text(), pageUrl: new URL(page.url()).pathname, screenshot: shot })
}

// --- Organizador A ---
const A = await ctxFor('organizador.a@catraca.test')
await A.page.goto('/organizer/events')
await A.page.getByText('EVAL-F05-001-X').first().waitFor()
await A.page.screenshot({ path: `${OUT}/ui-orgA-listagem.png`, fullPage: true })
await A.page.getByText('EVAL-F05-001-X').first().click()
await A.page.getByTestId('checkin-code-input').waitFor()
rec({ label: 'orgA-abre-gestao-pela-listagem', pageUrl: new URL(A.page.url()).pathname, expectedUrl: `/organizer/events/${E.X}` })
await A.page.screenshot({ path: `${OUT}/ui-orgA-gestao-X.png`, fullPage: true })

await checkin(A.page, '011-pendente', E.X, E.PENDING, 'Ingresso não confirmado')
await checkin(A.page, '011-recusado', E.X, E.DECLINED, 'Ingresso não confirmado')
await checkin(A.page, '011-liberada', E.X, E.T10, 'Entrada liberada')
await checkin(A.page, '011-ja-utilizado', E.X, E.T10, 'Ingresso já utilizado')
await A.page.reload()
await checkin(A.page, '011-ja-utilizado-apos-reload', E.X, E.T10, 'Ingresso já utilizado')
await checkin(A.page, '011-inexistente', E.X, 'ZZZZZZZZ', 'Ingresso inválido para este evento')
await checkin(A.page, '003-codigo-de-X-na-pagina-de-Y', E.Y, E.T3, 'Ingresso inválido para este evento')
await checkin(A.page, '003-codigo-de-Z-orgB-na-pagina-de-X', E.X, E.ZCODE, 'Ingresso inválido para este evento')
await checkin(A.page, '003-depois-legitimo-em-X', E.X, E.T3, 'Entrada liberada')
await checkin(A.page, '012-ingresso-da-api-de-parceiros', E.X, E.PCODE, 'Entrada liberada')

// Evento cancelado (fixture): a página mostra a mensagem no lugar do campo
await A.page.goto(`/organizer/events/${E.C}`)
await A.page.getByTestId('checkin-event-cancelled').waitFor()
rec({
  label: '011-evento-cancelado',
  pageUrl: new URL(A.page.url()).pathname,
  cancelledText: (await A.page.getByTestId('checkin-event-cancelled').textContent()).trim(),
  inputCount: await A.page.getByTestId('checkin-code-input').count(),
  submitCount: await A.page.getByTestId('checkin-submit').count(),
  screenshot: 'ui-011-evento-cancelado.png',
})
await A.page.screenshot({ path: `${OUT}/ui-011-evento-cancelado.png`, fullPage: true })

// --- Acessos negados à página de gestão de X ---
for (const [who, email] of [['orgB', 'organizador.b@catraca.test'], ['participante', 'participante@catraca.test'], ['visitante', null]]) {
  const S = await ctxFor(email)
  await S.page.goto(`/organizer/events/${E.X}`)
  await S.page.waitForLoadState('networkidle')
  await S.page.waitForTimeout(1000)
  const body = await S.page.locator('body').innerText()
  rec({
    label: `009-${who}-abre-gestao-de-X`,
    finalUrl: new URL(S.page.url()).pathname,
    showsEventName: body.includes('EVAL-F05-001-X'),
    checkinInputCount: await S.page.getByTestId('checkin-code-input').count(),
    visibleText: body.slice(0, 400),
    screenshot: `ui-009-${who}.png`,
  })
  await S.page.screenshot({ path: `${OUT}/ui-009-${who}.png`, fullPage: true })
  if (who === 'orgB') {
    await S.page.goto('/organizer/events')
    await S.page.waitForLoadState('networkidle')
    await S.page.waitForTimeout(500)
    const list = await S.page.locator('body').innerText()
    rec({ label: '009-orgB-listagem-sem-X', listsX: list.includes('EVAL-F05-001-X'), listsZ: list.includes('EVAL-F05-001-Z') })
    await S.page.screenshot({ path: `${OUT}/ui-009-orgB-listagem.png`, fullPage: true })
  }
  await S.context.close()
}

fs.writeFileSync(`${OUT}/results.json`, JSON.stringify(results, null, 2))
await browser.close()
