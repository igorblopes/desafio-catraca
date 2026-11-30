import { act, fireEvent, render, screen, within } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { formatCents } from '../../shared/format/money.ts'
import { AppRoutes } from '../../shared/routing/AppRoutes.tsx'
import { AuthProvider } from '../auth/AuthProvider.tsx'
import '../cancellation/registerCancellationSection.ts'
import type { EventStatus, OrganizerEvent } from '../organizer-events/eventsApi.ts'
import type { EventMetrics } from './dashboardApi.ts'
import './registerDashboardSection.ts'

// Seção "Painel" na página de gestão (TASK-F07-005; parte de componente de AC-F07-001, 011, 016)
// com o backend simulado no fetch. Os números são do backend (DashboardMetricsIT, DashboardHttpIT);
// aqui só se verifica que a tela mostra o que veio, formata a receita e não inventa zeros.

type Call = { url: string; method: string }

const organizer = { id: 'o-1', name: 'Organizador A', email: 'organizador.a@catraca.test', role: 'organizer' }
const LABELS = ['Confirmados', 'Pendentes', 'Check-ins', 'Vagas disponíveis', 'Receita', 'Estornados']

let calls: Call[]
let events: Record<string, OrganizerEvent>
let dashboards: Record<string, () => Response | Promise<Response>>

function event(id: string, status: EventStatus): OrganizerEvent {
  return {
    id,
    organizerId: 'o-1',
    name: `Evento ${id}`,
    startsAt: '2099-03-10T23:00:00Z',
    venue: 'Teatro',
    capacity: 3,
    priceCents: 15000,
    status,
  }
}

function json(status: number, body: unknown) {
  return new Response(JSON.stringify(body), { status })
}

const R350: EventMetrics = { confirmed: 3, pending: 0, checkIns: 1, availableSeats: 0, revenueCents: 35000, refunded: 0 }

