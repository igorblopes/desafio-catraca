import { useState, type FormEvent } from 'react'
import { Link, useLocation } from 'react-router'
import { ApiError } from '../../shared/api/httpClient.ts'
import { useAuth } from '../auth/authContext.ts'
import { purchaseTicket, TICKET_STATUS_LABELS, type PurchaseAccepted } from '../tickets/ticketsApi.ts'

type Result =
  | { kind: 'idle' }
  | { kind: 'accepted'; ticket: PurchaseAccepted }
  | { kind: 'sold-out' }
  | { kind: 'error'; message: string }

// Compra de UM ingresso pela vitrine (F03). Quem decide validade do cartão, vagas e preço é o
// backend; a tela só envia o número e mostra o resultado. O número nunca é guardado nem logado.
// Fica montado mesmo depois que as vagas acabam, para que o resultado da compra que levou a última
// vaga continue visível; só o formulário some quando o evento está esgotado.
export function PurchaseForm({
  eventId,
  soldOut,
  onChange,
}: {
  eventId: string
  soldOut: boolean
  onChange: (soldOut: boolean) => void
}) {
  const { account } = useAuth()
  const location = useLocation()
  const [card, setCard] = useState('')
  const [busy, setBusy] = useState(false)
  const [result, setResult] = useState<Result>({ kind: 'idle' })

  if (soldOut && result.kind !== 'accepted') {
    return null
  }
  if (!account) {
    return (
      <p data-testid="purchase-login">
        <Link to="/login" state={{ from: location.pathname }}>
          Entre como participante para comprar
        </Link>
      </p>
    )
  }
  if (account.role !== 'participant') {
    return <p data-testid="purchase-not-participant">Compras são feitas por contas de participante.</p>
  }

  async function handleSubmit(e: FormEvent) {
    e.preventDefault()
    if (busy) return
    setBusy(true)
    setResult({ kind: 'idle' })
    try {
      const ticket = await purchaseTicket(eventId, card)
      setCard('')
      setResult({ kind: 'accepted', ticket })
      onChange(false)
    } catch (err) {
      if (err instanceof ApiError && err.status === 409 && err.code === 'sold_out') {
        setResult({ kind: 'sold-out' })
        onChange(true)
      } else if (err instanceof ApiError && err.status === 422) {
        setResult({ kind: 'error', message: 'Número de cartão inválido: informe exatamente 16 dígitos.' })
      } else if (err instanceof ApiError && err.status === 404) {
        setResult({ kind: 'error', message: 'Este evento não está disponível para compra.' })
      } else {
        setResult({ kind: 'error', message: 'Não foi possível concluir a compra. Tente novamente.' })
      }
    } finally {
      setBusy(false)
    }
  }

  return (
    <section aria-label="Comprar ingresso" data-testid="purchase-section">
      {!soldOut && (
      <form onSubmit={handleSubmit} noValidate>
        <label>
          Número do cartão (16 dígitos)
          <input
            data-testid="card-number"
            name="cardNumber"
            inputMode="numeric"
            autoComplete="off"
            maxLength={19}
            value={card}
            onChange={(e) => setCard(e.target.value)}
            required
          />
        </label>
        <button type="submit" data-testid="buy-button" disabled={busy}>
          {busy ? 'Enviando…' : 'Comprar 1 ingresso'}
        </button>
      </form>
      )}
      {result.kind === 'accepted' && (
        <p data-testid="purchase-status" role="status">
          Compra registrada: ingresso <strong data-testid="purchase-code">{result.ticket.code}</strong>{' '}
          <span data-testid="purchase-ticket-status">{TICKET_STATUS_LABELS[result.ticket.status]}</span>. O pagamento é
          processado em segundo plano; acompanhe em <Link to="/me/tickets">Meus ingressos</Link>.
        </p>
      )}
      {result.kind === 'sold-out' && (
        <p data-testid="purchase-status" role="alert" className="sold-out">
          Ingressos esgotados
        </p>
      )}
      {result.kind === 'error' && (
        <p data-testid="purchase-status" role="alert">
          {result.message}
        </p>
      )}
    </section>
  )
}
