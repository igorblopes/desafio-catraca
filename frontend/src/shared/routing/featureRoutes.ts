import type { RouteObject } from 'react-router'
import { authRoutes } from '../../features/auth/routes.tsx'
import { homeRoutes } from '../../features/home/routes.tsx'
import { organizerEventsRoutes } from '../../features/organizer-events/routes.tsx'
import { storefrontRoutes } from '../../features/storefront/routes.tsx'
import { ticketsRoutes } from '../../features/tickets/routes.tsx'

// Agregador de rotas. Cada feature acrescenta UMA linha de import e uma entrada abaixo, o que
// reduz conflitos na wave paralela (PRD §24.2).
export const featureRoutes: RouteObject[] = [
  ...homeRoutes,
  ...authRoutes,
  ...storefrontRoutes,
  ...organizerEventsRoutes,
  ...ticketsRoutes,
]
