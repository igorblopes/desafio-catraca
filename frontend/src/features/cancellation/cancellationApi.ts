import { apiRequest } from '../../shared/api/httpClient.ts'

// Contrato HTTP da F06 (spec §20). O organizador vem da sessão; a rota não tem corpo.
export type CancelEventResponse = {
  status: 'cancelled'
  pendingCancelled: number
  confirmedRefunded: number
}

export function cancelEvent(eventId: string): Promise<CancelEventResponse> {
  return apiRequest<CancelEventResponse>(`/api/organizer/events/${encodeURIComponent(eventId)}/cancel`, {
    method: 'POST',
  })
}
