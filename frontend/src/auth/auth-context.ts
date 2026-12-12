import { createContext } from 'react'
import type { Sesion } from './authService'

interface AuthContextValue {
  sesion: Sesion | null
  cargando: boolean
  avisoSesion: string | null
  login: (correo: string, contrasena: string) => Promise<void>
  logout: () => Promise<void>
}

export const AuthContext = createContext<AuthContextValue | null>(null)
