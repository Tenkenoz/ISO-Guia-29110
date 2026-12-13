import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import type { Rol } from './auth/authService'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import App from './App'
import {
  obtenerTokenAcceso,
  reiniciarApiClientParaPruebas,
} from './auth/apiClient'
import { respuesta, usuarioApi } from './test/http'

const fetchMock = vi.fn<(input: RequestInfo | URL, init?: RequestInit) => Promise<Response>>()

interface Backend {
  refresh?: () => Response | Promise<Response>
  me?: () => Response | Promise<Response>
  login?: (init?: RequestInit) => Response | Promise<Response>
  logout?: (init?: RequestInit) => Response | Promise<Response>
}

function urlDe(input: RequestInfo | URL): string {
  return typeof input === 'string' ? input : input instanceof URL ? input.href : input.url
}

function cabeceras(init?: RequestInit): Record<string, string> {
  return (init?.headers as Record<string, string> | undefined) ?? {}
}

function llamadasA(ruta: string) {
  return fetchMock.mock.calls.filter(([input]) => urlDe(input) === ruta)
}

function instalarBackend(backend: Backend = {}) {
  fetchMock.mockImplementation((input, init) => {
    const url = urlDe(input)
    if (url === '/api/v1/auth/refresh') {
      return Promise.resolve(backend.refresh ? backend.refresh() : respuesta(401))
    }
    if (url === '/api/v1/auth/me') {
      return Promise.resolve(backend.me ? backend.me() : respuesta(401))
    }
    if (url === '/api/v1/auth/login') {
      return Promise.resolve(backend.login ? backend.login(init) : respuesta(401))
    }
    if (url === '/api/v1/auth/logout') {
      return Promise.resolve(backend.logout ? backend.logout(init) : respuesta(204))
    }
    return Promise.resolve(respuesta(404))
  })
}

function backendAnonimo() {
  instalarBackend()
}

function backendAutenticado(rol: Rol, correo = 'persona@test', token = 'jwt-boot') {
  instalarBackend({
    refresh: () => respuesta(200, {
      accessToken: token,
      tokenType: 'Bearer',
      expiresIn: 1800,
    }),
    me: () => respuesta(200, {
      ...usuarioApi(rol, correo),
      active: true,
      createdAt: '2026-01-01T00:00:00Z',
      lastLoginAt: null,
    }),
  })
  return token
}

async function esperarLogin() {
  expect(await screen.findByRole('button', { name: 'Ingresar' })).toBeInTheDocument()
}

async function enviarLogin(correo: string, contrasena = 'clave-real') {
  const usuario = userEvent.setup()
  await usuario.type(screen.getByLabelText('Correo'), correo)
  await usuario.type(screen.getByLabelText('Contraseña'), contrasena)
  await usuario.click(screen.getByRole('button', { name: 'Ingresar' }))
  return usuario
}

beforeEach(() => {
  reiniciarApiClientParaPruebas()
  fetchMock.mockReset()
  vi.stubGlobal('fetch', fetchMock)
  localStorage.clear()
})

afterEach(() => {
  vi.unstubAllGlobals()
  reiniciarApiClientParaPruebas()
})

test('mientras se restaura la cookie muestra carga y no redirige ni pinta el login', async () => {
  let resolver!: (valor: Response) => void
  const refreshPendiente = new Promise<Response>((resolverPromesa) => {
    resolver = resolverPromesa
  })
  instalarBackend({ refresh: () => refreshPendiente })

  render(<App />)

  expect(screen.getByRole('status')).toHaveTextContent('Cargando sesión…')
  expect(screen.queryByRole('button', { name: 'Ingresar' })).not.toBeInTheDocument()
  expect(window.location.pathname).toBe('/')

  resolver(respuesta(401))

  await esperarLogin()
})

test('anónimo en ruta protegida espera el refresh y luego redirige a login', async () => {
  backendAnonimo()
  window.history.replaceState({}, '', '/tablero')

  render(<App />)

  await esperarLogin()
  expect(window.location.pathname).toBe('/login')
  const refresh = llamadasA('/api/v1/auth/refresh')
  expect(refresh).toHaveLength(1)
  expect(refresh[0][1]?.method).toBe('POST')
  expect(refresh[0][1]?.credentials).toBe('include')
  expect(llamadasA('/api/v1/auth/me')).toHaveLength(0)
})

