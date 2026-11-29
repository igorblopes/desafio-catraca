import { useState, type FormEvent } from 'react'
import { Link, Navigate, useNavigate } from 'react-router'
import { ApiError } from '../../shared/api/httpClient.ts'
import { useAuth } from './authContext.ts'

const PASSWORD_MIN = 8
const NAME_MAX = 100

// Cadastro público de PARTICIPANTE (B-F01-01). Não existe escolha de papel: o backend sempre
// cria "participant", e não há cadastro de organizador.
export function RegisterPage() {
  const { account, register } = useAuth()
  const navigate = useNavigate()
  const [name, setName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)

  if (account && !submitting) {
    return <Navigate to="/" replace />
  }

  function validate(): string | null {
    if (!name.trim() || name.trim().length > NAME_MAX) {
      return `Informe seu nome (até ${NAME_MAX} caracteres).`
    }
    if (!/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(email.trim())) {
      return 'Informe um e-mail válido.'
    }
    if (password.length < PASSWORD_MIN) {
      return `A senha precisa ter ao menos ${PASSWORD_MIN} caracteres.`
    }
    return null
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const problem = validate()
    setError(problem)
    if (problem) {
      return
    }
    setSubmitting(true)
    try {
      await register(name.trim(), email.trim(), password)
      navigate('/', { replace: true })
    } catch (err) {
      if (err instanceof ApiError && err.status === 409) {
        setError('Este e-mail já está cadastrado.')
      } else if (err instanceof ApiError && err.status === 422) {
        setError(err.message)
      } else {
        setError('Não foi possível criar a conta agora. Tente novamente.')
      }
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <main data-testid="register-page">
      <h1>Criar conta de participante</h1>
      <form onSubmit={handleSubmit} noValidate aria-label="Criar conta">
        <label>
          Nome
          <input
            name="name"
            autoComplete="name"
            value={name}
            onChange={(e) => setName(e.target.value)}
            data-testid="register-name"
          />
        </label>
        <label>
          E-mail
          <input
            type="email"
            name="email"
            autoComplete="email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            data-testid="register-email"
          />
        </label>
        <label>
          Senha (mínimo {PASSWORD_MIN} caracteres)
          <input
            type="password"
            name="password"
            autoComplete="new-password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            data-testid="register-password"
          />
        </label>
        {error && (
          <p role="alert" data-testid="register-error">
            {error}
          </p>
        )}
        <button type="submit" disabled={submitting} data-testid="register-submit">
          Criar conta
        </button>
      </form>
      <p>
        Já tem conta? <Link to="/login">Entrar</Link>
      </p>
    </main>
  )
}
