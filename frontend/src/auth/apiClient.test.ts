import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import {
  API_BASE_URL,
  apiFetch,
  guardarTokenAcceso,
  limpiarTokenAcceso,
  obtenerTokenAcceso,
  reiniciarApiClientParaPruebas,
  renovarTokenAcceso,
  suscribirseACambiosAutenticacion,
} from './apiClient'
import { respuesta } from '../test/http'

const fetchMock = vi.fn<(input: RequestInfo | URL, init?: RequestInit) => Promise<Response>>()

function urlDe(input: RequestInfo | URL): string {
  return typeof input === 'string' ? input : input instanceof URL ? input.href : input.url
}

function cabeceras(init?: RequestInit): Record<string, string> {
  return (init?.headers as Record<string, string> | undefined) ?? {}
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

test('usa /api/v1 por defecto y envía cookies y Bearer en la petición genérica', async () => {
  expect(API_BASE_URL).toBe('/api/v1')
  guardarTokenAcceso('jwt-1', 1800)
  fetchMock.mockResolvedValueOnce(respuesta(200, { ok: true }))

  await apiFetch('/organizations')

  expect(fetchMock).toHaveBeenCalledTimes(1)
  const [url, init] = fetchMock.mock.calls[0]
  expect(urlDe(url)).toBe('/api/v1/organizations')
  expect(init?.credentials).toBe('include')
  expect(cabeceras(init).Authorization).toBe('Bearer jwt-1')
})

test('ante 401 simultáneos comparte un único refresh y reintenta una vez cada petición', async () => {
  guardarTokenAcceso('jwt-viejo', 1800)
  let refresh = 0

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
    return Promise.resolve(
      cabeceras(init).Authorization === 'Bearer jwt-nuevo'
        ? respuesta(200, { ok: true })
        : respuesta(401, { detail: 'No autorizado' }),
    )
  })

  const respuestas = await Promise.all([
    apiFetch('/assessments'),
    apiFetch('/organizations'),
    apiFetch('/dashboard'),
  ])

  expect(respuestas.map((r) => r.status)).toEqual([200, 200, 200])
  expect(refresh).toBe(1)
  expect(llamadasA('/api/v1/assessments')).toHaveLength(2)
  expect(llamadasA('/api/v1/organizations')).toHaveLength(2)
  expect(llamadasA('/api/v1/dashboard')).toHaveLength(2)
  expect(obtenerTokenAcceso()).toBe('jwt-nuevo')
})

test('un 401 rezagado reutiliza el token ya renovado sin lanzar otro refresh', async () => {
  guardarTokenAcceso('jwt-viejo', 1800)
  let refresh = 0
  let organizaciones = 0
  const respuestaBPendiente = diferido<Response>()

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
    if (url === '/api/v1/assessments') {
      return Promise.resolve(
        cabeceras(init).Authorization === 'Bearer jwt-nuevo'
          ? respuesta(200, { ok: true })
          : respuesta(401),
      )
    }
    if (url === '/api/v1/organizations') {
      organizaciones += 1
      if (organizaciones === 1) return respuestaBPendiente.promesa
      expect(cabeceras(init).Authorization).toBe('Bearer jwt-nuevo')
      return Promise.resolve(respuesta(200, { ok: true }))
    }
    return Promise.resolve(respuesta(404))
  })

  // B sale con el token viejo y su 401 llega después de que A ya renovó.
  const peticionB = apiFetch('/organizations')
  const peticionA = apiFetch('/assessments')

  await peticionA
  respuestaBPendiente.resolver(respuesta(401))

  await expect(peticionB).resolves.toMatchObject({ status: 200 })

  expect(refresh).toBe(1)
  expect(organizaciones).toBe(2)
  expect(llamadasA('/api/v1/auth/refresh')).toHaveLength(1)
  expect(obtenerTokenAcceso()).toBe('jwt-nuevo')
})

test('no entra en bucle: si el reintento vuelve a dar 401 no renueva otra vez', async () => {
  guardarTokenAcceso('jwt-viejo', 1800)
  let refresh = 0

  fetchMock.mockImplementation((input) => {
    const url = urlDe(input)
    if (url === '/api/v1/auth/refresh') {
      refresh += 1
      return Promise.resolve(respuesta(200, {
        accessToken: 'jwt-nuevo',
        tokenType: 'Bearer',
        expiresIn: 1800,
      }))
    }
    return Promise.resolve(respuesta(401, { detail: 'Sigue sin autorización' }))
  })

  await expect(apiFetch('/assessments')).rejects.toThrow('La sesión ha expirado')

  expect(refresh).toBe(1)
  expect(llamadasA('/api/v1/assessments')).toHaveLength(2)
  expect(obtenerTokenAcceso()).toBeNull()
})

