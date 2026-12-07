import { useCallback, useMemo, useState, type ReactNode } from 'react'
import { login as loginRequest } from '../api/auth'
import { tokenStore } from '../api/client'
import { AuthContext, type Auth } from './AuthContext'

export function AuthProvider({ children }: { children: ReactNode }) {
  const [token, setToken] = useState<string | null>(() => tokenStore.get())

  const login = useCallback(async (email: string, password: string) => {
    const { token: received } = await loginRequest(email, password)
    tokenStore.set(received)
    setToken(received)
  }, [])

  const logout = useCallback(() => {
    tokenStore.set(null)
    setToken(null)
  }, [])

  const auth = useMemo<Auth>(() => ({ isAuthenticated: token !== null, login, logout }), [token, login, logout])

  return <AuthContext.Provider value={auth}>{children}</AuthContext.Provider>
}
