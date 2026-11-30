import { registerManagementSection } from '../organizer-events/managementSections.ts'
import { CheckInSection } from './CheckInSection.tsx'

// Registro da seção de check-in na página de gestão (CAP-F02-005). Publicado: campo de código;
// cancelado: "Evento cancelado" no lugar do campo (alternativa do brief). Rascunho não vende, então
// não tem check-in.
//
// Importado por UMA linha em src/App.tsx (raiz de composição da aplicação), e não em
// featureRoutes.ts: o teste da F02 (organizerEvents.test.tsx, CAP-F02-005) importa o agregador de
// rotas e compara a lista EXATA de seções registradas, então registrar ali quebraria um teste da
// F02 que a F05 não pode editar (parallel-wave-04 §8). Registrado no handoff HO-F05-001.
registerManagementSection({
  id: 'checkin',
  order: 10,
  visibleWhen: (status) => status === 'published' || status === 'cancelled',
  Component: CheckInSection,
})
