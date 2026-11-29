import type { RouteObject } from 'react-router'
import { RequireRole } from '../../shared/routing/RequireRole.tsx'
import { MyTicketsPage } from './MyTicketsPage.tsx'

// Área do participante (F03). RequireRole é só navegação: o backend exige o papel em /api/me/**
// e a posse em cada consulta.
export const ticketsRoutes: RouteObject[] = [
  {
    path: '/me/tickets',
    element: (
      <RequireRole role="participant">
        <MyTicketsPage />
      </RequireRole>
    ),
  },
]
