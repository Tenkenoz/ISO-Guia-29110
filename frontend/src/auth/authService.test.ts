import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import {
  cerrarSesion,
  iniciarSesion,
  restaurarSesion,
} from './authService'
import {
  guardarTokenAcceso,
  obtenerTokenAcceso,
  reiniciarApiClientParaPruebas,
  renovarTokenAcceso,
} from './apiClient'
import { cierreLocalNoConfirmadoPendiente } from './sesion'
import { respuesta, usuarioApi } from '../test/http'

const fetchMock = vi.fn<(input: RequestInfo | URL, init?: RequestInit) => Promise<Response>>()

function urlDe(input: RequestInfo | URL): string {
  return typeof input === 'string' ? input : input instanceof URL ? input.href : input.url
}

function cabeceras(init?: RequestInit): Record<string, string> {
  return (init?.headers as Record<string, string> | undefined) ?? {}
}

function llamadaA(ruta: string) {
  return fetchMock.mock.calls.find(([input]) => urlDe(input) === ruta)
}

function llamadasA(ruta: string) {
  return fetchMock.mock.calls.filter(([input]) => urlDe(input) === ruta)
}

function diferido<T>() {
  let resolver!: (valor: T | PromiseLike<T>) => void
  let rechazar!: (razon?: unknown) => void
  const promesa = new Promise<T>((resolverPromesa, rechazarPromesa) => {
    resolver = resolverPromesa
    rechazar = rechazarPromesa
  })
  return { promesa, resolver, rechazar }
}

beforeEach(() => {
  reiniciarApiClientParaPruebas()
  fetchMock.mockReset()
  vi.stubGlobal('fetch', fetchMock)
})

afterEach(() => {
  vi.unstubAllGlobals()
  reiniciarApiClientParaPruebas()
})

test('iniciar sesión envía email/password exactos y adapta accessToken/user a Sesion', async () => {
  fetchMock.mockResolvedValueOnce(respuesta(200, {
    accessToken: 'jwt-1',
    tokenType: 'Bearer',
    expiresIn: 1800,
    user: {
      id: 7,
      fullName: 'Ana Pérez',
      email: 'ana@iso.test',
      role: 'EVALUADOR',
    },
  }))

  const sesion = await iniciarSesion('ana@iso.test', 'clave-segura')

  expect(sesion).toEqual({
    token: 'jwt-1',
    usuario: {
      nombre: 'Ana Pérez',
      correo: 'ana@iso.test',
      rol: 'EVALUADOR',
    },
  })
  expect(obtenerTokenAcceso()).toBe('jwt-1')

  const llamada = llamadaA('/api/v1/auth/login')
  expect(llamada).toBeDefined()
  const [url, init] = llamada!
  expect(urlDe(url)).toBe('/api/v1/auth/login')
  expect(init?.method).toBe('POST')
  expect(init?.credentials).toBe('include')
  expect(cabeceras(init)['Content-Type']).toBe('application/json')
  expect(JSON.parse(String(init?.body))).toEqual({
    email: 'ana@iso.test',
    password: 'clave-segura',
  })
})

test.each(['ADMINISTRADOR', 'EVALUADOR', 'CONSULTOR'])(
  'adapta el rol wire %s sin cambiar permisos existentes',
  async (rol) => {
    fetchMock.mockResolvedValueOnce(respuesta(200, {
      accessToken: 'jwt-rol',
      tokenType: 'Bearer',
      expiresIn: 60,
      user: usuarioApi(rol),
    }))

    const sesion = await iniciarSesion('persona@test', 'clave')
    expect(sesion.usuario.rol).toBe(rol)
  },
)

test('credenciales inválidas muestran un mensaje genérico y no guardan token', async () => {
  fetchMock.mockResolvedValueOnce(respuesta(401, {
    type: 'about:blank',
    title: 'No autorizado',
    status: 401,
    detail: 'Cuenta o clave incorrecta del servidor',
    instance: '/api/v1/auth/login',
  }))

  await expect(iniciarSesion('ana@iso.test', 'incorrecta'))
    .rejects.toThrow('Correo o contraseña incorrectos')
  expect(obtenerTokenAcceso()).toBeNull()
})

test('una respuesta de login incompleta no se acepta como sesión', async () => {
  fetchMock.mockResolvedValueOnce(respuesta(200, {
    accessToken: 'jwt-1',
    tokenType: 'Bearer',
    expiresIn: 1800,
  }))

  await expect(iniciarSesion('ana@iso.test', 'clave'))
    .rejects.toThrow('Respuesta de autenticación inválida')
  expect(obtenerTokenAcceso()).toBeNull()
})

