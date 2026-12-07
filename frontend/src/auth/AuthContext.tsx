import { useState } from 'react'
import type { ReactNode } from 'react'
import { demoHabilitado, iniciarSesion } from './authService'
import type { Sesion } from './authService'
import { esSesion } from './sesion'
import { AuthContext } from './auth-context'

const CLAVE_SESION = 'iso-guia-sesion'

function leerSesion(): Sesion | null {
  try {
    const guardada = sessionStorage.getItem(CLAVE_SESION)
    const valor: unknown = guardada ? JSON.parse(guardada) : null
    if (demoHabilitado() && esSesion(valor)) return valor
    sessionStorage.removeItem(CLAVE_SESION)
    return null
  } catch {
    try {
      sessionStorage.removeItem(CLAVE_SESION)
    } catch {
      // El navegador puede bloquear tanto la lectura como el borrado.
    }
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
