import { useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { ROLE_LABELS, useAuth } from './authContext.ts'

// Cabeçalho com a identidade da sessão e o logout (F01 TASK-F01-008).
export function AuthHeader() {
  const { account, logout } = useAuth()
  const navigate = useNavigate()
  const [error, setError] = useState<string | null>(null)

  async function handleLogout() {
    setError(null)
    try {
      await logout()
      navigate('/login', { replace: true })
    } catch {
      setError('Não foi possível sair. Tente novamente.')
    }
  }

  return (
    <header className="app-header" data-testid="auth-header">
      <Link to="/" className="brand">
        Catraca
      </Link>
      {account ? (
        <nav aria-label="Conta">
          {account.role === 'organizer' && (
            <Link to="/organizer/events" data-testid="nav-my-events">
              Meus eventos
            </Link>
          )}
          {account.role === 'participant' && (
            <Link to="/me/tickets" data-testid="nav-my-tickets">
              Meus ingressos
            </Link>
          )}
          <span data-testid="auth-identity">
            {account.name} · <span data-testid="auth-role">{ROLE_LABELS[account.role]}</span>
          </span>
          <button type="button" onClick={handleLogout} data-testid="auth-logout">
            Sair
          </button>
          {error && <span role="alert">{error}</span>}
        </nav>
      ) : (
        <nav aria-label="Conta">
          <Link to="/login">Entrar</Link>
          <Link to="/register">Criar conta</Link>
        </nav>
      )}
    </header>
  )
}
