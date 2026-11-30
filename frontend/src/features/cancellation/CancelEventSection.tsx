import { useState } from 'react'
import { ApiError } from '../../shared/api/httpClient.ts'
import type { ManagementSectionProps } from '../organizer-events/managementSections.ts'
import { cancelEvent } from './cancellationApi.ts'

type Step = { kind: 'idle' } | { kind: 'confirming' } | { kind: 'sending' } | { kind: 'error'; message: string }

function summary(pending: number, refunded: number): string {
  return `Evento cancelado. ${refunded} ingresso(s) confirmado(s) estornado(s) e ${pending} pendente(s) cancelado(s).`
}

// Seção "Cancelar evento" da página de gestão (F06 spec §14 B-F06-03; CAP-F02-005). Só aparece
// para evento publicado. A operação é irreversível, então pede confirmação explícita. Quem decide é
// o backend (posse, elegibilidade, transição dos ingressos); depois da resposta a página relê o
// evento e passa a mostrar "Cancelado" sem ações de editar, publicar ou cancelar.
export function CancelEventSection({ eventId, onEventChanged }: ManagementSectionProps) {
  const [step, setStep] = useState<Step>({ kind: 'idle' })

  async function confirm() {
    if (step.kind === 'sending') return
    setStep({ kind: 'sending' })
    try {
      const result = await cancelEvent(eventId)
      await onEventChanged?.(summary(result.pendingCancelled, result.confirmedRefunded))
    } catch (err) {
      if (err instanceof ApiError && err.status === 409) {
        // Já cancelado (outra aba, duplo clique) ou não publicado: o estado real vem da releitura.
        await onEventChanged?.('Este evento já não pode ser cancelado.')
      } else if (err instanceof ApiError && err.status === 404) {
        setStep({ kind: 'error', message: 'Evento não encontrado.' })
      } else {
        setStep({ kind: 'error', message: 'Não foi possível cancelar o evento. Nada foi alterado. Tente novamente.' })
      }
    }
  }

  return (
    <>
      <h2>Cancelar evento</h2>
      <p>
        O cancelamento é definitivo: o evento sai da vitrine e da API, ingressos confirmados são estornados, pendentes
        são cancelados e o check-in deixa de liberar entradas.
      </p>
      {step.kind === 'idle' || step.kind === 'error' ? (
        <button type="button" data-testid="management-action-cancel" onClick={() => setStep({ kind: 'confirming' })}>
          Cancelar evento
        </button>
      ) : (
        <div role="alertdialog" aria-labelledby="cancel-confirm-title" data-testid="cancel-dialog">
          <p id="cancel-confirm-title">
            <strong>Confirmar o cancelamento?</strong> Esta ação não pode ser desfeita.
          </p>
          <button type="button" data-testid="cancel-confirm" onClick={confirm} disabled={step.kind === 'sending'}>
            {step.kind === 'sending' ? 'Cancelando…' : 'Sim, cancelar evento'}
          </button>{' '}
          <button
            type="button"
            data-testid="cancel-abort"
            onClick={() => setStep({ kind: 'idle' })}
            disabled={step.kind === 'sending'}
          >
            Voltar
          </button>
        </div>
      )}
      {step.kind === 'error' && (
        <p role="alert" data-testid="cancel-error">
          {step.message}
        </p>
      )}
    </>
  )
}
