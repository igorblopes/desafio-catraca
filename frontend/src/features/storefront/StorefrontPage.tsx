import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { formatDateTime } from '../../shared/format/dateTime.ts'
import { formatCents } from '../../shared/format/money.ts'
import { Availability } from './Availability.tsx'
import { listPublicEvents, type PublicEvent } from './storefrontApi.ts'

// Vitrine pública (B-F02-06): só o que o backend lista (publicados e não cancelados, inclusive
// esgotados). Nenhuma filtragem nem cálculo de vagas aqui. A compra entra com a F03.
export function StorefrontPage() {
  const [events, setEvents] = useState<PublicEvent[] | null>(null)
  const [error, setError] = useState(false)

  useEffect(() => {
    let active = true
    listPublicEvents()
      .then((list) => active && setEvents(list))
      .catch(() => active && setError(true))
    return () => {
      active = false
    }
  }, [])

  return (
    <main data-testid="storefront-page" className="wide">
      <h1>Eventos</h1>
      {error && <p role="alert">Não foi possível carregar os eventos. Tente novamente.</p>}
      {!error && events === null && <p>Carregando…</p>}
      {events?.length === 0 && <p data-testid="storefront-empty">Nenhum evento à venda no momento.</p>}
      {events && events.length > 0 && (
        <ul className="event-list">
          {events.map((event) => (
            <li key={event.id} className="event-card" data-testid="event-card" data-event-id={event.id}>
              <h2>
                <Link to={`/events/${event.id}`}>{event.name}</Link>
              </h2>
              <p>
                {formatDateTime(event.startsAt)} · {event.venue}
              </p>
              <p data-testid="event-price">{formatCents(event.priceCents)}</p>
              <Availability availableSeats={event.availableSeats} />
            </li>
          ))}
        </ul>
      )}
    </main>
  )
}
