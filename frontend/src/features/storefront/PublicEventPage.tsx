import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router'
import { ApiError } from '../../shared/api/httpClient.ts'
import { formatDateTime } from '../../shared/format/dateTime.ts'
import { formatCents } from '../../shared/format/money.ts'
import { Availability } from './Availability.tsx'
import { PurchaseForm } from './PurchaseForm.tsx'
import { getPublicEvent, type PublicEvent } from './storefrontApi.ts'

type State = { kind: 'loading' } | { kind: 'found'; event: PublicEvent } | { kind: 'not-found' } | { kind: 'error' }

// Detalhe público (B-F02-07): rascunho, cancelado e inexistente são "não encontrado" (404 no backend).
// F03: formulário de compra quando há vagas; "Ingressos esgotados" quando não há (ou o backend responde 409).
export function PublicEventPage() {
  const { eventId = '' } = useParams()
  const [state, setState] = useState<State>({ kind: 'loading' })

  useEffect(() => {
    let active = true
    getPublicEvent(eventId)
      .then((event) => active && setState({ kind: 'found', event }))
      .catch((e: unknown) =>
        active && setState(e instanceof ApiError && e.status === 404 ? { kind: 'not-found' } : { kind: 'error' }),
      )
    return () => {
      active = false
    }
  }, [eventId])

  if (state.kind === 'loading') {
    return (
      <main>
        <p>Carregando…</p>
      </main>
    )
  }
  if (state.kind !== 'found') {
    return (
      <main data-testid="public-event-not-found">
        <h1>{state.kind === 'not-found' ? 'Evento não encontrado' : 'Não foi possível carregar o evento'}</h1>
        <p>
          <Link to="/">Voltar para a vitrine</Link>
        </p>
      </main>
    )
  }
  const { event } = state
  return (
    <main data-testid="public-event-page">
      <h1>{event.name}</h1>
      <p>
        {formatDateTime(event.startsAt)} · {event.venue}
      </p>
      <p data-testid="event-price">{formatCents(event.priceCents)}</p>
      <Availability availableSeats={event.availableSeats} />
      {event.availableSeats > 0 && (
        <PurchaseForm
          eventId={event.id}
          onChange={(soldOut) =>
            soldOut
              ? setState({ kind: 'found', event: { ...event, availableSeats: 0 } })
              : getPublicEvent(event.id)
                  .then((fresh) => setState({ kind: 'found', event: fresh }))
                  .catch(() => undefined)
          }
        />
      )}
      <p>
        <Link to="/">Voltar para a vitrine</Link>
      </p>
    </main>
  )
}
