import { apiRequest } from '../../shared/api/httpClient.ts'

// Contrato HTTP da F05 (spec §20). O organizador vem da sessão; o corpo leva só o código.
export type CheckInOutcome = 'INVALID_FOR_EVENT' | 'EVENT_CANCELLED' | 'NOT_CONFIRMED' | 'ALREADY_USED' | 'ENTRY_ALLOWED'

// `message` é o texto literal da R10 vindo do backend (única fonte das mensagens): a interface o
// exibe como veio, sem recalcular nem traduzir.
export type CheckInResponse = {
  outcome: CheckInOutcome
  message: string
}

export function checkIn(eventId: string, code: string): Promise<CheckInResponse> {
  return apiRequest<CheckInResponse>(`/api/organizer/events/${encodeURIComponent(eventId)}/check-ins`, {
    method: 'POST',
    body: { code },
  })
}