test('renueva antes de la petición si el access token ya expiró', async () => {
  guardarTokenAcceso('jwt-caducado', 0)
  let refresh = 0

  fetchMock.mockImplementation((input, init) => {
    const url = urlDe(input)
    if (url === '/api/v1/auth/refresh') {
      refresh += 1
      return Promise.resolve(respuesta(200, {
        accessToken: 'jwt-renovado',
        tokenType: 'Bearer',
        expiresIn: 1800,
      }))
    }
    expect(cabeceras(init).Authorization).toBe('Bearer jwt-renovado')
    return Promise.resolve(respuesta(200, { ok: true }))
  })

  const respuestaApi = await apiFetch('/auth/me')

  expect(respuestaApi.status).toBe(200)
  expect(refresh).toBe(1)
  expect(llamadasA('/api/v1/auth/me')).toHaveLength(1)
})

test('si el refresh falla limpia el token y notifica el cierre de autenticación', async () => {
  const cambios: (string | null)[] = []
  const desuscribir = suscribirseACambiosAutenticacion(({ token }) => cambios.push(token))
  guardarTokenAcceso('jwt-viejo', 1800)

  fetchMock.mockImplementation((input) => {
    const url = urlDe(input)
    if (url === '/api/v1/auth/refresh') return Promise.resolve(respuesta(401))
    return Promise.resolve(respuesta(401))
  })

  await expect(apiFetch('/auth/me')).rejects.toThrow('La sesión ha expirado')

  expect(obtenerTokenAcceso()).toBeNull()
  expect(cambios).toEqual(['jwt-viejo', null])
  desuscribir()
})

test('apiFetch de logout renueva un token expirado y envía el Bearer vigente', async () => {
  guardarTokenAcceso('jwt-caducado', 0)
  let refresh = 0

  fetchMock.mockImplementation((input, init) => {
    const url = urlDe(input)
    if (url === '/api/v1/auth/refresh') {
      refresh += 1
      return Promise.resolve(respuesta(200, {
        accessToken: 'jwt-renovado',
        tokenType: 'Bearer',
        expiresIn: 1800,
      }))
    }
    if (url === '/api/v1/auth/logout') {
      expect(cabeceras(init).Authorization).toBe('Bearer jwt-renovado')
      return Promise.resolve(respuesta(204))
    }
    return Promise.resolve(respuesta(404))
  })

  const resultado = await apiFetch('/auth/logout', { method: 'POST' })

  expect(resultado.status).toBe(204)
  expect(refresh).toBe(1)
  expect(llamadasA('/api/v1/auth/logout')).toHaveLength(1)
})

test('el login y el refresh nunca se auto-renuevan ante 401', async () => {
  fetchMock.mockResolvedValueOnce(respuesta(401, { detail: 'Credenciales inválidas' }))

  const respuestaLogin = await apiFetch('/auth/login', {
    method: 'POST',
    body: JSON.stringify({ email: 'a@test', password: 'x' }),
  })

  expect(respuestaLogin.status).toBe(401)
  expect(fetchMock).toHaveBeenCalledTimes(1)
  expect(llamadasA('/api/v1/auth/refresh')).toHaveLength(0)
})

test('dos refresh explícitos concurrentes comparten la misma promesa y petición', async () => {
  fetchMock.mockResolvedValueOnce(respuesta(200, {
    accessToken: 'jwt-unico',
    tokenType: 'Bearer',
    expiresIn: 1800,
  }))

  const [primero, segundo] = await Promise.all([
    renovarTokenAcceso(),
    renovarTokenAcceso(),
  ])

  expect([primero, segundo]).toEqual(['jwt-unico', 'jwt-unico'])
  expect(llamadasA('/api/v1/auth/refresh')).toHaveLength(1)
})

test('limpiar el token notifica a los suscriptores solo cuando cambia el estado', () => {
  const cambios: (string | null)[] = []
  const desuscribir = suscribirseACambiosAutenticacion(({ token }) => cambios.push(token))

  guardarTokenAcceso('jwt-1', 1800)
  limpiarTokenAcceso()
  limpiarTokenAcceso()

  expect(cambios).toEqual(['jwt-1', null])
  desuscribir()
})