beforeEach(() => {
  calls = []
  events = { 'ev-pub': event('ev-pub', 'published'), 'ev-can': event('ev-can', 'cancelled'), 'ev-draft': event('ev-draft', 'draft') }
  dashboards = {
    'ev-pub': () => json(200, R350),
    'ev-can': () => json(200, { confirmed: 0, pending: 0, checkIns: 0, availableSeats: 0, revenueCents: 0, refunded: 3 }),
    'ev-draft': () => json(200, { confirmed: 0, pending: 0, checkIns: 0, availableSeats: 3, revenueCents: 0, refunded: 0 }),
  }
  vi.stubGlobal(
    'fetch',
    vi.fn(async (url: string, init?: RequestInit) => {
      const method = init?.method ?? 'GET'
      calls.push({ url, method })
      if (url === '/api/auth/me') return json(200, organizer)
      const dash = /^\/api\/organizer\/events\/([^/]+)\/dashboard$/.exec(url)
      if (dash) return dashboards[dash[1]]?.() ?? json(404, { error: 'not_found', message: 'Evento não encontrado.' })
      const cancel = /^\/api\/organizer\/events\/([^/]+)\/cancel$/.exec(url)
      if (cancel && events[cancel[1]]) {
        events[cancel[1]] = { ...events[cancel[1]], status: 'cancelled' }
        dashboards[cancel[1]] = () =>
          json(200, { confirmed: 0, pending: 0, checkIns: 0, availableSeats: 0, revenueCents: 0, refunded: 3 })
        return json(200, { status: 'cancelled', pendingCancelled: 0, confirmedRefunded: 3 })
      }
      const match = /^\/api\/organizer\/events\/([^/]+)$/.exec(url)
      const found = match ? events[match[1]] : undefined
      return found ? json(200, found) : json(404, { error: 'not_found', message: 'Evento não encontrado.' })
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

const dashboardCalls = () => calls.filter((c) => c.url.endsWith('/dashboard'))

function value(testId: string) {
  return screen.getByTestId(testId).textContent
}

describe('F07 — painel na página de gestão', () => {
  it('[AC-F07-001][CT-F07-001][R04][R12] seis indicadores com os rótulos exatos, na própria página /organizer/events/:id', async () => {
    renderAt('/organizer/events/ev-pub')
    const section = await screen.findByTestId('management-section-dashboard')
    expect(screen.getByTestId('management-page')).toHaveAttribute('data-event-id', 'ev-pub')
    await within(section).findByTestId('dashboard-metrics')
    expect(within(section).getAllByRole('term').map((t) => t.textContent)).toEqual(LABELS)
    expect(value('metric-confirmed')).toBe('3')
    expect(value('metric-pending')).toBe('0')
    expect(value('metric-checkins')).toBe('1')
    expect(value('metric-available')).toBe('0')
    expect(value('metric-revenue')).toBe('R$ 350,00')
    expect(value('metric-refunded')).toBe('0')
    expect(dashboardCalls()).toEqual([{ url: '/api/organizer/events/ev-pub/dashboard', method: 'GET' }])
  })

  it('[AC-F07-011][CT-F07-005] receita formatada em reais a partir dos centavos do backend', () => {
    expect(formatCents(0)).toBe('R$ 0,00')
    expect(formatCents(10000)).toBe('R$ 100,00')
    expect(formatCents(35000)).toBe('R$ 350,00')
    expect(formatCents(125050)).toBe('R$ 1.250,50')
    expect(formatCents(400000000000)).toBe('R$ 4.000.000.000,00')
  })

  it('[CT-F07-004][R11] evento cancelado continua com o painel: vagas 0, receita R$ 0,00, estornados', async () => {
    renderAt('/organizer/events/ev-can')
    await screen.findByTestId('dashboard-metrics')
    expect(value('metric-available')).toBe('0')
    expect(value('metric-revenue')).toBe('R$ 0,00')
    expect(value('metric-refunded')).toBe('3')
  })

  it('[B-F07-02] rascunho mostra zeros e vagas = lotação (não vazio, null nem NaN)', async () => {
    renderAt('/organizer/events/ev-draft')
    await screen.findByTestId('dashboard-metrics')
    expect(['metric-confirmed', 'metric-pending', 'metric-checkins', 'metric-refunded'].map(value)).toEqual(['0', '0', '0', '0'])
    expect(value('metric-available')).toBe('3')
    expect(value('metric-revenue')).toBe('R$ 0,00')
    expect(screen.getByTestId('dashboard-metrics').textContent).not.toMatch(/NaN|null|undefined/)
  })

  it.each([500, 503])('[etapa 9.16] falha HTTP %i mostra erro e nenhum número (não vira painel zerado)', async (status) => {
    dashboards['ev-pub'] = () => json(status, { error: 'x', message: 'x' })
    renderAt('/organizer/events/ev-pub')
    expect(await screen.findByTestId('dashboard-error')).toHaveTextContent('Não foi possível carregar os indicadores.')
    expect(screen.queryByTestId('dashboard-metrics')).not.toBeInTheDocument()
    expect(screen.queryByTestId('metric-revenue')).not.toBeInTheDocument()
  })

  it('[CT-F07-006][R13] 404 no painel: "Evento não encontrado." sem números', async () => {
    dashboards['ev-pub'] = () => json(404, { error: 'not_found', message: 'Evento não encontrado.' })
    renderAt('/organizer/events/ev-pub')
    expect(await screen.findByTestId('dashboard-error')).toHaveTextContent('Evento não encontrado.')
    expect(screen.queryByTestId('dashboard-metrics')).not.toBeInTheDocument()
  })

  it('[CT-F02-012][R13] evento alheio (404 no GET do evento): nem a seção nem a consulta do painel', async () => {
    renderAt('/organizer/events/ev-de-outro')
    expect(await screen.findByTestId('management-not-found')).toBeInTheDocument()
    expect(screen.queryByTestId('management-section-dashboard')).not.toBeInTheDocument()
    expect(dashboardCalls()).toHaveLength(0)
  })

  it('[AC-F07-016][CT-F07-009] "Atualizar indicadores" lê de novo e mostra o valor novo', async () => {
    renderAt('/organizer/events/ev-pub')
    await screen.findByTestId('dashboard-metrics')
    dashboards['ev-pub'] = () => json(200, { ...R350, checkIns: 2 })
    await act(async () => fireEvent.click(screen.getByTestId('dashboard-refresh')))
    expect(value('metric-checkins')).toBe('2')
    expect(dashboardCalls()).toHaveLength(2)
  })

  it('[XAC-F06-F07-001] depois de cancelar pela página, o painel é relido (vagas 0, receita R$ 0,00)', async () => {
    renderAt('/organizer/events/ev-pub')
    await screen.findByTestId('dashboard-metrics')
    expect(value('metric-revenue')).toBe('R$ 350,00')
    fireEvent.click(await screen.findByTestId('management-action-cancel'))
    fireEvent.click(await screen.findByTestId('cancel-confirm'))
    expect(await screen.findByText('R$ 0,00')).toBeInTheDocument()
    expect(value('metric-available')).toBe('0')
    expect(value('metric-refunded')).toBe('3')
    expect(dashboardCalls().length).toBeGreaterThanOrEqual(2)
  })
})