test('login usa el contrato real y conserva la navegación por rol', async () => {
  instalarBackend({
    login: () => respuesta(200, {
      accessToken: 'jwt-login',
      tokenType: 'Bearer',
      expiresIn: 1800,
      user: {
        id: 9,
        fullName: 'Ana Evaluadora',
        email: 'ana@iso.test',
        role: 'EVALUADOR',
      },
    }),
  })

  render(<App />)
  await esperarLogin()
  await enviarLogin('ana@iso.test', 'clave-real')

  expect(await screen.findByRole('heading', { name: 'Inicio' })).toBeInTheDocument()
  expect(screen.getByText('Bienvenido, Ana Evaluadora. Tu rol es EVALUADOR.')).toBeInTheDocument()
  expect(window.location.pathname).toBe('/')

  const navegacion = within(screen.getByRole('navigation', {	name: 'Navegación principal' }))
  expect(navegacion.getAllByRole('link').map((enlace) => enlace.textContent)).toEqual([
    'Inicio',
    'Organizaciones',
    'Biblioteca',
    'Listas de verificación',
    'Tablero y reportes',
    'Historial',
  ])

  const login = llamadasA('/api/v1/auth/login')
  expect(login).toHaveLength(1)
  expect(login[0][1]?.method).toBe('POST')
  expect(cabeceras(login[0][1])['Content-Type']).toBe('application/json')
  expect(JSON.parse(String(login[0][1]?.body))).toEqual({
    email: 'ana@iso.test',
    password: 'clave-real',
  })

  // El token de acceso es solo memoria, nunca almacenamiento del navegador.
  expect(obtenerTokenAcceso()).toBe('jwt-login')
  expect(sessionStorage.length).toBe(0)
  expect(localStorage.length).toBe(0)
})

test('credenciales incorrectas muestran error y no crean sesión ni token', async () => {
  instalarBackend({ login: () => respuesta(401) })

  render(<App />)
  await esperarLogin()
  await enviarLogin('ana@iso.test', 'incorrecta')

  expect(await screen.findByRole('alert')).toHaveTextContent('Correo o contraseña incorrectos')
  expect(window.location.pathname).toBe('/login')
  expect(obtenerTokenAcceso()).toBeNull()
  expect(sessionStorage.length).toBe(0)
})

test('en recarga renueva cookie, consulta /auth/me y respeta la ruta solicitada', async () => {
  const token = backendAutenticado('CONSULTOR', 'beto@iso.test', 'jwt-recarga')
  window.history.replaceState({}, '', '/tablero')

  render(<App />)

  expect(await screen.findByRole('heading', { name: 'Tablero y reportes' })).toBeInTheDocument()
  expect(window.location.pathname).toBe('/tablero')

  const refresh = llamadasA('/api/v1/auth/refresh')
  const me = llamadasA('/api/v1/auth/me')
  expect(refresh).toHaveLength(1)
  expect(me).toHaveLength(1)
  expect(cabeceras(me[0][1]).Authorization).toBe(`Bearer ${token}`)
})

test('una sesión persistida vieja no se confía y se descarta sin usarla', async () => {
  const falsa = JSON.stringify({
    token: 'jwt-robado-de-storage',
    usuario: { nombre: 'Admin Falso', correo: 'admin@test', rol: 'ADMINISTRADOR' },
  })
  sessionStorage.setItem('iso-guia-sesion', falsa)
  localStorage.setItem('iso-guia-sesion', falsa)
  backendAnonimo()

  render(<App />)
  await esperarLogin()

  expect(sessionStorage.getItem('iso-guia-sesion')).toBeNull()
  expect(localStorage.getItem('iso-guia-sesion')).toBeNull()
  expect(llamadasA('/api/v1/auth/me')).toHaveLength(0)
  expect(obtenerTokenAcceso()).toBeNull()
})

test('logout envía Bearer autenticado, limpia la UI y no deja token', async () => {
  const token = backendAutenticado('EVALUADOR')

  render(<App />)
  expect(await screen.findByRole('heading', { name: 'Inicio' })).toBeInTheDocument()

  await userEvent.setup().click(screen.getByRole('button', { name: 'Cerrar sesión' }))

  await esperarLogin()
  expect(window.location.pathname).toBe('/login')
  expect(obtenerTokenAcceso()).toBeNull()

  const logout = llamadasA('/api/v1/auth/logout')
  expect(logout).toHaveLength(1)
  expect(logout[0][1]?.method).toBe('POST')
  expect(cabeceras(logout[0][1]).Authorization).toBe(`Bearer ${token}`)
})

test('si el logout falla, igualmente cierra la sesión local', async () => {
  backendAutenticado('CONSULTOR')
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
        ...usuarioApi('CONSULTOR'),
        active: true,
        createdAt: '2026-01-01T00:00:00Z',
      }))
    }
    if (url === '/api/v1/auth/logout') return Promise.reject(new Error('sin red'))
    return Promise.resolve(respuesta(404))
  })

  render(<App />)
  expect(await screen.findByRole('heading', { name: 'Inicio' })).toBeInTheDocument()

  await userEvent.setup().click(screen.getByRole('button', { name: 'Cerrar sesión' }))

  await esperarLogin()
  expect(obtenerTokenAcceso()).toBeNull()
})

