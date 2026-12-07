import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import type { Rol } from './auth/authService'
import { expect, test, vi } from 'vitest'
import App from './App'

const perfiles: { correo: string; rol: Rol; enlaces: string[] }[] = [
  { correo: 'admin@iso-guia.test', rol: 'ADMINISTRADOR', enlaces: ['Inicio', 'Biblioteca', 'Tablero y reportes', 'Administración'] },
  { correo: 'evaluador@iso-guia.test', rol: 'EVALUADOR', enlaces: ['Inicio', 'Biblioteca', 'Listas de verificación', 'Tablero y reportes'] },
  { correo: 'consultor@iso-guia.test', rol: 'CONSULTOR', enlaces: ['Inicio', 'Biblioteca', 'Tablero y reportes'] },
]

function guardarSesion(rol: Rol) {
  sessionStorage.setItem('iso-guia-sesion', JSON.stringify({
    token: 'token-simulado', usuario: { nombre: 'Persona Demo', correo: 'persona@test', rol },
  }))
}

async function enviarLogin(correo: string, contrasena = 'demo1234') {
  const usuario = userEvent.setup()
  await usuario.type(screen.getByLabelText('Correo'), correo)
  await usuario.type(screen.getByLabelText('Contraseña'), contrasena)
  await usuario.click(screen.getByRole('button', { name: 'Ingresar' }))
  return usuario
}

test.each(perfiles)('login $rol persiste sesión y muestra solo navegación permitida', async ({ correo, rol, enlaces }) => {
  render(<App />)
  await enviarLogin(correo)
  expect(await screen.findByRole('heading', { name: 'Inicio' })).toBeInTheDocument()
  expect(JSON.parse(sessionStorage.getItem('iso-guia-sesion')!).usuario.rol).toBe(rol)
  const navegacion = within(screen.getByRole('navigation', { name: 'Navegación principal' }))
  expect(navegacion.getAllByRole('link').map((enlace) => enlace.textContent)).toEqual(enlaces)
})

test.each([
  ['admin@iso-guia.test', 'incorrecta'],
  ['desconocido@iso-guia.test', 'demo1234'],
])('credenciales incorrectas %s no crean sesión', async (correo, contrasena) => {
  render(<App />)
  await enviarLogin(correo, contrasena)
  expect(await screen.findByRole('alert')).toHaveTextContent('Correo o contraseña incorrectos')
  expect(sessionStorage.getItem('iso-guia-sesion')).toBeNull()
  expect(window.location.pathname).toBe('/login')
})

test('logout borra sesión y bloquea ruta tras recargar', async () => {
  guardarSesion('EVALUADOR')
  window.history.replaceState({}, '', '/evaluaciones')
  const vista = render(<App />)
  await userEvent.setup().click(screen.getByRole('button', { name: 'Cerrar sesión' }))
  expect(screen.getByRole('button', { name: 'Ingresar' })).toBeInTheDocument()
  expect(sessionStorage.getItem('iso-guia-sesion')).toBeNull()
  vista.unmount()
  window.history.replaceState({}, '', '/evaluaciones')
  render(<App />)
  expect(window.location.pathname).toBe('/login')
})

test.each(['/', '/biblioteca', '/evaluaciones', '/tablero', '/administracion', '/no-autorizado', '/desconocida'])('anónimo en %s redirige a login', (ruta) => {
  window.history.replaceState({}, '', ruta)
  render(<App />)
  expect(screen.getByRole('button', { name: 'Ingresar' })).toBeInTheDocument()
  expect(window.location.pathname).toBe('/login')
})

