import type { RouteObject } from 'react-router'
import { HomePage } from './HomePage.tsx'

// Enquanto não há vitrine, a raiz e os caminhos desconhecidos mostram a página neutra.
export const homeRoutes: RouteObject[] = [
  { path: '/', element: <HomePage /> },
  { path: '*', element: <HomePage /> },
]
