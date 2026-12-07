import { createContext, useContext, useState } from 'react'
import type { ReactNode } from 'react'
import { iniciarSesion } from './authService'
import type { Sesion } from './authService'

interface AuthContextValue {
  sesion: Sesion | null
  login: (correo: string, contrasena: string) => Promise<void>
  logout: () => void
}

const AuthContext = createContext<AuthContextValue | null>(null)
const CLAVE_SESION = 'iso-guia-sesion'

function leerSesion(): Sesion | null {
  try {
    const guardada = sessionStorage.getItem(CLAVE_SESION)
    return guardada ? (JSON.parse(guardada) as Sesion) : null
  } catch {
    return null // sin almacenamiento disponible: se empieza sin sesión
  }
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [sesion, setSesion] = useState<Sesion | null>(leerSesion)

  async function login(correo: string, contrasena: string) {
    const nueva = await iniciarSesion(correo, contrasena)
    setSesion(nueva)
    try {
      sessionStorage.setItem(CLAVE_SESION, JSON.stringify(nueva))
    } catch {
      // sin almacenamiento: la sesión dura solo mientras la página esté abierta
    }
  }

  function logout() {
    setSesion(null)
    try {
      sessionStorage.removeItem(CLAVE_SESION)
    } catch {
      // nada que borrar
    }
  }

  return (
    <AuthContext.Provider value={{ sesion, login, logout }}>
      {children}
    </AuthContext.Provider>
  )
}

export function useAuth() {
  const contexto = useContext(AuthContext)
  if (!contexto) {
    throw new Error('useAuth debe usarse dentro de AuthProvider')
  }
  return contexto
}
