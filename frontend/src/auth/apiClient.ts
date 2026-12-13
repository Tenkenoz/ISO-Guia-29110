import { API_BASE_URL } from '../config'

export { API_BASE_URL }

export interface TokenResponseWire {
  accessToken: string
  tokenType: 'Bearer'
  expiresIn: number
}

export interface UsuarioWire {
  id: number
  fullName: string
  email: string
  role: string
}

export interface LoginResponseWire extends TokenResponseWire {
  user: UsuarioWire
}

export interface EstadoAutenticacion {
  token: string | null
}

export type ResultadoCierreSesion = 'revocado' | 'solo-local' | 'sesion-nueva'

type OyenteAutenticacion = (estado: EstadoAutenticacion) => void

// El access token vive únicamente en memoria. Nunca se escribe en storage.
let tokenAcceso: string | null = null
let expiraEn: number | null = null

// `generacionSesion` identifica la sesión autenticada (login/logout) y evita
// que un refresh viejo pise una sesión nueva. `generacionRefresh` invalida
// resultados de refresh obsoletos incluso cuando solo se limpió el token.
let generacionSesion = 0
let generacionRefresh = 0

interface RefreshEnCurso {
  promesa: Promise<string>
  generacionSesion: number
  generacionRefresh: number
}

let refreshEnCurso: RefreshEnCurso | null = null
const oyentes = new Set<OyenteAutenticacion>()

function notificar() {
  const estado: EstadoAutenticacion = { token: tokenAcceso }
  for (const oyente of oyentes) {
    oyente(estado)
  }
}

export function suscribirseACambiosAutenticacion(oyente: OyenteAutenticacion): () => void {
  oyentes.add(oyente)
  return () => {
    oyentes.delete(oyente)
  }
}

function instalarToken(token: string, expiresInSegundos: number): void {
  tokenAcceso = token
  expiraEn = Number.isFinite(expiresInSegundos)
    ? Date.now() + Math.max(0, expiresInSegundos) * 1000
    : null
  notificar()
}

// Un login exitoso abre una generación nueva: cualquier refresh anterior deja
// de ser válido y no podrá reinstalar su token.
export function guardarTokenAcceso(token: string, expiresInSegundos: number): void {
  generacionSesion += 1
  generacionRefresh += 1
  instalarToken(token, expiresInSegundos)
}

// Limpiar el token invalida los refresh en vuelo. No cambia la generación de
// sesión: un fallo de refresh no debe confundirse con un login nuevo.
export function limpiarTokenAcceso(): void {
  generacionRefresh += 1
  const teniaToken = tokenAcceso !== null
  tokenAcceso = null
  expiraEn = null
  if (teniaToken) notificar()
}

export function obtenerTokenAcceso(): string | null {
  return tokenAcceso
}

export function obtenerGeneracionSesion(): number {
  return generacionSesion
}

function tokenExpirado(): boolean {
  return expiraEn !== null && Date.now() >= expiraEn
}

function esRespuestaToken(valor: unknown): valor is TokenResponseWire {
  if (typeof valor !== 'object' || valor === null) return false
  const { accessToken, expiresIn, tokenType } = valor as Record<string, unknown>
  return typeof accessToken === 'string' && accessToken.trim().length > 0
    && tokenType === 'Bearer'
    && typeof expiresIn === 'number' && Number.isFinite(expiresIn) && expiresIn >= 0
}

function aRegistro(headers: HeadersInit | undefined): Record<string, string> {
  if (!headers) return {}
  if (headers instanceof Headers) return Object.fromEntries(headers.entries())
  if (Array.isArray(headers)) return Object.fromEntries(headers)
  return { ...headers }
}

