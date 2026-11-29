import { test, expect } from '@playwright/test'
// Roteiro E2E do avaliador (EVAL-F01-001). Não faz parte do repositório.
const PW = process.env.EVAL_PW as string
const SEED_PW = process.env.EVAL_SEED_PW as string
const OUT = '/out'

test('CT-F01-001 cadastro pela UI leva à área autenticada', async ({ page }) => {
  await page.goto('/register')
  await expect(page.getByTestId('register-page')).toBeVisible()
  await page.screenshot({ path: `${OUT}/ct-f01-001-ui-1-register-form.png` })
  await page.getByTestId('register-name').fill('P5 UI EVAL')
  await page.getByTestId('register-email').fill('p5-ui-eval-f01-001@example.com')
  await page.getByTestId('register-password').fill(PW)
  await page.getByTestId('register-submit').click()
  await expect(page.getByTestId('auth-identity')).toContainText('P5 UI EVAL')
  await expect(page.getByTestId('auth-role')).toHaveText('Participante')
  await page.screenshot({ path: `${OUT}/ct-f01-001-ui-2-after-register.png` })
  console.log('URL após cadastro:', page.url())
  const me = await page.request.get('/api/auth/me')
  console.log('GET /api/auth/me no contexto do navegador:', me.status(), await me.text())
  expect(me.status()).toBe(200)
  await page.goto('/me/tickets')
  await expect(page.getByTestId('auth-private-area-participant')).toBeVisible()
  await page.screenshot({ path: `${OUT}/ct-f01-001-ui-3-private-area.png` })
})

test('CT-F01-004 logout pela UI e acesso direto a página privada', async ({ page }) => {
  await page.goto('/login')
  await page.getByTestId('login-email').fill('participante@catraca.test')
  await page.getByTestId('login-password').fill(SEED_PW)
  await page.getByTestId('login-submit').click()
  await expect(page.getByTestId('auth-role')).toHaveText('Participante')
  await page.goto('/me/tickets')
  await expect(page.getByTestId('auth-private-area-participant')).toBeVisible()
  await page.screenshot({ path: `${OUT}/ct-f01-004-ui-1-logged-in.png` })
  await page.getByTestId('auth-logout').click()
  await expect(page.getByTestId('auth-identity')).toHaveCount(0)
  console.log('URL após Sair:', page.url())
  await page.screenshot({ path: `${OUT}/ct-f01-004-ui-2-after-logout.png` })
  await page.goto('/me/tickets')
  await expect(page).toHaveURL(/\/login/)
  await expect(page.getByTestId('login-page')).toBeVisible()
  console.log('URL ao acessar /me/tickets após logout:', page.url())
  await page.screenshot({ path: `${OUT}/ct-f01-004-ui-3-private-redirects-login.png` })
  const me = await page.request.get('/api/auth/me')
  console.log('GET /api/auth/me após logout:', me.status())
  expect(me.status()).toBe(401)
})
