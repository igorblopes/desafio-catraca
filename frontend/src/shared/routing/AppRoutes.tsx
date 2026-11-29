import { useRoutes } from 'react-router'
import { featureRoutes } from './featureRoutes.ts'

export function AppRoutes() {
  return useRoutes(featureRoutes)
}