async function peticion(
  ruta: string,
  init: RequestInit = {},
  token: string | null,
): Promise<Response> {
  const headers = aRegistro(init.headers)
  const tieneContentType = Object.keys(headers)
    .some((clave) => clave.toLowerCase() === 'content-type')
  const esFormulario = typeof FormData !== 'undefined' && init.body instanceof FormData
  if (init.body !== undefined && !tieneContentType && !esFormulario) {
    headers['Content-Type'] = 'application/json'
  }
  if (token) {
    headers.Authorization = `Bearer ${token}`
  }
  return fetch(`${API_BASE_URL}${ruta}`, {
    ...init,
    headers,
    credentials: 'include',
  })
}

function refreshSigueVigente(
  generacionSesionAlIniciar: number,
  generacionRefreshAlIniciar: number,
): boolean {
  return generacionSesion === generacionSesionAlIniciar
    && generacionRefresh === generacionRefreshAlIniciar
}

async function ejecutarRefresh(
  generacionSesionAlIniciar: number,
  generacionRefreshAlIniciar: number,
): Promise<string> {
  const fallar = (mensaje: string): never => {
    if (!refreshSigueVigente(generacionSesionAlIniciar, generacionRefreshAlIniciar)) {
      throw new Error('La renovación de sesión fue invalidada')
    }
    limpiarTokenAcceso()
    throw new Error(mensaje)
  }

  let respuesta: Response
  try {
    respuesta = await peticion('/auth/refresh', { method: 'POST' }, null)
  } catch {
    return fallar('No se pudo renovar la sesión')
  }

  if (!refreshSigueVigente(generacionSesionAlIniciar, generacionRefreshAlIniciar)) {
    throw new Error('La renovación de sesión fue invalidada')
  }
  if (!respuesta.ok) return fallar('No hay una sesión activa')

  let datos: unknown
  try {
    datos = await respuesta.json()
  } catch {
    return fallar('Respuesta de refresh inválida')
  }

  if (!refreshSigueVigente(generacionSesionAlIniciar, generacionRefreshAlIniciar)) {
    throw new Error('La renovación de sesión fue invalidada')
  }
  if (!esRespuestaToken(datos)) return fallar('Respuesta de refresh inválida')

  instalarToken(datos.accessToken, datos.expiresIn)
  return datos.accessToken
}

// Una sola promesa compartida por generación: los 401 simultáneos no duplican
// el refresh y un refresh viejo nunca se reutiliza para una sesión nueva.
export function renovarTokenAcceso(): Promise<string> {
  const generacionSesionAlIniciar = generacionSesion
  const generacionRefreshAlIniciar = generacionRefresh

  if (refreshEnCurso
    && refreshEnCurso.generacionSesion === generacionSesionAlIniciar
    && refreshEnCurso.generacionRefresh === generacionRefreshAlIniciar) {
    return refreshEnCurso.promesa
  }

  const registro: RefreshEnCurso = {
    promesa: Promise.resolve(''),
    generacionSesion: generacionSesionAlIniciar,
    generacionRefresh: generacionRefreshAlIniciar,
  }
  registro.promesa = ejecutarRefresh(generacionSesionAlIniciar, generacionRefreshAlIniciar)
    .finally(() => {
      if (refreshEnCurso === registro) refreshEnCurso = null
    })
  refreshEnCurso = registro
  return registro.promesa
}

async function esperarRefreshEnCurso(): Promise<void> {
  const pendiente = refreshEnCurso
  if (!pendiente) return
  try {
    await pendiente.promesa
  } catch {
    // La generación y el resultado del cierre deciden qué hacer después.
  }
}

// Un login nuevo cambia la generación de sesión. Si eso ocurrió mientras se
// cerraba la sesión, el logout no debe revocar la sesión recién creada.
function haySesionNuevaDesde(generacionAlCerrar: number): boolean {
  return generacionSesion !== generacionAlCerrar && tokenAcceso !== null
}

