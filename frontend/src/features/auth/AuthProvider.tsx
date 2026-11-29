import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'
import { onUnauthorized } from '../../shared/api/httpClient.ts'
import { ActorContext } from '../../shared/routing/actorContext.ts'
import * as api from './authApi.ts'
import { AuthContext, type AuthState } from './authContext.ts'

// Estado de autenticação da SPA. A fonte é sempre o backend: GET /api/auth/me na carga (o
// cookie de sessão é HttpOnly e sobrevive ao recarregamento) e a resposta de login/cadastro.
// Nada de usuário fixo nem de papel guardado no navegador.
export function AuthProvider({ children }: { children: ReactNode }) {
  const [account, setAccount] = useState<api.Account | null>(null)
  const [loaded, setLoaded] = useState(false)

  useEffect(() => {
    let active = true
    api
      .fetchMe()
      .catch(() => null)
      .then((me) => {
        if (active) {
          setAccount(me)
          setLoaded(true)
        }
      })
    // Qualquer 401 do backend significa sessão encerrada: limpa a identidade local.
    onUnauthorized(() => setAccount(null))
    return () => {
      active = false
      onUnauthorized(null)
    }
  }, [])

  const login = useCallback(async (email: string, password: string) => {
    const me = await api.login(email, password)
    setAccount(me)
    return me
  }, [])

  const register = useCallback(async (name: string, email: string, password: string) => {
    const me = await api.register(name, email, password)
    setAccount(me)
    return me
  }, [])

  const logout = useCallback(async () => {
    await api.logout()
    setAccount(null)
  }, [])

  const auth = useMemo<AuthState>(() => ({ account, login, register, logout }), [account, login, register, logout])
  const actor = useMemo(() => (account ? { id: account.id, role: account.role } : null), [account])

  if (!loaded) {
    return (
      <main data-testid="auth-loading">
        <p>Carregando…</p>
      </main>
    )
  }
  return (
    <AuthContext value={auth}>
      <ActorContext value={actor}>{children}</ActorContext>
    </AuthContext>
  )
}
