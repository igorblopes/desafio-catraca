import { render, screen, within } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import App from './App.tsx'

// Página neutra da fundação (Passo 05). Verifica o comportamento observável que existe hoje,
// pela forma como o usuário a percebe (papéis e textos), não por detalhes de implementação.
// Desde a F01 a aplicação consulta GET /api/auth/me na carga: aqui o backend responde 401
// (visitante), então o cabeçalho mostra só os links de entrar e criar conta.
describe('App (página da fundação)', () => {
  beforeEach(() => {
    vi.stubGlobal(
      'fetch',
      vi.fn(async () => new Response('{"error":"unauthorized","message":"x"}', { status: 401 })),
    )
  })
  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('[FE-UT-01] mostra o nome do produto como título principal', async () => {
    render(<App />)
    expect(await screen.findByRole('heading', { level: 1, name: 'Catraca' })).toBeInTheDocument()
  })

  it('[FE-UT-02] informa que nenhuma funcionalidade está disponível e não oferece ações na página', async () => {
    render(<App />)
    const main = await screen.findByTestId('bootstrap-page')
    expect(main).toHaveTextContent('Nenhuma funcionalidade disponível nesta versão.')
    expect(within(main).queryByRole('button')).not.toBeInTheDocument()
    expect(within(main).queryByRole('link')).not.toBeInTheDocument()
    expect(within(main).queryByRole('form')).not.toBeInTheDocument()
  })
})
