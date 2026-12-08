import { useEffect, useState } from 'react'
import type { ReactNode } from 'react'
import {
  cerrarSesion,
  iniciarSesion,
  restaurarSesion,
} from './authService'
import type { Sesion } from './authService'
import {
  obtenerGeneracionSesion,
  suscribirseACambiosAutenticacion,
} from './apiClient'
import { descartarSesionPersistida } from './sesion'
import { AuthContext } from './auth-context'

const AVISO_CIERRE_LOCAL =
  'La sesión se cerró en este navegador, pero no se pudo confirmar la revocación en el servidor.'

export function AuthProvider({ children }: { children: ReactNode }) {
  const [sesion, setSesion] = useState<Sesion | null>(null)
  const [cargando, setCargando] = useState(true)
  const [avisoSesion, setAvisoSesion] = useState<string | null>(null)

  // Mantiene el token de la sesión alineado con el cliente (refresh/expiración).
  useEffect(() => {
    const desuscribir = suscribirseACambiosAutenticacion(({ token }) => {
      setSesion((anterior) => {
        if (!token) return null
        if (!anterior || anterior.token === token) return anterior
        return { ...anterior, token }
      })
    })
    return () => {
      desuscribir()
    }
  }, [])

  // Al recargar: refresh con cookie HttpOnly y luego /auth/me. Mientras tanto,
  // las rutas muestran carga en vez de redirigir con un estado incompleto.
  useEffect(() => {
    let activo = true
    descartarSesionPersistida()
    const generacion = obtenerGeneracionSesion()

    void (async () => {
      const restaurada = await restaurarSesion()
      if (!activo) return
      // Un login/logout concurrente abre otra generación: no se pisa su estado.
      if (obtenerGeneracionSesion() === generacion) {
        setSesion(restaurada)
      }
      setCargando(false)
    })()

    return () => {
      activo = false
    }
  }, [])

  async function login(correo: string, contrasena: string) {
    const nueva = await iniciarSesion(correo, contrasena)
    setAvisoSesion(null)
    setSesion(nueva)
  }

  async function logout() {
    const resultado = await cerrarSesion()
    if (resultado === 'sesion-nueva') return
    setSesion(null)
    setAvisoSesion(resultado === 'solo-local' ? AVISO_CIERRE_LOCAL : null)
  }

  return (
    <AuthContext.Provider value={{ sesion, cargando, login, logout, avisoSesion }}>
      {children}
    </AuthContext.Provider>
  )
}
