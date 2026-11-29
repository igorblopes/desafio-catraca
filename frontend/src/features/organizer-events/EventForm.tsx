import { useState, type FormEvent } from 'react'
import { ApiError } from '../../shared/api/httpClient.ts'
import { isoToLocalInput, localInputToIso } from '../../shared/format/dateTime.ts'
import { centsToReaisInput, parseReaisToCents } from '../../shared/format/money.ts'
import type { EventPayload, OrganizerEvent } from './eventsApi.ts'

const NAME_MAX = 120
const VENUE_MAX = 200

type Props = {
  initial?: OrganizerEvent
  submitLabel: string
  disabled?: boolean
  onSubmit: (payload: EventPayload) => Promise<void>
}

// Formulário de criação e edição (B-F02-01, B-F02-02). A validação aqui é só conveniência: as
// mesmas regras são aplicadas no backend, que é quem decide (422 com os campos inválidos).
export function EventForm({ initial, submitLabel, disabled = false, onSubmit }: Props) {
  const [name, setName] = useState(initial?.name ?? '')
  const [startsAt, setStartsAt] = useState(initial ? isoToLocalInput(initial.startsAt) : '')
  const [venue, setVenue] = useState(initial?.venue ?? '')
  const [capacity, setCapacity] = useState(initial ? String(initial.capacity) : '')
  const [price, setPrice] = useState(initial ? centsToReaisInput(initial.priceCents) : '')
  const [errors, setErrors] = useState<string[]>([])
  const [submitting, setSubmitting] = useState(false)

  function validate(): { payload: EventPayload | null; problems: string[] } {
    const problems: string[] = []
    const trimmedName = name.trim()
    if (!trimmedName || trimmedName.length > NAME_MAX) problems.push(`Informe o nome (até ${NAME_MAX} caracteres).`)
    const iso = localInputToIso(startsAt)
    if (!iso) problems.push('Informe a data e a hora de início.')
    else if (new Date(iso).getTime() <= Date.now()) problems.push('A data de início precisa estar no futuro.')
    const trimmedVenue = venue.trim()
    if (!trimmedVenue || trimmedVenue.length > VENUE_MAX) problems.push(`Informe o local (até ${VENUE_MAX} caracteres).`)
    const cap = /^\d+$/.test(capacity.trim()) ? Number(capacity.trim()) : NaN
    if (!Number.isSafeInteger(cap) || cap < 1) problems.push('A lotação deve ser um número inteiro de no mínimo 1.')
    const cents = parseReaisToCents(price)
    if (cents === null || cents <= 0) problems.push('Informe um preço maior que zero, em reais (ex.: 100,00).')
    if (problems.length > 0 || !iso || cents === null) return { payload: null, problems }
    return { payload: { name: trimmedName, startsAt: iso, venue: trimmedVenue, capacity: cap, priceCents: cents }, problems }
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const { payload, problems } = validate()
    setErrors(problems)
    if (!payload) return
    setSubmitting(true)
    try {
      await onSubmit(payload)
    } catch (err) {
      setErrors([err instanceof ApiError ? err.message : 'Não foi possível salvar. Tente novamente.'])
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <form onSubmit={handleSubmit} noValidate aria-label={submitLabel} data-testid="event-form">
      <fieldset disabled={disabled || submitting}>
        <label>
          Nome
          <input value={name} maxLength={NAME_MAX} onChange={(e) => setName(e.target.value)} data-testid="event-name" />
        </label>
        <label>
          Data e hora de início
          <input
            type="datetime-local"
            value={startsAt}
            onChange={(e) => setStartsAt(e.target.value)}
            data-testid="event-starts-at"
          />
        </label>
        <label>
          Local
          <input value={venue} maxLength={VENUE_MAX} onChange={(e) => setVenue(e.target.value)} data-testid="event-venue" />
        </label>
        <label>
          Lotação
          <input
            type="number"
            min={1}
            step={1}
            inputMode="numeric"
            value={capacity}
            onChange={(e) => setCapacity(e.target.value)}
            data-testid="event-capacity"
          />
        </label>
        <label>
          Preço (R$)
          <input
            inputMode="decimal"
            placeholder="100,00"
            value={price}
            onChange={(e) => setPrice(e.target.value)}
            data-testid="event-price-input"
          />
        </label>
        {errors.length > 0 && (
          <ul role="alert" data-testid="event-form-error">
            {errors.map((e) => (
              <li key={e}>{e}</li>
            ))}
          </ul>
        )}
        <button type="submit" data-testid="event-submit">
          {submitLabel}
        </button>
      </fieldset>
    </form>
  )
}
