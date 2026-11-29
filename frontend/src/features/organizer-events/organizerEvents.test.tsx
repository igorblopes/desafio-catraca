import { fireEvent, render, screen, within } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { AppRoutes } from '../../shared/routing/AppRoutes.tsx'
import { AuthProvider } from '../auth/AuthProvider.tsx'
import type { OrganizerEvent } from './eventsApi.ts'
import { registerManagementSection, sectionsFor, unregisterManagementSection } from './managementSections.ts'

// Telas do organizador (TS-F02-006, TS-F02-007) com o backend simulado no fetch. A posse real é
// verificada no backend (EventManagementIT) e nos E2E.

type Call = { url: string; method: string; body: unknown }

const organizer = { id: 'o-1', name: 'Organizador A', email: 'organizador.a@catraca.test', role: 'organizer' }
const participant = { id: 'p-1', name: 'Paula', email: 'paula@example.com', role: 'participant' }

let calls: Call[]
let me: object | null
let stored: Record<string, OrganizerEvent>

function draft(id: string, overrides: Partial<OrganizerEvent> = {}): OrganizerEvent {
  return {
    id,
    organizerId: 'o-1',
    name: `Evento ${id}`,
    startsAt: '2027-03-10T23:00:00Z',
    venue: 'Teatro',
    capacity: 2,
    priceCents: 10000,
    status: 'draft',
    ...overrides,
  }
}

function json(status: number, body: unknown) {
  return new Response(body === null ? null : JSON.stringify(body), { status })
}

