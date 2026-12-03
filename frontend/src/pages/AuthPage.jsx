import { useState } from 'react'
import { Link, Navigate, useLocation } from 'react-router'
import { useAuth } from '../auth.jsx'

export default function AuthPage({ mode }) {
  const { user, login, register } = useAuth()
  const location = useLocation()
  const isRegister = mode === 'register'
  const [form, setForm] = useState({ username: '', email: '', password: '' })
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  // Signed in (now or already): go back to where the visitor was heading
  if (user) return <Navigate to={location.state?.from || '/shop'} replace />

  const submit = async (event) => {
    event.preventDefault()
    setBusy(true)
    setError('')
    try {
      await (isRegister ? register(form) : login({ email: form.email, password: form.password }))
    } catch (e) {
      setError(e.message)
      setBusy(false)
    }
  }

  const bind = (key) => ({ value: form[key], required: true, onChange: (e) => setForm({ ...form, [key]: e.target.value }) })

  return (
    <form className={`card auth ${error ? 'shake' : ''}`} onSubmit={submit}>
      <h1>{isRegister ? 'Create account' : 'Welcome back'}</h1>
      {isRegister && (
        <label>
          Name
          <input autoComplete="name" {...bind('username')} />
        </label>
      )}
      <label>
        Email
        <input type="email" autoComplete="email" {...bind('email')} />
      </label>
      <label>
        Password
        <input
          type="password"
          autoComplete={isRegister ? 'new-password' : 'current-password'}
          minLength={isRegister ? 8 : undefined}
          maxLength={isRegister ? 64 : undefined}
          {...bind('password')}
        />
        {isRegister && <small className="muted">At least 8 characters.</small>}
      </label>
      {error && <p className="banner" role="alert">{error}</p>}
      <button className="big" disabled={busy}>
        {busy ? 'Please wait…' : isRegister ? 'Sign up' : 'Log in'}
      </button>
      <p className="muted">
        {isRegister ? 'Already registered? ' : 'New here? '}
        <Link to={isRegister ? '/login' : '/register'} state={location.state}>
          {isRegister ? 'Log in' : 'Create an account'}
        </Link>
      </p>
    </form>
  )
}
