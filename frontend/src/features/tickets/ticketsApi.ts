import { apiRequest } from '../../shared/api/httpClient.ts'

// Contratos HTTP da F03 (spec §20): o ator vem sempre da sessão; o corpo leva só o cartão.
export type TicketStatus = 'pending' | 'confirmed' | 'declined' | 'cancelled' | 'refunded'

export type PurchaseAccepted = {
  ticketId: string
  code: string
  status: TicketStatus
  eventId: string
  priceCents: number
}

export type MyTicket = {
  ticketId: string
  code: string
  eventId: string
  eventName: string
  status: TicketStatus
  priceCents: number
  checkedIn: boolean
  createdAt: string
}

// Rótulos exigidos pelo brief: a API devolve o literal em inglês e a interface mostra o rótulo.
export const TICKET_STATUS_LABELS: Record<TicketStatus, string> = {
  pending: 'Pendente',
  confirmed: 'Confirmado',
  declined: 'Recusado',
  cancelled: 'Cancelado',
  refunded: 'Estornado',
}

export function purchaseTicket(eventId: string, cardNumber: string): Promise<PurchaseAccepted> {
  return apiRequest<PurchaseAccepted>(`/api/me/events/${encodeURIComponent(eventId)}/purchases`, {
    method: 'POST',
    body: { cardNumber },
  })
}

export function listMyTickets(): Promise<MyTicket[]> {
  return apiRequest<MyTicket[]>('/api/me/tickets')
}
