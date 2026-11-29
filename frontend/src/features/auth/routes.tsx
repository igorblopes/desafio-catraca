import type { RouteObject } from 'react-router'
import { LoginPage } from './LoginPage.tsx'
import { PrivateAreaPage } from './PrivateAreaPage.tsx'
import { RegisterPage } from './RegisterPage.tsx'

export const authRoutes: RouteObject[] = [
  { path: '/login', element: <LoginPage /> },
  { path: '/register', element: <RegisterPage /> },
  { path: '/me/*', element: <PrivateAreaPage role="participant" /> },
  { path: '/organizer/*', element: <PrivateAreaPage role="organizer" /> },
]
