import { apiRequest } from '../../shared/api/httpClient.ts'

// Projeção pública (F02 spec §20): mesmos campos que a API de parceiros (F04) expõe.
export type PublicEvent = {
  id: string
  name: string
  startsAt: string
  venue: string
  priceCents: number
  availableSeats: number
}

export function listPublicEvents(): Promise<PublicEvent[]> {
  return apiRequest<PublicEvent[]>('/api/public/events')
}

export function getPublicEvent(id: string): Promise<PublicEvent> {
  return apiRequest<PublicEvent>(`/api/public/events/${encodeURIComponent(id)}`)
}
