import { useState, type FormEvent } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router'
import { ApiError } from '../../shared/api/httpClient.ts'
import { useAuth } from './authContext.ts'

function nextPath(state: unknown): string {
  const from = (state as { from?: unknown } | null)?.from
  return typeof from === 'string' && from.startsWith('/') && !from.startsWith('//') ? from : '/'
}

// Login de participante e organizador (B-F01-02). Mensagem única para credenciais inválidas.
export function LoginPage() {
  const { account, login } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)

  // Já autenticado (inclusive logo depois do login): segue para o endereço pedido.
  if (account && !submitting) {
    return <Navigate to={nextPath(location.state)} replace />
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setError(null)
    if (!email.trim() || !password) {
      setError('Informe e-mail e senha.')
      return
    }
    setSubmitting(true)
    try {
      await login(email.trim(), password)
      navigate(nextPath(location.state), { replace: true })
    } catch (err) {
      setError(
        err instanceof ApiError && err.status === 401
          ? 'E-mail ou senha inválidos.'
          : 'Não foi possível entrar agora. Tente novamente.',
      )
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <main data-testid="login-page">
      <h1>Entrar</h1>
      <form onSubmit={handleSubmit} noValidate aria-label="Entrar">
        <label>
          E-mail
          <input
            type="email"
            name="email"
            autoComplete="username"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            data-testid="login-email"
          />
        </label>
        <label>
          Senha
          <input
            type="password"
            name="password"
            autoComplete="current-password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            data-testid="login-password"
          />
        </label>
        {error && (
          <p role="alert" data-testid="login-error">
            {error}
          </p>
        )}
        <button type="submit" disabled={submitting} data-testid="login-submit">
          Entrar
        </button>
      </form>
      <p>
        Ainda não tem conta? <Link to="/register">Criar conta de participante</Link>
      </p>
    </main>
  )
}
