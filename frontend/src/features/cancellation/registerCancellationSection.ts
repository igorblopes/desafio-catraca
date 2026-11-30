import { registerManagementSection } from '../organizer-events/managementSections.ts'
import { CancelEventSection } from './CancelEventSection.tsx'

// Registro da seção de cancelamento na página de gestão (CAP-F02-005; F06 spec §14 B-F06-03).
// Só evento publicado pode ser cancelado (R11): rascunho e cancelado não mostram a ação.
//
// Como a F05, é importado por UMA linha em src/App.tsx (raiz de composição), e não em
// featureRoutes.ts: o teste da F02 (organizerEvents.test.tsx) compara a lista exata de seções
// registradas pelo agregador de rotas.
registerManagementSection({
  id: 'cancellation',
  order: 90,
  visibleWhen: (status) => status === 'published',
  Component: CancelEventSection,
})
