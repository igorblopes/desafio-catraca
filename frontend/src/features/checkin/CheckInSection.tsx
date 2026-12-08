import { useLayoutEffect, useRef, useState, type FormEvent } from 'react'
import { ApiError } from '../../shared/api/httpClient.ts'
import type { ManagementSectionProps } from '../organizer-events/managementSections.ts'
import { checkIn, type CheckInOutcome } from './checkinApi.ts'

// Mensagem que a alternativa autorizada pelo brief mostra no lugar do campo em evento cancelado
// (spec §14, B-F05-02). É a mesma da saída EVENT_CANCELLED do backend.
export const EVENT_CANCELLED_MESSAGE = 'Evento cancelado'

type Result =
  | { kind: 'idle' }
  | { kind: 'answer'; outcome: CheckInOutcome; message: string; checkedCode: string }
  | { kind: 'error'; message: string }

// Mesma normalização do backend (CheckInRules.normalizeCode: strip + maiúsculas). Só exibição: quem
// decide continua sendo o backend, que recebe o código como digitado (CT-F05-013, CHG-012).
function normalizeCheckInCode(raw: string): string {
  return raw.trim().toUpperCase()
}

// Seção de check-in da página de gestão /organizer/events/:eventId (F05; CAP-F02-005). Quem decide
// é o backend (posse, precedência R10, uso único); a tela só envia o código do evento desta página
// e mostra a mensagem literal da resposta. Bloquear o botão durante o envio evita cliques
// repetidos, mas não é a garantia de uso único (essa é do banco).
export function CheckInSection({ eventId, status }: ManagementSectionProps) {
  const [code, setCode] = useState('')
  const [busy, setBusy] = useState(false)
  const [result, setResult] = useState<Result>({ kind: 'idle' })
  const inputRef = useRef<HTMLInputElement>(null)
  // Depois de cada resposta (ou erro), o foco volta ao campo para o próximo ingresso (W7).
  // useLayoutEffect: o foco é aplicado no mesmo commit que mostra a mensagem, nunca depois dela
  // (com useEffect havia um intervalo em que a mensagem já aparecia e o foco ainda não voltara).
  const [focusTick, setFocusTick] = useState(0)
  useLayoutEffect(() => {
    if (focusTick > 0) inputRef.current?.focus()
  }, [focusTick])

  if (status === 'cancelled') {
    return (
      <>
        <h2>Check-in</h2>
        <p role="status" data-testid="checkin-event-cancelled">
          {EVENT_CANCELLED_MESSAGE}
        </p>
      </>
    )
  }

  async function handleSubmit(e: FormEvent) {
    e.preventDefault()
    if (busy) return
    const typed = code.trim()
    if (!typed) {
      setResult({ kind: 'error', message: 'Informe o código do ingresso.' })
      return
    }
    setBusy(true)
    setResult({ kind: 'idle' })
    try {
      const answer = await checkIn(eventId, typed)
      setResult({ kind: 'answer', outcome: answer.outcome, message: answer.message, checkedCode: normalizeCheckInCode(typed) })
      setCode('')
    } catch (err) {
      if (err instanceof ApiError && err.status === 422) {
        setResult({ kind: 'error', message: 'Informe o código do ingresso (até 32 caracteres).' })
      } else if (err instanceof ApiError && err.status === 404) {
        setResult({ kind: 'error', message: 'Evento não encontrado.' })
      } else {
        // Falha técnica nunca é mostrada como uma das mensagens da R10.
        setResult({ kind: 'error', message: 'Não foi possível registrar o check-in. Tente novamente.' })
      }
    } finally {
      setBusy(false)
      setFocusTick((n) => n + 1)
    }
  }

  return (
    <>
      <h2>Check-in</h2>
      <form onSubmit={handleSubmit} noValidate aria-label="Check-in">
        <label>
          Código do ingresso
          <input
            ref={inputRef}
            data-testid="checkin-code-input"
            value={code}
            onChange={(e) => setCode(e.target.value)}
            maxLength={32}
            autoComplete="off"
            spellCheck={false}
          />
        </label>
        <button type="submit" disabled={busy} data-testid="checkin-submit">
          {busy ? 'Verificando…' : 'Fazer check-in'}
        </button>
      </form>
      {result.kind === 'answer' && (
        <p
          role="status"
          aria-live="polite"
          data-testid="checkin-message"
          data-outcome={result.outcome}
          className={result.outcome === 'ENTRY_ALLOWED' ? 'checkin-allowed' : 'checkin-denied'}
        >
          {result.message}
        </p>
      )}
      {result.kind === 'answer' && (
        <p data-testid="checkin-checked-code">
          Código verificado: <code>{result.checkedCode}</code>
        </p>
      )}
      {result.kind === 'error' && (
        <p role="alert" data-testid="checkin-error">
          {result.message}
        </p>
      )}
    </>
  )
}
