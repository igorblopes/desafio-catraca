import { createContext, useContext } from 'react'
import type { Account } from './authApi.ts'

export type AuthState = {
  account: Account | null
  login: (email: string, password: string) => Promise<Account>
  register: (name: string, email: string, password: string) => Promise<Account>
  logout: () => Promise<void>
}

export const AuthContext = createContext<AuthState | null>(null)

export function useAuth(): AuthState {
  const auth = useContext(AuthContext)
  if (!auth) {
    throw new Error('useAuth precisa estar dentro de <AuthProvider>')
  }
  return auth
}

export const ROLE_LABELS: Record<Account['role'], string> = {
  participant: 'Participante',
  organizer: 'Organizador',
}
