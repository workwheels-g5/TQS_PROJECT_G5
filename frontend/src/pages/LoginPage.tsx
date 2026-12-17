import { useState, type FormEvent } from 'react'
import { useLocation, useNavigate } from 'react-router'
import { ApiError } from '../api/client'
import { useAuth } from '../auth/AuthContext'
import { PageHeader } from '../components/PageHeader'

export function LoginPage() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)

  async function submit(event: FormEvent) {
    event.preventDefault()
    setError(null)
    setSubmitting(true)
    try {
      await login(email, password)
      const from = (location.state as { from?: string } | null)?.from ?? '/'
      navigate(from, { replace: true })
    } catch (e) {
      setError(
        e instanceof ApiError && (e.status === 400 || e.status === 401)
          ? 'Email ou palavra-passe inválidos.'
          : 'Não foi possível entrar. Tente de novo mais tarde.',
      )
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <>
      <PageHeader title="Entrar" lead="Use a sua conta da empresa para reservar e viajar." />
      <form className="card form form-narrow" onSubmit={submit} noValidate>
        <label htmlFor="email">Email da empresa</label>
        <input
          id="email"
          type="email"
          autoComplete="username"
          required
          value={email}
          onChange={(e) => setEmail(e.target.value)}
        />
        <label htmlFor="password">Palavra-passe</label>
        <input
          id="password"
          type="password"
          autoComplete="current-password"
          required
          value={password}
          onChange={(e) => setPassword(e.target.value)}
        />
        {error && <p role="alert">{error}</p>}
        <button type="submit" className="button" disabled={submitting || !email || !password}>
          Entrar
        </button>
      </form>
    </>
  )
}