beforeEach(() => {
  calls = []
  me = organizer
  stored = { 'ev-1': draft('ev-1'), 'ev-2': draft('ev-2', { status: 'published', name: 'Publicado' }) }
  vi.stubGlobal(
    'fetch',
    vi.fn(async (url: string, init?: RequestInit) => {
      const method = init?.method ?? 'GET'
      const body = init?.body ? JSON.parse(String(init.body)) : undefined
      calls.push({ url, method, body })
      if (url === '/api/auth/me') return me ? json(200, me) : json(401, { error: 'unauthorized', message: 'x' })
      if (url === '/api/organizer/events' && method === 'GET') return json(200, Object.values(stored))
      if (url === '/api/organizer/events' && method === 'POST') {
        const created = draft('ev-new', { ...body })
        stored['ev-new'] = created
        return json(201, created)
      }
      const match = /^\/api\/organizer\/events\/([^/]+)(\/publish)?$/.exec(url)
      const event = match ? stored[match[1]] : undefined
      if (!match || !event) return json(404, { error: 'not_found', message: 'Evento não encontrado.' })
      if (match[2]) {
        if (event.status !== 'draft') return json(409, { error: 'invalid_transition', message: 'O evento já está publicado.' })
        stored[event.id] = { ...event, status: 'published' }
        return json(200, stored[event.id])
      }
      if (method === 'PUT') {
        stored[event.id] = { ...event, ...body }
        return json(200, stored[event.id])
      }
      return json(200, event)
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

function type(testId: string, value: string) {
  fireEvent.change(screen.getByTestId(testId), { target: { value } })
}

function fillValid() {
  type('event-name', 'Workshop')
  type('event-starts-at', '2099-05-10T19:30')
  type('event-venue', 'Sala 1')
  type('event-capacity', '2')
  type('event-price-input', '100,00')
}

describe('F02 — área do organizador', () => {
  it('[B-F02-04] "Meus eventos" lista o que o backend devolve, com status e link para a gestão', async () => {
    renderAt('/organizer/events')
    const rows = await screen.findAllByTestId('organizer-event-row')
    expect(rows).toHaveLength(2)
    expect(within(rows[0]).getByRole('link', { name: 'Evento ev-1' })).toHaveAttribute('href', '/organizer/events/ev-1')
    expect(within(rows[0]).getByTestId('organizer-event-status')).toHaveTextContent('Rascunho')
    expect(within(rows[1]).getByTestId('organizer-event-status')).toHaveTextContent('Publicado')
    expect(within(rows[0]).getByText('R$ 100,00')).toBeInTheDocument()
  })

  it('[B-F02-01] criação envia só os campos editáveis, com preço em centavos e data em UTC', async () => {
    renderAt('/organizer/events/new')
    await screen.findByTestId('new-event-page')
    fillValid()
    fireEvent.click(screen.getByTestId('event-submit'))

    expect(await screen.findByTestId('management-page')).toBeInTheDocument()
    const post = calls.find((c) => c.url === '/api/organizer/events' && c.method === 'POST')
    const body = post?.body as Record<string, unknown>
    expect(Object.keys(body).sort()).toEqual(['capacity', 'name', 'priceCents', 'startsAt', 'venue'])
    expect(body).toMatchObject({ name: 'Workshop', venue: 'Sala 1', capacity: 2, priceCents: 10000 })
    expect(body.startsAt).toBe(new Date('2099-05-10T19:30').toISOString())
    expect(screen.getByTestId('management-status')).toHaveTextContent('Rascunho')
  })

  it('[CT-F02-003] data passada, lotação 0 e preço inválido são apontados antes de chamar o backend', async () => {
    renderAt('/organizer/events/new')
    await screen.findByTestId('new-event-page')
    fillValid()
    type('event-starts-at', '2000-01-01T10:00')
    type('event-capacity', '0')
    type('event-price-input', '10,999')
    fireEvent.click(screen.getByTestId('event-submit'))
    const error = screen.getByTestId('event-form-error')
    expect(error).toHaveTextContent('A data de início precisa estar no futuro.')
    expect(error).toHaveTextContent('no mínimo 1')
    expect(error).toHaveTextContent('preço maior que zero')
    expect(calls.some((c) => c.method === 'POST')).toBe(false)
  })

  it('[CT-F02-008][TS-F02-006] gestão por URL: status, edição na própria página e publicar só em rascunho', async () => {
    renderAt('/organizer/events/ev-1')
    expect(await screen.findByTestId('management-status')).toHaveTextContent('Rascunho')
    expect(screen.getByTestId('event-form')).toBeInTheDocument()

    type('event-price-input', '150,00')
    fireEvent.click(screen.getByTestId('event-submit'))
    expect(await screen.findByTestId('management-message')).toHaveTextContent('Alterações salvas.')
    expect(screen.getByTestId('management-price')).toHaveTextContent('R$ 150,00')
    const put = calls.find((c) => c.method === 'PUT')
    expect(put?.url).toBe('/api/organizer/events/ev-1')
    expect(put?.body).toMatchObject({ priceCents: 15000 })

    fireEvent.click(screen.getByTestId('management-publish'))
    expect(await screen.findByText('Evento publicado. Ele já aparece na vitrine.')).toBeInTheDocument()
    expect(screen.getByTestId('management-status')).toHaveTextContent('Publicado')
    expect(screen.queryByTestId('management-publish')).not.toBeInTheDocument()
  })

  it('[CT-F02-012] evento alheio ou inexistente (404) mostra "Evento não encontrado" sem dados', async () => {
    renderAt('/organizer/events/de-outro-organizador')
    expect(await screen.findByRole('heading', { name: 'Evento não encontrado' })).toBeInTheDocument()
    expect(screen.queryByTestId('management-status')).not.toBeInTheDocument()
    expect(screen.queryByTestId('event-form')).not.toBeInTheDocument()
  })

  it('[CT-F02-013] participante vê "Acesso negado" na área do organizador', async () => {
    me = participant
    renderAt('/organizer/events/ev-1')
    expect(await screen.findByRole('heading', { name: 'Acesso negado' })).toBeInTheDocument()
    expect(calls.some((c) => c.url.startsWith('/api/organizer/'))).toBe(false)
  })

  it('[CT-F02-013] visitante é levado ao login', async () => {
    me = null
    renderAt('/organizer/events')
    expect(await screen.findByTestId('login-page')).toBeInTheDocument()
  })
})

describe('F02 — pontos de extensão da página de gestão (CAP-F02-005)', () => {
  afterEach(() => {
    unregisterManagementSection('teste-extensao')
    unregisterManagementSection('so-publicado')
  })

  it('[TS-F02-007][CT-F02-014] seção registrada aparece na página sem editá-la, conforme o status', async () => {
    registerManagementSection({
      id: 'teste-extensao',
      order: 20,
      visibleWhen: () => true,
      Component: ({ eventId, status }) => <p>Seção de teste para {eventId} ({status})</p>,
    })
    registerManagementSection({
      id: 'so-publicado',
      order: 10,
      visibleWhen: (s) => s === 'published',
      Component: () => <p>Só publicado</p>,
    })
    expect(sectionsFor('published').map((s) => s.id)).toEqual(['so-publicado', 'teste-extensao'])
    expect(sectionsFor('draft').map((s) => s.id)).toEqual(['teste-extensao'])

    renderAt('/organizer/events/ev-1')
    expect(await screen.findByTestId('management-section-teste-extensao')).toHaveTextContent(
      'Seção de teste para ev-1 (draft)',
    )
    expect(screen.queryByTestId('management-section-so-publicado')).not.toBeInTheDocument()
  })

  it('[CT-F02-014] a área do organizador não importa módulos de check-in, cancelamento ou painel', () => {
    const sources = import.meta.glob<string>('./*.{ts,tsx}', { query: '?raw', import: 'default', eager: true })
    expect(Object.keys(sources)).toContain('./EventManagementPage.tsx')
    for (const [file, source] of Object.entries(sources)) {
      expect(source, file).not.toMatch(/from '[^']*(checkin|cancellation|dashboard)[^']*'/)
    }
  })

  it('[CAP-F02-005] id de seção inválido é recusado', () => {
    expect(() =>
      registerManagementSection({ id: 'Com Espaço', order: 1, visibleWhen: () => true, Component: () => null }),
    ).toThrow()
  })
})