test('restaurar sesión renueva cookie, consulta /auth/me y adapta UserDetail', async () => {
  fetchMock.mockImplementation((input) => {
    const url = urlDe(input)
    if (url === '/api/v1/auth/refresh') {
      return Promise.resolve(respuesta(200, {
        accessToken: 'jwt-boot',
        tokenType: 'Bearer',
        expiresIn: 1800,
      }))
    }
    if (url === '/api/v1/auth/me') {
      return Promise.resolve(respuesta(200, {
        id: 7,
        fullName: 'Beto Consultor',
        email: 'beto@iso.test',
        role: 'CONSULTOR',
        active: true,
        createdAt: '2026-01-01T00:00:00Z',
        lastLoginAt: null,
      }))
    }
    return Promise.resolve(respuesta(404))
  })

  const sesion = await restaurarSesion()

  expect(sesion).toEqual({
    token: 'jwt-boot',
    usuario: {
      nombre: 'Beto Consultor',
      correo: 'beto@iso.test',
      rol: 'CONSULTOR',
    },
  })

  const refresh = llamadaA('/api/v1/auth/refresh')
  expect(refresh?.[1]?.method).toBe('POST')
  expect(refresh?.[1]?.credentials).toBe('include')

  const me = llamadaA('/api/v1/auth/me')
  expect(me?.[1]?.method).toBeUndefined()
  expect(cabeceras(me?.[1]).Authorization).toBe('Bearer jwt-boot')
})

test('sin cookie de refresh la restauración termina anónima sin consultar /auth/me', async () => {
  fetchMock.mockResolvedValueOnce(respuesta(401))

  await expect(restaurarSesion()).resolves.toBeNull()

  expect(llamadaA('/api/v1/auth/refresh')).toBeDefined()
  expect(llamadaA('/api/v1/auth/me')).toBeUndefined()
  expect(obtenerTokenAcceso()).toBeNull()
})

test('logout autenticado usa Bearer y confirma la revocación remota', async () => {
  guardarTokenAcceso('jwt-activo', 1800)
  fetchMock.mockResolvedValueOnce(respuesta(204))

  await expect(cerrarSesion()).resolves.toBe('revocado')

  const llamada = llamadaA('/api/v1/auth/logout')
  expect(llamada?.[1]?.method).toBe('POST')
  expect(llamada?.[1]?.credentials).toBe('include')
  expect(cabeceras(llamada?.[1]).Authorization).toBe('Bearer jwt-activo')
  expect(obtenerTokenAcceso()).toBeNull()
  expect(cierreLocalNoConfirmadoPendiente()).toBe(false)
})

test('logout sin red limpia la sesión local y reporta que no pudo revocar', async () => {
  guardarTokenAcceso('jwt-activo', 1800)
  fetchMock.mockRejectedValueOnce(new Error('sin red'))

  await expect(cerrarSesion()).resolves.toBe('solo-local')

  expect(obtenerTokenAcceso()).toBeNull()
  expect(cierreLocalNoConfirmadoPendiente()).toBe(true)
})

test('logout con access token expirado lo renueva una vez antes de enviar Bearer', async () => {
  guardarTokenAcceso('jwt-caducado', 0)
  let refresh = 0

  fetchMock.mockImplementation((input, init) => {
    const url = urlDe(input)
    if (url === '/api/v1/auth/refresh') {
      refresh += 1
      return Promise.resolve(respuesta(200, {
        accessToken: 'jwt-renovado-para-logout',
        tokenType: 'Bearer',
        expiresIn: 1800,
      }))
    }
    if (url === '/api/v1/auth/logout') {
      expect(cabeceras(init).Authorization).toBe('Bearer jwt-renovado-para-logout')
      return Promise.resolve(respuesta(204))
    }
    return Promise.resolve(respuesta(404))
  })

  await expect(cerrarSesion()).resolves.toBe('revocado')

  expect(refresh).toBe(1)
  expect(llamadasA('/api/v1/auth/logout')).toHaveLength(1)
  expect(obtenerTokenAcceso()).toBeNull()
})

test('logout ante 401 renueva una vez y reintenta solo una vez, sin bucle', async () => {
  guardarTokenAcceso('jwt-viejo', 1800)
  let refresh = 0
  let logout = 0

  fetchMock.mockImplementation((input, init) => {
    const url = urlDe(input)
    if (url === '/api/v1/auth/refresh') {
      refresh += 1
      return Promise.resolve(respuesta(200, {
        accessToken: 'jwt-nuevo',
        tokenType: 'Bearer',
        expiresIn: 1800,
      }))
    }
    if (url === '/api/v1/auth/logout') {
      logout += 1
      if (logout === 1) {
        expect(cabeceras(init).Authorization).toBe('Bearer jwt-viejo')
        return Promise.resolve(respuesta(401))
      }
      expect(cabeceras(init).Authorization).toBe('Bearer jwt-nuevo')
      return Promise.resolve(respuesta(204))
    }
    return Promise.resolve(respuesta(404))
  })

  await expect(cerrarSesion()).resolves.toBe('revocado')

  expect(refresh).toBe(1)
  expect(logout).toBe(2)
  expect(obtenerTokenAcceso()).toBeNull()
})

