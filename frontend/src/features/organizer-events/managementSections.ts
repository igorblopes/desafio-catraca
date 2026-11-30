import type { ComponentType } from 'react'
import type { EventStatus } from './eventsApi.ts'

// Pontos de extensão da página de gestão (CAP-F02-005; PRISK-07). A página /organizer/events/:id
// é única: check-in (F05), cancelamento (F06) e painel (F07) entram como seções registradas pelo
// próprio módulo de cada feature, sem editar a página nem criar outra URL. A F02 não registra
// nenhuma seção de feature futura.
//
// Uso numa feature futura (no módulo dela, importado pelo agregador de rotas):
//   registerManagementSection({ id: 'checkin', order: 10, visibleWhen: (s) => s === 'published', Component })

export type ManagementSectionProps = {
  eventId: string
  status: EventStatus
  // [F06, aditivo] Pede à página que releia o evento do backend (ex.: depois de cancelar), com uma
  // mensagem opcional de status. Seções que não alteram o evento ignoram.
  onEventChanged?: (message?: string) => void | Promise<void>
}

export type ManagementSection = {
  id: string
  order: number
  visibleWhen: (status: EventStatus) => boolean
  Component: ComponentType<ManagementSectionProps>
}

const sections = new Map<string, ManagementSection>()

/** Registra (ou substitui, pelo mesmo id) uma seção da página de gestão. */
export function registerManagementSection(section: ManagementSection): void {
  if (!/^[a-z][a-z0-9-]*$/.test(section.id)) {
    throw new Error(`id de seção inválido: ${section.id}`)
  }
  sections.set(section.id, section)
}

/** Seções visíveis para o status, em ordem crescente de `order` (empate: id). */
export function sectionsFor(status: EventStatus): ManagementSection[] {
  return [...sections.values()]
    .filter((s) => s.visibleWhen(status))
    .sort((a, b) => a.order - b.order || a.id.localeCompare(b.id))
}

/** Só para testes: remove uma seção registrada. */
export function unregisterManagementSection(id: string): void {
  sections.delete(id)
}
