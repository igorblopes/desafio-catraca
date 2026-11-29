import { fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { AppRoutes } from '../../shared/routing/AppRoutes.tsx'
import { AuthHeader } from './AuthHeader.tsx'
import { AuthProvider } from './AuthProvider.tsx'

// Telas da F01 com o backend simulado no fetch. Comprovam o comportamento da interface; a
// proteção real é verificada no backend (AuthFlowIT, RoleMatrixIT) e nos E2E.

type Call = { url: string; method: string; body: unknown }

const participant = { id: 'p-1', name: 'Paula', email: 'paula@example.com', role: 'participant' }
const organizer = { id: 'o-1', name: 'Organizador A', email: 'organizador.a@catraca.test', role: 'organizer' }

let calls: Call[]
let me: object | null
let loginResult: { status: number; body: object }

function json(status: number, body: object | null) {
  return new Response(body === null ? null : JSON.stringify(body), { status })
}

beforeEach(() => {
  calls = []
  me = null
  loginResult = { status: 200, body: participant }
  vi.stubGlobal(
    'fetch',
    vi.fn(async (url: string, init?: RequestInit) => {
      const method = init?.method ?? 'GET'
      const body = init?.body ? JSON.parse(String(init.body)) : undefined
      calls.push({ url, method, body })
      if (url === '/api/auth/me') return me ? json(200, me) : json(401, { error: 'unauthorized', message: 'x' })
      if (url === '/api/auth/login') {
        if (loginResult.status === 200) me = loginResult.body
        return json(loginResult.status, loginResult.body)
      }
      if (url === '/api/auth/register') {
        me = { ...participant, name: body.name, email: body.email }
        return json(201, me)
      }
      if (url === '/api/auth/logout') {
        me = null
        return json(204, null)
      }
      return json(404, { error: 'not_found', message: 'x' })
    }),
  )
})

afterEach(() => {
  vi.unstubAllGlobals()
})

function renderAt(path: string) {
  render(
    <MemoryRouter initialEntries={[path]}>
      <AuthProvider>
        <AuthHeader />
        <AppRoutes />
      </AuthProvider>
    </MemoryRouter>,
  )
}

function type(testId: string, value: string) {
  fireEvent.change(screen.getByTestId(testId), { target: { value } })
}

describe('F01 — telas de identidade', () => {
  it('[TS-F01-001] cadastro envia só nome, e-mail e senha e mostra a identidade da sessão', async () => {
    renderAt('/register')
    await screen.findByTestId('register-page')
    type('register-name', 'Paula')
    type('register-email', 'paula@example.com')
    type('register-password', 'senha-123')
    fireEvent.click(screen.getByTestId('register-submit'))

    expect(await screen.findByTestId('auth-identity')).toHaveTextContent('Paula · Participante')
    const post = calls.find((c) => c.url === '/api/auth/register')
    expect(post?.body).toEqual({ name: 'Paula', email: 'paula@example.com', password: 'senha-123' })
    expect(screen.queryByText(/organizador/i)).not.toBeInTheDocument()
  })

  it('[B-F01-01] cadastro valida os campos antes de chamar o backend', async () => {
    renderAt('/register')
    await screen.findByTestId('register-page')
    type('register-name', 'Paula')
    type('register-email', 'paula@example.com')
    type('register-password', 'curta')
    fireEvent.click(screen.getByTestId('register-submit'))
    expect(screen.getByTestId('register-error')).toHaveTextContent('ao menos 8 caracteres')
    expect(calls.some((c) => c.url === '/api/auth/register')).toBe(false)
  })

  it('[TS-F01-002] login inválido mostra mensagem genérica e não autentica', async () => {
    loginResult = { status: 401, body: { error: 'invalid_credentials', message: 'E-mail ou senha inválidos.' } }
    renderAt('/login')
    await screen.findByTestId('login-page')
    type('login-email', 'paula@example.com')
    type('login-password', 'errada-123')
    fireEvent.click(screen.getByTestId('login-submit'))
    expect(await screen.findByTestId('login-error')).toHaveTextContent('E-mail ou senha inválidos.')
    expect(screen.queryByTestId('auth-identity')).not.toBeInTheDocument()
  })

  it('[CT-F01-002] login de organizador mostra o papel devolvido pelo backend', async () => {
    loginResult = { status: 200, body: organizer }
    renderAt('/login')
    await screen.findByTestId('login-page')
    type('login-email', 'organizador.a@catraca.test')
    type('login-password', 'senha-123')
    fireEvent.click(screen.getByTestId('login-submit'))
    expect(await screen.findByTestId('auth-role')).toHaveTextContent('Organizador')
  })

  it('[TS-F01-003] logout chama o backend, limpa a identidade e leva ao login', async () => {
    me = participant
    renderAt('/')
    fireEvent.click(await screen.findByTestId('auth-logout'))
    expect(await screen.findByTestId('login-page')).toBeInTheDocument()
    expect(calls.some((c) => c.url === '/api/auth/logout' && c.method === 'POST')).toBe(true)
    expect(screen.queryByTestId('auth-identity')).not.toBeInTheDocument()
  })

  it('[CT-F01-004] visitante em área privada é levado ao login e volta depois de entrar', async () => {
    renderAt('/me/tickets')
    expect(await screen.findByTestId('login-page')).toBeInTheDocument()
    type('login-email', 'paula@example.com')
    type('login-password', 'senha-123')
    fireEvent.click(screen.getByTestId('login-submit'))
    // F03: /me/tickets passou a ser a página "Meus ingressos" (antes, o curinga da área privada).
    expect(await screen.findByTestId('my-tickets-page')).toBeInTheDocument()
  })

  it('[CT-F01-006] papel errado vê "Acesso negado" (o backend também nega com 403)', async () => {
    me = participant
    renderAt('/organizer/events')
    expect(await screen.findByRole('heading', { name: 'Acesso negado' })).toBeInTheDocument()
  })

  it('[CT-F01-005] não há tela nem campo de cadastro de organizador', async () => {
    renderAt('/register')
    await screen.findByTestId('register-page')
    expect(screen.queryByLabelText(/papel|perfil|organizador/i)).not.toBeInTheDocument()
    expect(screen.queryByRole('combobox')).not.toBeInTheDocument()
  })
})
