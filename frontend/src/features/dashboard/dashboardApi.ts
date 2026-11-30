import { apiRequest } from '../../shared/api/httpClient.ts'

// Contrato HTTP da F07 (spec §20). Seis agregados calculados no backend por uma única consulta
// (ADR-010); a tela não recalcula nada a partir de preço atual, lotação ou lista de ingressos.
export type EventMetrics = {
  confirmed: number
  pending: number
  checkIns: number
  availableSeats: number
  revenueCents: number
  refunded: number
}

export function getEventDashboard(eventId: string): Promise<EventMetrics> {
  return apiRequest<EventMetrics>(`/api/organizer/events/${encodeURIComponent(eventId)}/dashboard`)
}
