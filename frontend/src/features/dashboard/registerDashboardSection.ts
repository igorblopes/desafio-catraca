import { registerManagementSection } from '../organizer-events/managementSections.ts'
import { DashboardSection } from './DashboardSection.tsx'

// Registro do painel na página de gestão /organizer/events/:eventId (CAP-F02-005; F07 spec §14
// B-F07-02). Visível em todos os status: rascunho (zeros, vagas = lotação), publicado e cancelado
// (o dono continua vendo os números depois do cancelamento). Ordem 5: antes do check-in (10) e do
// cancelamento (90).
//
// Como F05 e F06, é importado por UMA linha em src/App.tsx (raiz de composição), e não em
// featureRoutes.ts: o teste da F02 (organizerEvents.test.tsx) compara a lista exata de seções
// registradas pelo agregador de rotas.
registerManagementSection({
  id: 'dashboard',
  order: 5,
  visibleWhen: () => true,
  Component: DashboardSection,
})