// Expectativas independientes de MODULOS: fijan ARQ-01 §4.2 sin cambiar permisos.
const rutas = [
  { ruta: '/biblioteca', titulo: 'Biblioteca', permitidos: ['ADMINISTRADOR', 'EVALUADOR', 'CONSULTOR'] },
  { ruta: '/evaluaciones', titulo: 'Listas de verificación', permitidos: ['EVALUADOR'] },
  { ruta: '/tablero', titulo: 'Tablero y reportes', permitidos: ['ADMINISTRADOR', 'EVALUADOR', 'CONSULTOR'] },
  { ruta: '/administracion', titulo: 'Administración', permitidos: ['ADMINISTRADOR'] },
]
for (const perfil of perfiles) {
  test.each(rutas)(`${perfil.rol} acceso directo a $ruta respeta ARQ-01`, ({ ruta, titulo, permitidos }) => {
    guardarSesion(perfil.rol)
    window.history.replaceState({}, '', ruta)
    render(<App />)
    const permitido = permitidos.includes(perfil.rol)
    expect(screen.getByRole('heading', { name: permitido ? titulo : 'Acceso denegado (403)' })).toBeInTheDocument()
    expect(window.location.pathname).toBe(permitido ? ruta : '/no-autorizado')
  })
}

test('sesión válida se restaura y /login redirige a inicio', () => {
  guardarSesion('CONSULTOR')
  window.history.replaceState({}, '', '/login')
  render(<App />)
  expect(screen.getByRole('heading', { name: 'Inicio' })).toBeInTheDocument()
  expect(window.location.pathname).toBe('/')
})

test('ruta desconocida autenticada muestra 404 y permite volver', async () => {
  guardarSesion('CONSULTOR')
  window.history.replaceState({}, '', '/desconocida')
  render(<App />)
  expect(screen.getByRole('heading', { name: 'Página no encontrada (404)' })).toBeInTheDocument()
  await userEvent.setup().click(screen.getByRole('link', { name: 'Volver al inicio' }))
  expect(screen.getByRole('heading', { name: 'Inicio' })).toBeInTheDocument()
})

test('login identifica la demo y advierte que no autentica contra backend', () => {
  render(<App />)
  expect(screen.getByText('Modo demo: sin autenticación real ni conexión al backend.')).toBeInTheDocument()
})

test('login desactivado informa la limitación y no permite enviar', () => {
  vi.stubEnv('VITE_ENABLE_DEMO_AUTH', 'false')
  render(<App />)
  expect(screen.getByText('Inicio de sesión demo desactivado. La autenticación real aún no está integrada.')).toBeInTheDocument()
  expect(screen.getByRole('button', { name: 'Ingresar' })).toBeDisabled()
})

test('demo desactivado no restaura una sesión previa', () => {
  vi.stubEnv('DEV', false)
  vi.stubEnv('VITE_ENABLE_DEMO_AUTH', undefined)
  sessionStorage.setItem('iso-guia-sesion', JSON.stringify({
    token: 'token-simulado',
    usuario: { nombre: 'Admin Demo', correo: 'admin@iso-guia.test', rol: 'ADMINISTRADOR' },
  }))
  render(<App />)
  expect(screen.getByRole('button', { name: 'Ingresar' })).toBeInTheDocument()
  expect(sessionStorage.getItem('iso-guia-sesion')).toBeNull()
})

test.each(['{', 'null', '[]', '42', '"sesion"',
  '{"token":"x","usuario":null}',
  '{"token":"","usuario":{"nombre":"A","correo":"a@test","rol":"CONSULTOR"}}',
  '{"token":"x","usuario":{"nombre":"A","correo":"a@test","rol":"ROOT"}}',
  '{"token":"x","usuario":{"nombre":4,"correo":"a@test","rol":"CONSULTOR"}}',
])('descarta sesión inválida %s y borra almacenamiento', (guardada) => {
  sessionStorage.setItem('iso-guia-sesion', guardada)
  render(<App />)
  expect(screen.getByRole('button', { name: 'Ingresar' })).toBeInTheDocument()
  expect(sessionStorage.getItem('iso-guia-sesion')).toBeNull()
})

test('descarta JSON válido con estructura de sesión incorrecta sin romper UI', () => {
  sessionStorage.setItem('iso-guia-sesion', '{}')
  render(<App />)
  expect(screen.getByRole('button', { name: 'Ingresar' })).toBeInTheDocument()
  expect(sessionStorage.getItem('iso-guia-sesion')).toBeNull()
})
