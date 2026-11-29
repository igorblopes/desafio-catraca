import type { RouteObject } from 'react-router'
import { PublicEventPage } from './PublicEventPage.tsx'
import { StorefrontPage } from './StorefrontPage.tsx'

// Vitrine (F02): aberta a qualquer pessoa, sem login.
export const storefrontRoutes: RouteObject[] = [
  { path: '/', element: <StorefrontPage /> },
  { path: '/events/:eventId', element: <PublicEventPage /> },
]
