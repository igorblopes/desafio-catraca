import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router'
import { formatCents } from '../../shared/format/money.ts'
import { listMyTickets, TICKET_STATUS_LABELS, type MyTicket } from './ticketsApi.ts'

// "Meus ingressos" (AC-F03-015): evento, rótulo do status e código. A lista vem filtrada pelo
// backend (participant_id = ator da sessão). Sem tempo real: o status muda ao recarregar.
export function MyTicketsPage() {
  const [tickets, setTickets] = useState<MyTicket[] | null>(null)
  const [error, setError] = useState(false)

  const load = useCallback(() => {
    let active = true
    listMyTickets()
      .then((list) => {
        if (active) {
          setError(false)
          setTickets(list)
        }
      })
      .catch(() => active && setError(true))
    return () => {
      active = false
    }
  }, [])

  useEffect(() => load(), [load])

  return (
    <main data-testid="my-tickets-page" className="wide">
      <h1>Meus ingressos</h1>
      <p>
        Pagamentos são processados em segundo plano e podem levar até 40 segundos.{' '}
        <button type="button" onClick={() => load()} data-testid="my-tickets-refresh">
          Atualizar
        </button>
      </p>
      {error && <p role="alert">Não foi possível carregar seus ingressos. Tente novamente.</p>}
      {!error && tickets === null && <p>Carregando…</p>}
      {tickets?.length === 0 && <p data-testid="my-tickets-empty">Você ainda não tem ingressos.</p>}
      {tickets && tickets.length > 0 && (
        <table>
          <thead>
            <tr>
              <th>Evento</th>
              <th>Status</th>
              <th>Código</th>
              <th>Preço pago</th>
            </tr>
          </thead>
          <tbody>
            {tickets.map((ticket) => (
              <tr key={ticket.ticketId} data-testid="ticket-row" data-ticket-id={ticket.ticketId}>
                <td data-testid="ticket-event">
                  <Link to={`/events/${ticket.eventId}`}>{ticket.eventName}</Link>
                </td>
                <td data-testid="ticket-status" data-status={ticket.status}>
                  {TICKET_STATUS_LABELS[ticket.status] ?? ticket.status}
                </td>
                <td data-testid="ticket-code">{ticket.code}</td>
                <td>{formatCents(ticket.priceCents)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </main>
  )
}
