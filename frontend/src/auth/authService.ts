import {
  apiFetch,
  cerrarSesionRemota,
  guardarTokenAcceso,
  limpiarTokenAcceso,
  obtenerGeneracionSesion,
  renovarTokenAcceso,
} from './apiClient'
import type { ResultadoCierreSesion } from './apiClient'
import {
  cierreLocalNoConfirmadoPendiente,
  limpiarCierreLocalNoConfirmado,
  marcarCierreLocalNoConfirmado,
} from './sesion'

export type { ResultadoCierreSesion }

export type Rol = 'ADMINISTRADOR' | 'EVALUADOR' | 'CONSULTOR'

export interface Usuario {
  nombre: string
  correo: string
  rol: Rol
}

// Contrato interno de la UI: se adapta desde el wire en inglés del OpenAPI.
export interface Sesion {
  token: string
  usuario: Usuario
}

interface UsuarioWire {
  id?: number
  fullName?: unknown
  email?: unknown
  role?: unknown
}

const ROLES: Rol[] = ['ADMINISTRADOR', 'EVALUADOR', 'CONSULTOR']

function esRol(valor: unknown): valor is Rol {
  return typeof valor === 'string' && ROLES.includes(valor as Rol)
}

function adaptarUsuario(datos: unknown, mensaje: string): Usuario {
  if (typeof datos !== 'object' || datos === null) {
    throw new Error(mensaje)
  }
  const { fullName, email, role } = datos as UsuarioWire
  if (typeof fullName !== 'string' || fullName.trim().length === 0
    || typeof email !== 'string' || email.trim().length === 0
    || !esRol(role)) {
    throw new Error(mensaje)
  }
  return { nombre: fullName, correo: email, rol: role }
}

async function detalleProblema(respuesta: Response, porDefecto: string): Promise<string> {
  try {
    const cuerpo: unknown = await respuesta.json()
    if (typeof cuerpo === 'object' && cuerpo !== null) {
      const { detail } = cuerpo as Record<string, unknown>
      if (typeof detail === 'string' && detail.trim().length > 0) return detail
    }
  } catch {
    // El backend puede responder sin cuerpo JSON.
  }
  return porDefecto
}

export async function iniciarSesion(
  correo: string,
  contrasena: string,
): Promise<Sesion> {
  let respuesta: Response
  try {
    respuesta = await apiFetch('/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email: correo, password: contrasena }),
    })
  } catch {
    throw new Error('No se pudo conectar con el servidor')
  }

  if (respuesta.status === 401) {
    throw new Error('Correo o contraseña incorrectos')
  }
  if (!respuesta.ok) {
    throw new Error(await detalleProblema(respuesta, 'No se pudo iniciar sesión'))
  }

  let datos: unknown
  try {
    datos = await respuesta.json()
  } catch {
    throw new Error('Respuesta de autenticación inválida')
  }

  if (typeof datos !== 'object' || datos === null) {
    throw new Error('Respuesta de autenticación inválida')
  }
  const { accessToken, expiresIn, tokenType, user } = datos as Record<string, unknown>
  if (typeof accessToken !== 'string' || accessToken.trim().length === 0
    || tokenType !== 'Bearer'
    || typeof expiresIn !== 'number' || !Number.isFinite(expiresIn) || expiresIn < 0) {
    throw new Error('Respuesta de autenticación inválida')
  }

  const usuario = adaptarUsuario(user, 'Respuesta de autenticación inválida')
  guardarTokenAcceso(accessToken, expiresIn)
  limpiarCierreLocalNoConfirmado()
  return { token: accessToken, usuario }
}

export async function obtenerUsuarioActual(): Promise<Usuario> {
  let respuesta: Response
  try {
    respuesta = await apiFetch('/auth/me')
  } catch {
    throw new Error('No se pudo consultar el usuario autenticado')
  }
  if (!respuesta.ok) {
    throw new Error('No se pudo consultar el usuario autenticado')
  }

  let datos: unknown
  try {
    datos = await respuesta.json()
  } catch {
    throw new Error('Respuesta de usuario inválida')
  }
  return adaptarUsuario(datos, 'Respuesta de usuario inválida')
}

let restauracionEnCurso: Promise<Sesion | null> | null = null

async function ejecutarRestauracion(): Promise<Sesion | null> {
  const generacion = obtenerGeneracionSesion()
  try {
    const token = await renovarTokenAcceso()
    if (obtenerGeneracionSesion() !== generacion) return null
    const usuario = await obtenerUsuarioActual()
    if (obtenerGeneracionSesion() !== generacion) return null
    return { token, usuario }
  } catch {
    // Si un login nuevo abrió otra generación, no se debe borrar su token.
    if (obtenerGeneracionSesion() === generacion) limpiarTokenAcceso()
    return null
  }
}

// Un solo arranque: evita duplicar refresh y /auth/me si el efecto se monta dos veces.
export function restaurarSesion(): Promise<Sesion | null> {
  if (cierreLocalNoConfirmadoPendiente()) return Promise.resolve(null)
  if (!restauracionEnCurso) {
    restauracionEnCurso = ejecutarRestauracion().finally(() => {
      restauracionEnCurso = null
    })
  }
  return restauracionEnCurso
}

export async function cerrarSesion(): Promise<ResultadoCierreSesion> {
  const resultado = await cerrarSesionRemota()
  if (resultado === 'revocado') {
    limpiarCierreLocalNoConfirmado()
  } else if (resultado === 'solo-local') {
    marcarCierreLocalNoConfirmado()
  }
  return resultado
}
