import { act, fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { AppRoutes } from '../../shared/routing/AppRoutes.tsx'
import { AuthProvider } from '../auth/AuthProvider.tsx'
import type { EventStatus, OrganizerEvent } from '../organizer-events/eventsApi.ts'
import type { CheckInResponse } from './checkinApi.ts'
import './registerCheckInSection.ts'

// Seção de check-in na página de gestão (TS-F05-005, parte de componente; AC-F05-013) com o
// backend simulado no fetch. A precedência, a posse e o uso único são do backend (CheckInRulesTest,
// CheckInServiceIT, CheckInHttpIT, CheckInConcurrencyIT) e a jornada real está no E2E.

type Call = { url: string; method: string; body: unknown }

const organizer = { id: 'o-1', name: 'Organizador A', email: 'organizador.a@catraca.test', role: 'organizer' }

const MESSAGES: CheckInResponse[] = [
  { outcome: 'INVALID_FOR_EVENT', message: 'Ingresso inválido para este evento' },
  { outcome: 'EVENT_CANCELLED', message: 'Evento cancelado' },
  { outcome: 'NOT_CONFIRMED', message: 'Ingresso não confirmado' },
  { outcome: 'ALREADY_USED', message: 'Ingresso já utilizado' },
  { outcome: 'ENTRY_ALLOWED', message: 'Entrada liberada' },
]

let calls: Call[]
let events: Record<string, OrganizerEvent>
let reply: () => Response | Promise<Response>

function event(id: string, status: EventStatus): OrganizerEvent {
  return {
    id,
    organizerId: 'o-1',
    name: `Evento ${id}`,
    startsAt: '2099-03-10T23:00:00Z',
    venue: 'Teatro',
    capacity: 10,
    priceCents: 10000,
    status,
  }
}

function json(status: number, body: unknown) {
  return new Response(JSON.stringify(body), { status })
}

beforeEach(() => {
  calls = []
  events = { 'ev-pub': event('ev-pub', 'published'), 'ev-can': event('ev-can', 'cancelled'), 'ev-draft': event('ev-draft', 'draft') }
  reply = () => json(200, MESSAGES[4])
  vi.stubGlobal(
    'fetch',
    vi.fn(async (url: string, init?: RequestInit) => {
      const method = init?.method ?? 'GET'
      calls.push({ url, method, body: init?.body ? JSON.parse(String(init.body)) : undefined })
      if (url === '/api/auth/me') return json(200, organizer)
      if (/\/check-ins$/.test(url)) return reply()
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

async function submit(code: string) {
  fireEvent.change(await screen.findByTestId('checkin-code-input'), { target: { value: code } })
  fireEvent.click(screen.getByTestId('checkin-submit'))
}

const checkInCalls = () => calls.filter((c) => c.url.endsWith('/check-ins'))

describe('F05 — seção de check-in na página de gestão', () => {
  it('[AC-F05-013][R04] fica na própria página de gestão /organizer/events/:id e envia só o código para o evento da página', async () => {
    renderAt('/organizer/events/ev-pub')
    expect(await screen.findByTestId('management-section-checkin')).toBeInTheDocument()
    expect(screen.getByTestId('management-page')).toHaveAttribute('data-event-id', 'ev-pub')
    await submit('  k7q2m9xa ')
    expect(await screen.findByTestId('checkin-message')).toHaveTextContent('Entrada liberada')
    expect(checkInCalls()).toEqual([
      { url: '/api/organizer/events/ev-pub/check-ins', method: 'POST', body: { code: 'k7q2m9xa' } },
    ])
  })

  it.each(MESSAGES)('[CT-F05-011][R10] mostra a mensagem literal da resposta: $message', async ({ outcome, message }) => {
    reply = () => json(200, { outcome, message })
    renderAt('/organizer/events/ev-pub')
    await submit('K7Q2M9XA')
    const shown = await screen.findByTestId('checkin-message')
    expect(shown.textContent).toBe(message)
    expect(shown).toHaveAttribute('data-outcome', outcome)
  })

  it('[CT-F05-011] evento cancelado: "Evento cancelado" no lugar do campo (alternativa do brief)', async () => {
    renderAt('/organizer/events/ev-can')
    expect((await screen.findByTestId('checkin-event-cancelled')).textContent).toBe('Evento cancelado')
    expect(screen.queryByTestId('checkin-code-input')).not.toBeInTheDocument()
    expect(screen.queryByTestId('checkin-submit')).not.toBeInTheDocument()
  })

  it('[B-F05-02] rascunho não tem seção de check-in', async () => {
    renderAt('/organizer/events/ev-draft')
    expect(await screen.findByTestId('management-page')).toBeInTheDocument()
    expect(screen.queryByTestId('management-section-checkin')).not.toBeInTheDocument()
  })

  it('[etapa 8.23] duplo clique durante o envio manda uma única requisição', async () => {
    let release: (r: Response) => void = () => {}
    reply = () => new Promise<Response>((resolve) => (release = resolve))
    renderAt('/organizer/events/ev-pub')
    await submit('K7Q2M9XA')
    expect(screen.getByTestId('checkin-submit')).toBeDisabled()
    fireEvent.click(screen.getByTestId('checkin-submit'))
    fireEvent.submit(screen.getByTestId('checkin-submit').closest('form')!)
    expect(checkInCalls()).toHaveLength(1)
    await act(async () => release(json(200, MESSAGES[4])))
    expect(await screen.findByTestId('checkin-message')).toHaveTextContent('Entrada liberada')
    expect(screen.getByTestId('checkin-submit')).not.toBeDisabled()
  })

  it('[etapa 8.20] código em branco não chama o backend', async () => {
    renderAt('/organizer/events/ev-pub')
    await submit('   ')
    expect(await screen.findByTestId('checkin-error')).toHaveTextContent('Informe o código do ingresso.')
    expect(checkInCalls()).toHaveLength(0)
  })

  it.each([
    [422, 'Informe o código do ingresso (até 32 caracteres).'],
    [404, 'Evento não encontrado.'],
    [500, 'Não foi possível registrar o check-in. Tente novamente.'],
    [503, 'Não foi possível registrar o check-in. Tente novamente.'],
  ])('[etapa 8.20] erro HTTP %i não vira mensagem da R10', async (status, text) => {
    reply = () => json(status, { error: 'x', message: 'x' })
    renderAt('/organizer/events/ev-pub')
    await submit('K7Q2M9XA')
    expect(await screen.findByTestId('checkin-error')).toHaveTextContent(text)
    expect(screen.queryByTestId('checkin-message')).not.toBeInTheDocument()
  })

  it('[CT-F02-012] evento alheio (404 no GET) não mostra a seção nem dados', async () => {
    renderAt('/organizer/events/ev-de-outro')
    expect(await screen.findByTestId('management-not-found')).toBeInTheDocument()
    expect(screen.queryByTestId('checkin-code-input')).not.toBeInTheDocument()
  })
})

// CT-F05-013 (CHG-012, W7): depois de cada resposta da R10 a tela identifica o código verificado
// (normalizado como o backend o lê: trim + maiúsculas) e devolve o foco ao campo vazio.
describe('F05 — código verificado e foco para o próximo ingresso (W7)', () => {
  it.each(MESSAGES.filter((m) => m.outcome !== 'EVENT_CANCELLED'))(
    '[CT-F05-013] $outcome: mensagem literal intacta, código verificado à parte e foco no campo',
    async ({ outcome, message }) => {
      reply = () => json(200, { outcome, message })
      renderAt('/organizer/events/ev-pub')
      await submit('  k7q2m9xa ')
      const shown = await screen.findByTestId('checkin-message')
      expect(shown.textContent).toBe(message)
      expect(screen.getByTestId('checkin-checked-code').textContent).toContain('K7Q2M9XA')
      const input = screen.getByTestId('checkin-code-input')
      expect(input).toHaveValue('')
      expect(input).toHaveFocus()
    },
  )

  it('[CT-F05-013] cada resposta mostra o código do envio correspondente', async () => {
    renderAt('/organizer/events/ev-pub')
    await submit('AAAA1111')
    expect((await screen.findByTestId('checkin-checked-code')).textContent).toContain('AAAA1111')
    reply = () => json(200, MESSAGES[3])
    await submit('bbbb2222')
    await screen.findByText('Ingresso já utilizado')
    expect(screen.getByTestId('checkin-checked-code').textContent).toContain('BBBB2222')
    expect(screen.getByTestId('checkin-checked-code').textContent).not.toContain('AAAA1111')
  })

  // Regressão (CI run 48185486778): o foco era devolvido num useEffect, que o React roda depois do
  // commit; numa máquina lenta a mensagem já estava na tela e o foco ainda no <body>. O observador
  // registra o elemento focado no instante exato em que a mensagem é inserida no DOM.
  it('[CT-F05-013] o foco já está no campo quando a mensagem aparece (mesmo commit)', async () => {
    let focusedWhenShown: Element | null | undefined
    const observer = new MutationObserver(() => {
      if (focusedWhenShown === undefined && screen.queryByTestId('checkin-message')) {
        focusedWhenShown = document.activeElement
      }
    })
    observer.observe(document.body, { childList: true, subtree: true })
    try {
      renderAt('/organizer/events/ev-pub')
      await submit('K7Q2M9XA')
      await screen.findByTestId('checkin-message')
    } finally {
      observer.disconnect()
    }
    expect(focusedWhenShown).toBe(screen.getByTestId('checkin-code-input'))
  })

  it('[CT-F05-013] erro técnico ou de validação não mostra código verificado', async () => {
    reply = () => json(500, { error: 'internal' })
    renderAt('/organizer/events/ev-pub')
    await submit('K7Q2M9XA')
    expect(await screen.findByTestId('checkin-error')).toBeInTheDocument()
    expect(screen.queryByTestId('checkin-checked-code')).not.toBeInTheDocument()
    expect(screen.getByTestId('checkin-code-input')).toHaveFocus()
  })
})
