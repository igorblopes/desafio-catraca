import type { ReactNode } from 'react'
import { Navigate, useLocation } from 'react-router'
import { useActor, type Role } from './actorContext.ts'

// Conveniência de navegação: a proteção de verdade é a do backend (R13, security.md §4).
export function RequireRole({ role, children }: { role: Role; children: ReactNode }) {
  const actor = useActor()
  const location = useLocation()
  if (!actor) {
    // Depois do login, a página de login volta para o endereço pedido (F01).
    return <Navigate to="/login" replace state={{ from: location.pathname }} />
  }
  if (actor.role !== role) {
    return (
      <main data-testid="access-denied">
        <h1>Acesso negado</h1>
      </main>
    )
  }
  return <>{children}</>
}
