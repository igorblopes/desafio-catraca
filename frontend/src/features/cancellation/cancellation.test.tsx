import { act, fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { AppRoutes } from '../../shared/routing/AppRoutes.tsx'
import { AuthProvider } from '../auth/AuthProvider.tsx'
import '../checkin/registerCheckInSection.ts'
import type { EventStatus, OrganizerEvent } from '../organizer-events/eventsApi.ts'
import './registerCancellationSection.ts'

// Seção de cancelamento na página de gestão (TS-F06-007, parte de componente; XAC-F02-F06-004;
// XAC-F05-F06-003) com o backend simulado no fetch. Posse, elegibilidade e transição dos ingressos
// são do backend (EventCancellationServiceIT, CancellationHttpIT); a jornada real está no E2E.

type Call = { url: string; method: string }

const organizer = { id: 'o-1', name: 'Organizador A', email: 'organizador.a@catraca.test', role: 'organizer' }

let calls: Call[]
let events: Record<string, OrganizerEvent>
let cancelReply: () => Response | Promise<Response>

function event(id: string, status: EventStatus): OrganizerEvent {
  return {
    id,
    organizerId: 'o-1',
    name: `Evento ${id}`,
    startsAt: '2099-03-10T23:00:00Z',
    venue: 'Teatro',
    capacity: 10,
    priceCents: 5000,
    status,
  }
}

function json(status: number, body: unknown) {
  return new Response(JSON.stringify(body), { status })
}

beforeEach(() => {
  calls = []
  events = { 'ev-pub': event('ev-pub', 'published'), 'ev-can': event('ev-can', 'cancelled'), 'ev-draft': event('ev-draft', 'draft') }
  cancelReply = () => {
    events['ev-pub'] = { ...events['ev-pub'], status: 'cancelled' }
    return json(200, { status: 'cancelled', pendingCancelled: 1, confirmedRefunded: 2 })
  }
  vi.stubGlobal(
    'fetch',
    vi.fn(async (url: string, init?: RequestInit) => {
      const method = init?.method ?? 'GET'
      calls.push({ url, method })
      if (url === '/api/auth/me') return json(200, organizer)
      if (/\/cancel$/.test(url)) return cancelReply()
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

const cancelCalls = () => calls.filter((c) => c.url.endsWith('/cancel'))

describe('F06 — seção de cancelamento na página de gestão', () => {
  it('[CT-F06-010][XAC-F02-F06-004] publicado: pede confirmação, cancela e a página relida mostra "Cancelado" sem ações', async () => {
    renderAt('/organizer/events/ev-pub')
    fireEvent.click(await screen.findByTestId('management-action-cancel'))
    expect(cancelCalls()).toHaveLength(0)
    expect(screen.getByTestId('cancel-dialog')).toHaveTextContent('não pode ser desfeita')

    await act(async () => fireEvent.click(screen.getByTestId('cancel-confirm')))

    expect(cancelCalls()).toEqual([{ url: '/api/organizer/events/ev-pub/cancel', method: 'POST' }])
    const status = await screen.findByTestId('management-status')
    expect(status).toHaveTextContent('Cancelado')
    expect(status).toHaveAttribute('data-status', 'cancelled')
    expect(screen.getByTestId('management-message')).toHaveTextContent('2 ingresso(s) confirmado(s) estornado(s)')
    expect(screen.queryByTestId('management-action-cancel')).not.toBeInTheDocument()
    expect(screen.queryByTestId('management-publish')).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Salvar alterações' })).not.toBeInTheDocument()
    // [CT-F06-019][XAC-F05-F06-003] check-in passa a mostrar "Evento cancelado" no lugar do campo.
    expect(screen.getByTestId('checkin-event-cancelled')).toHaveTextContent('Evento cancelado')
    expect(screen.queryByTestId('checkin-code-input')).not.toBeInTheDocument()
  })

  it('"Voltar" fecha a confirmação sem chamar o backend', async () => {
    renderAt('/organizer/events/ev-pub')
    fireEvent.click(await screen.findByTestId('management-action-cancel'))
    fireEvent.click(screen.getByTestId('cancel-abort'))
    expect(screen.queryByTestId('cancel-dialog')).not.toBeInTheDocument()
    expect(screen.getByTestId('management-action-cancel')).toBeInTheDocument()
    expect(cancelCalls()).toHaveLength(0)
  })

  it('duplo clique na confirmação durante o envio manda uma única requisição', async () => {
    let release: (r: Response) => void = () => {}
    cancelReply = () => new Promise<Response>((resolve) => (release = resolve))
    renderAt('/organizer/events/ev-pub')
    fireEvent.click(await screen.findByTestId('management-action-cancel'))
    fireEvent.click(screen.getByTestId('cancel-confirm'))
    expect(screen.getByTestId('cancel-confirm')).toBeDisabled()
    fireEvent.click(screen.getByTestId('cancel-confirm'))
    expect(cancelCalls()).toHaveLength(1)
    events['ev-pub'] = { ...events['ev-pub'], status: 'cancelled' }
    await act(async () => release(json(200, { status: 'cancelled', pendingCancelled: 0, confirmedRefunded: 0 })))
    expect(await screen.findByTestId('management-status')).toHaveTextContent('Cancelado')
  })

  it('409 not_cancellable (cancelado em outra aba): relê o evento e mostra o estado real', async () => {
    cancelReply = () => {
      events['ev-pub'] = { ...events['ev-pub'], status: 'cancelled' }
      return json(409, { error: 'not_cancellable', message: 'Só um evento publicado pode ser cancelado.' })
    }
    renderAt('/organizer/events/ev-pub')
    fireEvent.click(await screen.findByTestId('management-action-cancel'))
    await act(async () => fireEvent.click(screen.getByTestId('cancel-confirm')))
    expect(await screen.findByTestId('management-status')).toHaveTextContent('Cancelado')
    expect(screen.getByTestId('management-message')).toHaveTextContent('já não pode ser cancelado')
  })

  it.each([
    [500, 'Não foi possível cancelar o evento. Nada foi alterado. Tente novamente.'],
    [503, 'Não foi possível cancelar o evento. Nada foi alterado. Tente novamente.'],
    [404, 'Evento não encontrado.'],
  ])('erro HTTP %i: mensagem de falha, evento continua publicado e a ação continua disponível', async (code, text) => {
    cancelReply = () => json(code, { error: 'x', message: 'x' })
    renderAt('/organizer/events/ev-pub')
    fireEvent.click(await screen.findByTestId('management-action-cancel'))
    await act(async () => fireEvent.click(screen.getByTestId('cancel-confirm')))
    expect(await screen.findByTestId('cancel-error')).toHaveTextContent(text)
    expect(screen.getByTestId('management-status')).toHaveTextContent('Publicado')
    expect(screen.getByTestId('management-action-cancel')).toBeInTheDocument()
  })

  it.each(['ev-draft', 'ev-can'])('[R11] %s: sem ação de cancelar', async (id) => {
    renderAt(`/organizer/events/${id}`)
    expect(await screen.findByTestId('management-page')).toBeInTheDocument()
    expect(screen.queryByTestId('management-section-cancellation')).not.toBeInTheDocument()
    expect(screen.queryByTestId('management-action-cancel')).not.toBeInTheDocument()
  })
})