async function ejecutarLogout(): Promise<ResultadoCierreSesion> {
  // Espera a que termine cualquier refresh en vuelo para que la cookie final
  // sea la que se revoca; así no puede reinstallarse después del logout.
  await esperarRefreshEnCurso()

  const generacionAlCerrar = generacionSesion + 1
  generacionSesion = generacionAlCerrar
  generacionRefresh += 1

  let refreshIntentado = false
  try {
    // El contrato exige Bearer para revocar la cookie: si el access token ya
    // expiró, se renueva una sola vez antes de enviar el logout.
    if (tokenAcceso !== null && tokenExpirado()) {
      refreshIntentado = true
      try {
        await renovarTokenAcceso()
      } catch {
        // Si no se puede renovar, el logout puede responder 401; no se repite
        // otro refresh porque este cierre ya agotó su único intento.
      }
    }
    if (haySesionNuevaDesde(generacionAlCerrar)) return 'sesion-nueva'

    let respuesta: Response
    try {
      respuesta = await peticion('/auth/logout', { method: 'POST' }, tokenAcceso)
    } catch {
      return 'solo-local'
    }
    if (haySesionNuevaDesde(generacionAlCerrar)) return 'sesion-nueva'

    if (respuesta.status === 401 && !refreshIntentado) {
      refreshIntentado = true
      let tokenRenovado: string
      try {
        tokenRenovado = await renovarTokenAcceso()
      } catch {
        return 'solo-local'
      }
      if (haySesionNuevaDesde(generacionAlCerrar)) return 'sesion-nueva'

      try {
        respuesta = await peticion('/auth/logout', { method: 'POST' }, tokenRenovado)
      } catch {
        return 'solo-local'
      }
      if (haySesionNuevaDesde(generacionAlCerrar)) return 'sesion-nueva'
    }

    return respuesta.ok ? 'revocado' : 'solo-local'
  } finally {
    if (!haySesionNuevaDesde(generacionAlCerrar)) {
      limpiarTokenAcceso()
    }
  }
}

export function cerrarSesionRemota(): Promise<ResultadoCierreSesion> {
  return ejecutarLogout()
}

export async function apiFetch(ruta: string, init: RequestInit = {}): Promise<Response> {
  // Set-Cookie lo aplica el navegador antes de que podamos ignorar un resultado
  // obsoleto. Ordenar login tras el refresh previo evita restaurar otro usuario.
  if (ruta === '/auth/login') await esperarRefreshEnCurso()
  const esLoginORefresh = ruta === '/auth/login' || ruta === '/auth/refresh'
  const generacionAlIniciar = generacionSesion

  let token = esLoginORefresh ? null : tokenAcceso

  if (!esLoginORefresh && token && tokenExpirado()) {
    try {
      token = await renovarTokenAcceso()
    } catch {
      throw new Error('La sesión ha expirado')
    }
  }
  if (!esLoginORefresh && generacionSesion !== generacionAlIniciar) {
    throw new Error('La sesión ha expirado')
  }

  let respuesta = await peticion(ruta, init, token)

  // Reintento único y compartido ante 401. Login/refresh no se renuevan.
  if (respuesta.status === 401 && !esLoginORefresh) {
    if (generacionSesion !== generacionAlIniciar) {
      throw new Error('La sesión ha expirado')
    }

    const tokenActual = tokenAcceso
    let tokenRenovado: string
    if (tokenActual !== null && tokenActual !== token) {
      // Otra petición ya renovó: se reutiliza el token vigente sin rotar de
      // nuevo, aunque este 401 haya llegado después del refresh.
      tokenRenovado = tokenActual
    } else {
      try {
        tokenRenovado = await renovarTokenAcceso()
      } catch {
        throw new Error('La sesión ha expirado')
      }
    }
    if (generacionSesion !== generacionAlIniciar) {
      throw new Error('La sesión ha expirado')
    }

    respuesta = await peticion(ruta, init, tokenRenovado)
    if (respuesta.status === 401) {
      limpiarTokenAcceso()
      throw new Error('La sesión ha expirado')
    }
  }

  return respuesta
}

// Solo para aislar pruebas unitarias; la aplicación no la usa.
export function reiniciarApiClientParaPruebas(): void {
  tokenAcceso = null
  expiraEn = null
  generacionSesion = 0
  generacionRefresh = 0
  refreshEnCurso = null
  oyentes.clear()
}
