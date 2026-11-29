import type { RouteObject } from 'react-router'
import { RequireRole } from '../../shared/routing/RequireRole.tsx'
import { EventManagementPage } from './EventManagementPage.tsx'
import { MyEventsPage } from './MyEventsPage.tsx'
import { NewEventPage } from './NewEventPage.tsx'

// Área do organizador (F02). RequireRole é só navegação: o backend exige o papel no prefixo
// /api/organizer/** e a posse em cada consulta e escrita.
export const organizerEventsRoutes: RouteObject[] = [
  {
    path: '/organizer/events',
    element: (
      <RequireRole role="organizer">
        <MyEventsPage />
      </RequireRole>
    ),
  },
  {
    path: '/organizer/events/new',
    element: (
      <RequireRole role="organizer">
        <NewEventPage />
      </RequireRole>
    ),
  },
  {
    path: '/organizer/events/:eventId',
    element: (
      <RequireRole role="organizer">
        <EventManagementPage />
      </RequireRole>
    ),
  },
]