test('logout que sigue sin autorización tras el refresh termina en cierre local sin bucle', async () => {
  guardarTokenAcceso('jwt-activo', 1800)
  let refresh = 0
  let logout = 0

  fetchMock.mockImplementation((input) => {
    const url = urlDe(input)
    if (url === '/api/v1/auth/refresh') {
      refresh += 1
      return Promise.resolve(respuesta(401))
    }
    if (url === '/api/v1/auth/logout') {
      logout += 1
      return Promise.resolve(respuesta(401))
    }
    return Promise.resolve(respuesta(404))
  })

  await expect(cerrarSesion()).resolves.toBe('solo-local')

  expect(refresh).toBe(1)
  expect(logout).toBe(1)
  expect(obtenerTokenAcceso()).toBeNull()
  expect(cierreLocalNoConfirmadoPendiente()).toBe(true)
})

test('una recarga tras un cierre local no restaura la cookie ni la sesión', async () => {
  guardarTokenAcceso('jwt-activo', 1800)
  fetchMock.mockRejectedValueOnce(new Error('sin red'))

  await expect(cerrarSesion()).resolves.toBe('solo-local')
  expect(cierreLocalNoConfirmadoPendiente()).toBe(true)

  fetchMock.mockReset()
  fetchMock.mockResolvedValueOnce(respuesta(200, {
    accessToken: 'jwt-que-no-debe-restaurarse',
    tokenType: 'Bearer',
    expiresIn: 1800,
  }))

  await expect(restaurarSesion()).resolves.toBeNull()

  expect(llamadasA('/api/v1/auth/refresh')).toHaveLength(0)
  expect(obtenerTokenAcceso()).toBeNull()
  expect(cierreLocalNoConfirmadoPendiente()).toBe(true)
})

test('un refresh pendiente se espera antes del logout y la cookie final queda revocada', async () => {
  guardarTokenAcceso('jwt-viejo', 1800)
  const refresco = diferido<Response>()

  fetchMock.mockImplementation((input, init) => {
    const url = urlDe(input)
    if (url === '/api/v1/auth/refresh') return refresco.promesa
    if (url === '/api/v1/auth/logout') {
      expect(cabeceras(init).Authorization).toBe('Bearer jwt-refrescado')
      return Promise.resolve(respuesta(204))
    }
    return Promise.resolve(respuesta(404))
  })

  const refreshPendiente = renovarTokenAcceso()
  const cierrePendiente = cerrarSesion()

  await Promise.resolve()
  expect(llamadasA('/api/v1/auth/logout')).toHaveLength(0)

  refresco.resolver(respuesta(200, {
    accessToken: 'jwt-refrescado',
    tokenType: 'Bearer',
    expiresIn: 1800,
  }))

  await expect(refreshPendiente).resolves.toBe('jwt-refrescado')
  await expect(cierrePendiente).resolves.toBe('revocado')

  expect(llamadasA('/api/v1/auth/logout')).toHaveLength(1)
  expect(obtenerTokenAcceso()).toBeNull()
})

test('un login espera el refresh previo para que su cookie sea la última respuesta', async () => {
  guardarTokenAcceso('jwt-sesion-vieja', 1800)
  const refresco = diferido<Response>()

  fetchMock.mockImplementation((input) => {
    const url = urlDe(input)
    if (url === '/api/v1/auth/refresh') return refresco.promesa
    if (url === '/api/v1/auth/login') {
      return Promise.resolve(respuesta(200, {
        accessToken: 'jwt-login-nuevo',
        tokenType: 'Bearer',
        expiresIn: 1800,
        user: usuarioApi('ADMINISTRADOR', 'nueva@iso.test'),
      }))
    }
    return Promise.resolve(respuesta(404))
  })

  const refreshPendiente = renovarTokenAcceso()
  const loginPendiente = iniciarSesion('nueva@iso.test', 'clave')
  await Promise.resolve()
  // Una guarda en memoria no impide que Set-Cookie de un refresh tardío
  // sobrescriba la cookie del nuevo usuario: hay que ordenar las peticiones.
  expect(llamadasA('/api/v1/auth/login')).toHaveLength(0)

  refresco.resolver(respuesta(200, {
    accessToken: 'jwt-refresh-viejo',
    tokenType: 'Bearer',
    expiresIn: 1800,
  }))
  await expect(refreshPendiente).resolves.toBe('jwt-refresh-viejo')
  await expect(loginPendiente).resolves.toMatchObject({ token: 'jwt-login-nuevo' })
  expect(obtenerTokenAcceso()).toBe('jwt-login-nuevo')
})
