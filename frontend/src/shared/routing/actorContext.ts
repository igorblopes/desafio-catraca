import { createContext, useContext } from 'react'

export type Role = 'participant' | 'organizer'

export type Actor = {
  id: string
  role: Role
}

// Sem identidade até a F01, que passa a preencher o contexto a partir de GET /api/auth/me.
export const ActorContext = createContext<Actor | null>(null)

export function useActor(): Actor | null {
  return useContext(ActorContext)
}
