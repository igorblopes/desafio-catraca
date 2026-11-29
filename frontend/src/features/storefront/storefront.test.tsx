import { render, screen, within } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { AppRoutes } from '../../shared/routing/AppRoutes.tsx'
import { AuthProvider } from '../auth/AuthProvider.tsx'

// Vitrine (TS-F02-003) com o backend simulado. A tela mostra o que o backend devolve: quem
// decide o conjunto e as vagas é o backend (EventManagementIT, E2E).

const events = [
  { id: 'e-1', name: 'Show A', startsAt: '2027-01-10T23:00:00Z', venue: 'Teatro', priceCents: 10000, availableSeats: 2 },
  { id: 'e-2', name: 'Show B', startsAt: '2027-01-11T23:00:00Z', venue: 'Bar', priceCents: 9990, availableSeats: 0 },
]

function json(status: number, body: unknown) {
  return new Response(JSON.stringify(body), { status })
}

beforeEach(() => {
  vi.stubGlobal(
    'fetch',
    vi.fn(async (url: string) => {
      if (url === '/api/auth/me') return json(401, { error: 'unauthorized', message: 'x' })
      if (url === '/api/public/events') return json(200, events)
      if (url === '/api/public/events/e-1') return json(200, events[0])
      return json(404, { error: 'not_found', message: 'Evento não encontrado.' })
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
        <AppRoutes />
      </AuthProvider>
    </MemoryRouter>,
  )
}

describe('F02 — vitrine', () => {
  it('[TS-F02-003][CT-F02-007] lista os eventos com preço em reais, vagas e "Ingressos esgotados"', async () => {
    renderAt('/')
    const cards = await screen.findAllByTestId('event-card')
    expect(cards).toHaveLength(2)
    expect(within(cards[0]).getByRole('link', { name: 'Show A' })).toHaveAttribute('href', '/events/e-1')
    expect(within(cards[0]).getByTestId('event-price')).toHaveTextContent('R$ 100,00')
    expect(within(cards[0]).getByTestId('available-seats')).toHaveTextContent('2 vagas disponíveis')
    expect(within(cards[0]).queryByTestId('sold-out-badge')).not.toBeInTheDocument()
    expect(within(cards[1]).getByTestId('event-price')).toHaveTextContent('R$ 99,90')
    expect(within(cards[1]).getByTestId('sold-out-badge')).toHaveTextContent('Ingressos esgotados')
    expect(within(cards[1]).queryByTestId('available-seats')).not.toBeInTheDocument()
  })

  it('[B-F02-06] a vitrine não oferece compra nem ações de gestão nesta versão', async () => {
    renderAt('/')
    await screen.findAllByTestId('event-card')
    expect(screen.queryByRole('button')).not.toBeInTheDocument()
  })

  it('[B-F02-07] detalhe público de evento publicado', async () => {
    renderAt('/events/e-1')
    expect(await screen.findByRole('heading', { level: 1, name: 'Show A' })).toBeInTheDocument()
    expect(screen.getByTestId('available-seats')).toHaveTextContent('2 vagas disponíveis')
  })

  it('[CT-F02-005] detalhe de rascunho/inexistente mostra "Evento não encontrado"', async () => {
    renderAt('/events/rascunho')
    expect(await screen.findByRole('heading', { name: 'Evento não encontrado' })).toBeInTheDocument()
  })
})
