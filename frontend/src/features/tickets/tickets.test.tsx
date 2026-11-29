import { fireEvent, render, screen, within } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { AppRoutes } from '../../shared/routing/AppRoutes.tsx'
import { AuthHeader } from '../auth/AuthHeader.tsx'
import { AuthProvider } from '../auth/AuthProvider.tsx'

// F03 — formulário de compra e "Meus ingressos" com o backend simulado. Regras (validade do
// cartão, vagas, preço, posse) são do backend: aqui só se verifica o que a tela envia e mostra.

const PARTICIPANT = { id: 'u-1', name: 'Ana', email: 'ana@example.com', role: 'participant' }
const ORGANIZER = { id: 'u-2', name: 'Org', email: 'org@example.com', role: 'organizer' }
const EVENT = { id: 'e-1', name: 'Show A', startsAt: '2027-01-10T23:00:00Z', venue: 'Teatro', priceCents: 10000, availableSeats: 2 }
const CARD = '400000000000' + '0001'

function json(status: number, body: unknown) {
  return new Response(JSON.stringify(body), { status })
}

type Handler = (url: string, init?: RequestInit) => Response | undefined

function stubFetch(me: unknown | null, handler: Handler = () => undefined) {
  const fetchMock = vi.fn(async (url: string, init?: RequestInit) => {
    const custom = handler(url, init)
    if (custom) return custom
    if (url === '/api/auth/me') return me ? json(200, me) : json(401, { error: 'unauthorized', message: 'x' })
    if (url === '/api/public/events/e-1') return json(200, EVENT)
    return json(404, { error: 'not_found', message: 'x' })
  })
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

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

describe('F03 — compra pela vitrine', () => {
  it('[CT-F03-001] participante compra: envia só o cartão e mostra o código e "Pendente"', async () => {
    const fetchMock = stubFetch(PARTICIPANT, (url, init) =>
      url === '/api/me/events/e-1/purchases' && init?.method === 'POST'
        ? json(202, { ticketId: 't-1', code: 'ABCD2345', status: 'pending', eventId: 'e-1', priceCents: 10000 })
        : undefined,
    )
    renderAt('/events/e-1')
    fireEvent.change(await screen.findByTestId('card-number'), { target: { value: CARD } })
    fireEvent.click(screen.getByTestId('buy-button'))
    const status = await screen.findByTestId('purchase-status')
    expect(status).toHaveTextContent('ABCD2345')
    expect(status).toHaveTextContent('Pendente')
    const call = fetchMock.mock.calls.find(([url]) => url === '/api/me/events/e-1/purchases')
    expect(JSON.parse(String(call?.[1]?.body))).toEqual({ cardNumber: CARD })
    expect(screen.getByTestId('card-number')).toHaveValue('')
  })

  it('[CT-F03-001] comprar a última vaga mantém o código na tela e mostra "Ingressos esgotados"', async () => {
    let bought = false
    stubFetch(PARTICIPANT, (url, init) => {
      if (url === '/api/me/events/e-1/purchases' && init?.method === 'POST') {
        bought = true
        return json(202, { ticketId: 't-9', code: 'LAST2345', status: 'pending', eventId: 'e-1', priceCents: 10000 })
      }
      if (url === '/api/public/events/e-1') return json(200, { ...EVENT, availableSeats: bought ? 0 : 1 })
      return undefined
    })
    renderAt('/events/e-1')
    fireEvent.change(await screen.findByTestId('card-number'), { target: { value: CARD } })
    fireEvent.click(screen.getByTestId('buy-button'))
    expect(await screen.findByTestId('sold-out-badge')).toHaveTextContent('Ingressos esgotados')
    expect(screen.getByTestId('purchase-status')).toHaveTextContent('LAST2345')
    expect(screen.queryByTestId('card-number')).not.toBeInTheDocument()
  })

  it('[CT-F03-012] 409 sold_out mostra "Ingressos esgotados"', async () => {
    stubFetch(PARTICIPANT, (url) =>
      url === '/api/me/events/e-1/purchases' ? json(409, { error: 'sold_out', message: 'Ingressos esgotados' }) : undefined,
    )
    renderAt('/events/e-1')
    fireEvent.change(await screen.findByTestId('card-number'), { target: { value: CARD } })
    fireEvent.click(screen.getByTestId('buy-button'))
    expect(await screen.findByTestId('sold-out-badge')).toHaveTextContent('Ingressos esgotados')
    expect(screen.queryByTestId('buy-button')).not.toBeInTheDocument()
  })

  it('[CT-F03-005] 422 mostra mensagem de cartão inválido', async () => {
    stubFetch(PARTICIPANT, (url) =>
      url === '/api/me/events/e-1/purchases' ? json(422, { error: 'invalid_request', message: 'x' }) : undefined,
    )
    renderAt('/events/e-1')
    fireEvent.change(await screen.findByTestId('card-number'), { target: { value: '123' } })
    fireEvent.click(screen.getByTestId('buy-button'))
    expect(await screen.findByTestId('purchase-status')).toHaveTextContent('Número de cartão inválido')
  })

  it('[CT-F03-012] evento sem vagas: "Ingressos esgotados" e nenhum formulário', async () => {
    stubFetch(PARTICIPANT, (url) => (url === '/api/public/events/e-1' ? json(200, { ...EVENT, availableSeats: 0 }) : undefined))
    renderAt('/events/e-1')
    expect(await screen.findByTestId('sold-out-badge')).toHaveTextContent('Ingressos esgotados')
    expect(screen.queryByTestId('card-number')).not.toBeInTheDocument()
  })

  it('[CT-F03-019] visitante vê o convite para entrar, sem formulário', async () => {
    stubFetch(null)
    renderAt('/events/e-1')
    const invite = await screen.findByTestId('purchase-login')
    expect(within(invite).getByRole('link')).toHaveAttribute('href', '/login')
    expect(screen.queryByTestId('card-number')).not.toBeInTheDocument()
  })

  it('organizador não recebe formulário de compra', async () => {
    stubFetch(ORGANIZER)
    renderAt('/events/e-1')
    expect(await screen.findByTestId('purchase-not-participant')).toBeInTheDocument()
    expect(screen.queryByTestId('card-number')).not.toBeInTheDocument()
  })
})

describe('F03 — Meus ingressos', () => {
  const tickets = [
    ['pending', 'Pendente'],
    ['confirmed', 'Confirmado'],
    ['declined', 'Recusado'],
    ['cancelled', 'Cancelado'],
    ['refunded', 'Estornado'],
  ].map(([status], i) => ({
    ticketId: `t-${i}`,
    code: `CODE000${i}`,
    eventId: 'e-1',
    eventName: 'Show A',
    status,
    priceCents: 10000,
    checkedIn: false,
    createdAt: '2026-11-29T10:00:00Z',
  }))

  it('[CT-F03-015] lista evento, rótulo do status em português e código', async () => {
    stubFetch(PARTICIPANT, (url) => (url === '/api/me/tickets' ? json(200, tickets) : undefined))
    renderAt('/me/tickets')
    const rows = await screen.findAllByTestId('ticket-row')
    expect(rows).toHaveLength(5)
    expect(rows.map((r) => within(r).getByTestId('ticket-status').textContent)).toEqual([
      'Pendente',
      'Confirmado',
      'Recusado',
      'Cancelado',
      'Estornado',
    ])
    expect(within(rows[0]).getByTestId('ticket-code')).toHaveTextContent('CODE0000')
    expect(within(rows[0]).getByTestId('ticket-event')).toHaveTextContent('Show A')
  })

  it('lista vazia e link "Meus ingressos" no cabeçalho do participante', async () => {
    stubFetch(PARTICIPANT, (url) => (url === '/api/me/tickets' ? json(200, []) : undefined))
    renderAt('/me/tickets')
    expect(await screen.findByTestId('my-tickets-empty')).toBeInTheDocument()
    expect(await screen.findByTestId('nav-my-tickets')).toHaveAttribute('href', '/me/tickets')
  })

  it('visitante é levado ao login', async () => {
    stubFetch(null)
    renderAt('/me/tickets')
    expect(await screen.findByTestId('login-page')).toBeInTheDocument()
  })

  it('organizador em /me/tickets vê "Acesso negado"', async () => {
    stubFetch(ORGANIZER)
    renderAt('/me/tickets')
    expect(await screen.findByTestId('access-denied')).toBeInTheDocument()
  })
})
