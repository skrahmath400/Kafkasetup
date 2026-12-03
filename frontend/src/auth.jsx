import { createContext, useCallback, useContext, useEffect, useState } from 'react'
import { Navigate, useLocation } from 'react-router'
import { api, onSessionExpired, session } from './api.js'

const AuthContext = createContext(null)
export const useAuth = () => useContext(AuthContext)

const hasAny = (user, permissions) => permissions.some((p) => user?.permissions?.includes(p))

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => session.load()?.user ?? null)

  const logout = useCallback(() => {
    session.clear()
    setUser(null)
  }, [])

  const signIn = (result) => {
    session.save(result)
    setUser(result.user)
  }

  // Braces matter: returning logout here would make React run it as the effect's clean-up
  useEffect(() => {
    onSessionExpired(logout)
  }, [logout])

  // On every page change, check the token and pick up a role an admin may have changed
  const { pathname } = useLocation()
  useEffect(() => {
    const stored = session.load()
    if (!stored) return
    api.me().then(
      (fresh) => {
        if (session.load()?.token !== stored.token) return // signed out or in again meanwhile
        session.save({ ...stored, user: fresh })
        setUser(fresh)
      },
      () => {},
    )
  }, [pathname])

  return (
    <AuthContext.Provider
      value={{
        user,
        can: (permission) => hasAny(user, [permission]),
        login: async (credentials) => signIn(await api.login(credentials)),
        register: async (details) => signIn(await api.register(details)),
        logout,
      }}
    >
      {children}
    </AuthContext.Provider>
  )
}

// Only hides pages in the browser. The real protection is in the backend's SecurityConfig.
export function Protected({ anyOf, children }) {
  const { user } = useAuth()
  const location = useLocation()
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname }} />
  if (anyOf && !hasAny(user, anyOf)) return <Navigate to="/" replace />
  return children
}
