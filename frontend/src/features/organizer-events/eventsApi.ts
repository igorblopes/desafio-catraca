import { apiRequest } from '../../shared/api/httpClient.ts'

export type EventStatus = 'draft' | 'published' | 'cancelled'

// EventView da gestão (F02 spec §19/§20): só o organizador dono recebe.
export type OrganizerEvent = {
  id: string
  organizerId: string
  name: string
  startsAt: string
  venue: string
  capacity: number
  priceCents: number
  status: EventStatus
}

// Corpo de criação e edição. Dono, id e status nunca são enviados: o backend os determina.
export type EventPayload = {
  name: string
  startsAt: string
  venue: string
  capacity: number
  priceCents: number
}

export const STATUS_LABELS: Record<EventStatus, string> = {
  draft: 'Rascunho',
  published: 'Publicado',
  cancelled: 'Cancelado',
}

const BASE = '/api/organizer/events'

export function listMyEvents(): Promise<OrganizerEvent[]> {
  return apiRequest<OrganizerEvent[]>(BASE)
}

export function getMyEvent(id: string): Promise<OrganizerEvent> {
  return apiRequest<OrganizerEvent>(`${BASE}/${encodeURIComponent(id)}`)
}

export function createEvent(payload: EventPayload): Promise<OrganizerEvent> {
  return apiRequest<OrganizerEvent>(BASE, { method: 'POST', body: payload })
}

export function updateEvent(id: string, payload: EventPayload): Promise<OrganizerEvent> {
  return apiRequest<OrganizerEvent>(`${BASE}/${encodeURIComponent(id)}`, { method: 'PUT', body: payload })
}

export function publishEvent(id: string): Promise<OrganizerEvent> {
  return apiRequest<OrganizerEvent>(`${BASE}/${encodeURIComponent(id)}/publish`, { method: 'POST' })
}