test('logout sin red avisa cierre local y una recarga no restaura la cookie', async () => {
  backendAutenticado('EVALUADOR')
  const { unmount } = render(<App />)
  expect(await screen.findByRole('heading', { name: 'Inicio' })).toBeInTheDocument()

  fetchMock.mockImplementation((input) => {
    const url = urlDe(input)
    if (url === '/api/v1/auth/logout') return Promise.reject(new Error('sin red'))
    return Promise.resolve(respuesta(404))
  })

  await userEvent.setup().click(screen.getByRole('button', { name: 'Cerrar sesión' }))
  await esperarLogin()

  expect(await screen.findByRole('status')).toHaveTextContent('no se pudo confirmar la revocación')
  expect(obtenerTokenAcceso()).toBeNull()

  const refreshAntes = llamadasA('/api/v1/auth/refresh').length
  unmount()

  // Simula una recarga: el backend restauraría la cookie, pero el cierre
  // local conocido no debe permitir que la sesión reaparezca en silencio.
  backendAutenticado('EVALUADOR')
  render(<App />)
  await esperarLogin()

  expect(llamadasA('/api/v1/auth/refresh')).toHaveLength(refreshAntes)
  expect(obtenerTokenAcceso()).toBeNull()
})

test('con sesión válida /login redirige a inicio', async () => {
  backendAutenticado('CONSULTOR')
  window.history.replaceState({}, '', '/login')

  render(<App />)

  expect(await screen.findByRole('heading', { name: 'Inicio' })).toBeInTheDocument()
  expect(window.location.pathname).toBe('/')
})

test('ruta desconocida autenticada muestra 404 y permite volver', async () => {
  backendAutenticado('CONSULTOR')
  window.history.replaceState({}, '', '/desconocida')

  render(<App />)

  expect(await screen.findByRole('heading', { name: 'Página no encontrada (404)' })).toBeInTheDocument()
  await userEvent.setup().click(screen.getByRole('link', { name: 'Volver al inicio' }))
  expect(screen.getByRole('heading', { name: 'Inicio' })).toBeInTheDocument()
})

const perfiles: { correo: string; rol: Rol; enlaces: string[] }[] = [
  { correo: 'admin@iso.test', rol: 'ADMINISTRADOR', enlaces: ['Inicio', 'Organizaciones', 'Biblioteca', 'Tablero y reportes', 'Historial', 'Administración'] },
  { correo: 'evaluador@iso.test', rol: 'EVALUADOR', enlaces: ['Inicio', 'Organizaciones', 'Biblioteca', 'Listas de verificación', 'Tablero y reportes', 'Historial'] },
  { correo: 'consultor@iso.test', rol: 'CONSULTOR', enlaces: ['Inicio', 'Organizaciones', 'Biblioteca', 'Tablero y reportes', 'Historial'] },
]

test.each(perfiles)('$rol conserva exactamente los enlaces permitidos y no otros', async ({ correo, rol, enlaces }) => {
  backendAutenticado(rol, correo)

  render(<App />)

  expect(await screen.findByRole('heading', { name: 'Inicio' })).toBeInTheDocument()
  const navegacion = within(screen.getByRole('navigation', { name: 'Navegación principal' }))
  expect(navegacion.getAllByRole('link').map((enlace) => enlace.textContent)).toEqual(enlaces)
})

const rutas = [
  { ruta: '/organizaciones', titulo: 'Organizaciones', permitidos: ['ADMINISTRADOR', 'EVALUADOR', 'CONSULTOR'] },
  { ruta: '/biblioteca', titulo: 'Biblioteca', permitidos: ['ADMINISTRADOR', 'EVALUADOR', 'CONSULTOR'] },
  { ruta: '/evaluaciones', titulo: 'Listas de verificación', permitidos: ['EVALUADOR'] },
  { ruta: '/tablero', titulo: 'Tablero y reportes', permitidos: ['ADMINISTRADOR', 'EVALUADOR', 'CONSULTOR'] },
  { ruta: '/historial', titulo: 'Historial de evaluaciones', permitidos: ['ADMINISTRADOR', 'EVALUADOR', 'CONSULTOR'] },
  { ruta: '/administracion', titulo: 'Administración', permitidos: ['ADMINISTRADOR'] },
]

for (const perfil of perfiles) {
  test.each(rutas)(`${perfil.rol} en $ruta respeta ARQ-01`, async ({ ruta, titulo, permitidos }) => {
    backendAutenticado(perfil.rol, perfil.correo)
    window.history.replaceState({}, '', ruta)

    render(<App />)

    const permitido = permitidos.includes(perfil.rol)
    expect(await screen.findByRole('heading', {
      name: permitido ? titulo : 'Acceso denegado (403)',
    })).toBeInTheDocument()
    expect(window.location.pathname).toBe(permitido ? ruta : '/no-autorizado')
  })
}
