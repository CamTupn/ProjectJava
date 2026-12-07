import { createContext, useContext } from 'react'
import type { AuthUser } from './authTypes'
import type { ChangePasswordRequest } from '../services/authService'

interface AuthContextType {
  user: AuthUser | null
  isAuthenticated: boolean
  mustChangePassword: boolean

  login: (
    usernameOrEmail: string,
    password: string
  ) => Promise<AuthUser>

  logout: () => void

  refreshProfile: () => Promise<AuthUser>

  changePassword: (
    request: ChangePasswordRequest
  ) => Promise<void>
}

export const AuthContext = createContext<
  AuthContextType | undefined
>(undefined)

export function useAuth() {
  const context = useContext(AuthContext)

  if (!context) {
    throw new Error(
      'useAuth must be used inside AuthProvider'
    )
  }

  return context
}
