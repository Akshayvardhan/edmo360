import { createContext, type ReactNode, useContext, useEffect, useMemo, useState } from 'react'
import { api, ApiError, session } from './api'
import type { User } from './types'

interface AuthState {
  user: User | null
  /** True while a stored session is being checked after a page load. */
  checking: boolean
  /** True when the last session ended because its token expired. */
  expired: boolean
  signIn(email: string, password: string): Promise<User>
  signOut(): void
}

const AuthContext = createContext<AuthState | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null)
  const [checking, setChecking] = useState(() => session.token !== null)
  const [expired, setExpired] = useState(false)

  useEffect(() => {
    session.onExpired = () => {
      session.clear()
      setUser(null)
      setExpired(true)
    }
    if (!session.token) return
    let retry: number | undefined
    const restore = () => api.me().then(
      (me) => {
        setUser(me)
        setChecking(false)
      },
      (error) => {
        // Keep the session when the server is only waking up or briefly unreachable.
        if (error instanceof ApiError && error.status !== 401) retry = window.setTimeout(restore, 3000)
        else setChecking(false)
      },
    )
    void restore()
    return () => window.clearTimeout(retry)
  }, [])

  const value = useMemo<AuthState>(() => ({
    user,
    checking,
    expired,
    async signIn(email, password) {
      const result = await api.login(email, password)
      session.save(result.token)
      setExpired(false)
      setUser(result.user)
      return result.user
    },
    signOut() {
      session.clear()
      setUser(null)
    },
  }), [user, checking, expired])

  return <AuthContext value={value}>{children}</AuthContext>
}

export function useAuth() {
  const auth = useContext(AuthContext)
  if (!auth) throw new Error('useAuth needs an AuthProvider')
  return auth
}
