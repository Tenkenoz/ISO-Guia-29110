import { createContext } from 'react'
import type { Sesion } from './authService'

interface AuthContextValue {
  sesion: Sesion | null
  login: (correo: string, contrasena: string) => Promise<void>
  logout: () => void
}

export const AuthContext = createContext<AuthContextValue | null>(null)
