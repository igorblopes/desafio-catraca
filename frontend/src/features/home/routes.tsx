import type { RouteObject } from 'react-router'
import { HomePage } from './HomePage.tsx'

// Desde a F02 a raiz é a vitrine (features/storefront); caminhos desconhecidos mostram esta página.
export const homeRoutes: RouteObject[] = [{ path: '*', element: <HomePage /> }]
