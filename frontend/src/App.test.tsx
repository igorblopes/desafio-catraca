import { render, screen } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import App from './App.tsx'

// Aplicação completa com o backend simulado no fetch. Desde a F01 a aplicação consulta
// GET /api/auth/me na carga (aqui 401: visitante); desde a F02 a raiz é a vitrine pública.
describe('App', () => {
  beforeEach(() => {
    vi.stubGlobal(
      'fetch',
      vi.fn(async (url: string) =>
        url === '/api/public/events'
          ? new Response('[]', { status: 200 })
          : new Response('{"error":"unauthorized","message":"x"}', { status: 401 }),
      ),
    )
  })
  afterEach(() => {
    vi.unstubAllGlobals()
    window.history.replaceState(null, '', '/')
  })

  it('[FE-UT-01] mostra o nome do produto no cabeçalho e a vitrine na raiz', async () => {
    render(<App />)
    expect(await screen.findByRole('link', { name: 'Catraca' })).toBeInTheDocument()
    expect(await screen.findByRole('heading', { level: 1, name: 'Eventos' })).toBeInTheDocument()
    expect(await screen.findByTestId('storefront-empty')).toHaveTextContent('Nenhum evento à venda no momento.')
  })

  it('[FE-UT-02] caminho desconhecido mostra "Página não encontrada" com link para a vitrine', async () => {
    window.history.replaceState(null, '', '/rota/que/nao/existe')
    render(<App />)
    const main = await screen.findByTestId('not-found-page')
    expect(main).toHaveTextContent('Página não encontrada.')
    expect(screen.getByRole('link', { name: 'Ver eventos à venda' })).toHaveAttribute('href', '/')
  })
})
