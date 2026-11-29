import { ApiError, apiRequest } from '../../shared/api/httpClient.ts'
import type { Role } from '../../shared/routing/actorContext.ts'

// Rotas internas de identidade (F01 spec §20). O papel sempre vem do backend.
export type Account = {
  id: string
  name: string
  email: string
  role: Role
}

/** Conta da sessão atual, ou null sem sessão (401). */
export async function fetchMe(): Promise<Account | null> {
  try {
    return await apiRequest<Account>('/api/auth/me')
  } catch (error) {
    if (error instanceof ApiError && error.status === 401) {
      return null
    }
    throw error
  }
}

export function login(email: string, password: string): Promise<Account> {
  return apiRequest<Account>('/api/auth/login', { method: 'POST', body: { email, password } })
}

export function register(name: string, email: string, password: string): Promise<Account> {
  return apiRequest<Account>('/api/auth/register', { method: 'POST', body: { name, email, password } })
}

export async function logout(): Promise<void> {
  try {
    await apiRequest<void>('/api/auth/logout', { method: 'POST' })
  } catch (error) {
    // Sessão já encerrada no servidor (401): para o usuário, o resultado é o mesmo.
    if (!(error instanceof ApiError && error.status === 401)) {
      throw error
    }
  }
}
