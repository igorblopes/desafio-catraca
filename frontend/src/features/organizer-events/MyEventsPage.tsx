import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { formatDateTime } from '../../shared/format/dateTime.ts'
import { formatCents } from '../../shared/format/money.ts'
import { listMyEvents, STATUS_LABELS, type OrganizerEvent } from './eventsApi.ts'

// "Meus eventos" (B-F02-04): a lista vem filtrada pelo backend (organizer_id = ator da sessão).
export function MyEventsPage() {
  const [events, setEvents] = useState<OrganizerEvent[] | null>(null)
  const [error, setError] = useState(false)

  useEffect(() => {
    let active = true
    listMyEvents()
      .then((list) => active && setEvents(list))
      .catch(() => active && setError(true))
    return () => {
      active = false
    }
  }, [])

  return (
    <main data-testid="my-events-page" className="wide">
      <h1>Meus eventos</h1>
      <p>
        <Link to="/organizer/events/new" data-testid="new-event-link">
          Criar evento
        </Link>
      </p>
      {error && <p role="alert">Não foi possível carregar seus eventos. Tente novamente.</p>}
      {!error && events === null && <p>Carregando…</p>}
      {events?.length === 0 && <p data-testid="my-events-empty">Você ainda não criou eventos.</p>}
      {events && events.length > 0 && (
        <table>
          <thead>
            <tr>
              <th>Nome</th>
              <th>Início</th>
              <th>Local</th>
              <th>Lotação</th>
              <th>Preço</th>
              <th>Status</th>
            </tr>
          </thead>
          <tbody>
            {events.map((event) => (
              <tr key={event.id} data-testid="organizer-event-row" data-event-id={event.id}>
                <td>
                  <Link to={`/organizer/events/${event.id}`}>{event.name}</Link>
                </td>
                <td>{formatDateTime(event.startsAt)}</td>
                <td>{event.venue}</td>
                <td>{event.capacity}</td>
                <td>{formatCents(event.priceCents)}</td>
                <td data-testid="organizer-event-status">{STATUS_LABELS[event.status]}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </main>
  )
}
