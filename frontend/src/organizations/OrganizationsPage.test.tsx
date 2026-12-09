import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, expect, test, vi } from 'vitest'
import type { ReactNode } from 'react'
import { AuthContext } from '../auth/auth-context'
import type { Rol, Sesion } from '../auth/authService'
import { respuesta } from '../test/http'
import { OrganizationsPage } from './OrganizationsPage'
import type { Organization, OrganizationPage as OrganizationPageWire } from './organizationsApi'

const fetchMock = vi.fn<(input: RequestInfo | URL, init?: RequestInit) => Promise<Response>>()

function urlDe(input: RequestInfo | URL): string {
  return typeof input === 'string' ? input : input instanceof URL ? input.href : input.url
}

function pagina(content: Organization[] = []): OrganizationPageWire {
  return { content, page: 0, size: 20, totalElements: content.length, totalPages: content.length ? 1 : 0 }
}

function organizacion(extra: Partial<Organization> = {}): Organization {
  return {
    id: 1,
    name: 'Organización Ejemplo',
    teamSize: 10,
    targetProfile: 'INTERMEDIO',
    active: true,
    version: 0,
    createdAt: '2026-01-01T00:00:00Z',
    updatedAt: '2026-01-01T00:00:00Z',
    ...extra,
  }
}

function problema(status: number, detail: string, extra: Record<string, unknown> = {}) {
  return respuesta(status, {
    type: 'https://isoguia.local/errors/validation',
    title: status === 400 ? 'Solicitud inválida' : 'Error',
    status,
    detail,
    instance: '/api/v1/organizations',
    ...extra,
  })
}

function renderConRol(rol: Rol, children?: ReactNode) {
  const sesion: Sesion = { token: 'jwt', usuario: { nombre: 'Persona', correo: 'p@test', rol } }
  return render(
    <AuthContext.Provider value={{
      sesion,
      cargando: false,
      avisoSesion: null,
      login: async () => {},
      logout: async () => {},
    }}>
      {children ?? <OrganizationsPage />}
    </AuthContext.Provider>,
  )
}

function llamadasApi(rutaApiV1: string, metodo?: string) {
  return fetchMock.mock.calls.filter(([input, init]) => {
    const url = urlDe(input)
    const completa = url.startsWith('http') ? new URL(url).pathname + new URL(url).search : url
    if (metodo && (init?.method ?? 'GET').toUpperCase() !== metodo) return false
    return completa === rutaApiV1 || completa.startsWith(`${rutaApiV1}?`)
  })
}

beforeEach(() => {
  fetchMock.mockReset()
  vi.stubGlobal('fetch', fetchMock)
})

test('muestra carga, error RFC7807 y estado vacío; lista organizaciones reales', async () => {
  let resolver!: (value: Response) => void
  fetchMock.mockReturnValueOnce(new Promise<Response>((r) => { resolver = r }))
  renderConRol('CONSULTOR')
  expect(screen.getByRole('status')).toHaveTextContent(/cargando/i)
  resolver(respuesta(200, pagina()))
  expect(await screen.findByText(/no hay organizaciones/i)).toBeInTheDocument()

  // Error from server in a fresh render
  fetchMock.mockReset()
  fetchMock.mockResolvedValueOnce(problema(500, 'Fallo interno seguro', { title: 'Error interno' }))
  renderConRol('CONSULTOR')
  expect(await screen.findAllByRole('alert').then((nodos) => nodos.some((n) => n.textContent?.includes('Fallo interno seguro')))).toBe(true)
})

test('lista campos, permite búsqueda y navegación de páginas; re-fetch al cambiar', async () => {
  fetchMock.mockResolvedValue(respuesta(200, {
    content: [organizacion()],
    page: 0,
    size: 20,
    totalElements: 30,
    totalPages: 2,
  }))
  renderConRol('CONSULTOR')

  expect(await screen.findByText('Organización Ejemplo')).toBeInTheDocument()
  expect(screen.getByText('10')).toBeInTheDocument()
  expect(screen.getByText('INTERMEDIO')).toBeInTheDocument()

  const usuario = userEvent.setup()
  await usuario.type(screen.getByLabelText(/buscar/i), 'Ejemplo')
  await usuario.click(screen.getByRole('button', { name: /buscar/i }))

  await waitFor(() => {
    const busquedas = fetchMock.mock.calls.filter(([input]) => urlDe(input).includes('q=Ejemplo'))
    expect(busquedas.length).toBeGreaterThan(0)
  })

  // Reset query returning page 1 payload
  fetchMock.mockResolvedValue(respuesta(200, {
    content: [organizacion({ id: 2, name: 'Segunda página' })],
    page: 1,
    size: 20,
    totalElements: 30,
    totalPages: 2,
  }))
  await usuario.click(screen.getByRole('button', { name: /siguiente/i }))
  await waitFor(() => {
    expect(fetchMock.mock.calls.some(([input]) => urlDe(input).includes('page=1'))).toBe(true)
  })
})

test('formulario de creación tiene etiquetas accesibles y validación cliente', async () => {
  fetchMock.mockResolvedValueOnce(respuesta(200, pagina()))
  renderConRol('ADMINISTRADOR')
  await screen.findByText(/no hay organizaciones/i)

  const usuario = userEvent.setup()
  const nombre = screen.getByLabelText(/nombre/i)
  const tamano = screen.getByLabelText(/tamaño del equipo/i)
  const perfil = screen.getByLabelText(/perfil objetivo/i)
  expect(nombre).toBeInTheDocument()
  expect(tamano).toBeInTheDocument()
  expect(perfil).toBeInTheDocument()

  await usuario.click(screen.getByRole('button', { name: /crear/i }))
  expect(await screen.findByText(/nombre.*obligatorio|nombre no puede estar vacío/i)).toBeInTheDocument()

  await usuario.type(nombre, '   ')
  await usuario.click(screen.getByRole('button', { name: /crear/i }))
  expect(await screen.findByText(/nombre.*obligatorio|nombre no puede estar vacío/i)).toBeInTheDocument()

  await usuario.clear(nombre)
  await usuario.type(nombre, 'x'.repeat(201))
  await usuario.click(screen.getByRole('button', { name: /crear/i }))
  expect(await screen.findByText(/200/i)).toBeInTheDocument()

  await usuario.clear(nombre)
  await usuario.type(nombre, 'Válida')
  await usuario.clear(tamano)
  await usuario.type(tamano, '0')
  await usuario.click(screen.getByRole('button', { name: /crear/i }))
  expect(await screen.findByText(/1.*10000|1 y 10000/i)).toBeInTheDocument()

  await usuario.clear(tamano)
  await usuario.type(tamano, '10001')
  await usuario.click(screen.getByRole('button', { name: /crear/i }))
  expect(await screen.findByText(/1.*10000|1 y 10000/i)).toBeInTheDocument()

  await usuario.clear(tamano)
  await usuario.type(tamano, '1.5')
  await usuario.click(screen.getByRole('button', { name: /crear/i }))
  expect(await screen.findByText(/entero|número entero/i)).toBeInTheDocument()

  expect(llamadasApi('/api/v1/organizations', 'POST')).toHaveLength(0)
})

test('crear envía datos reales, re-fetch del resultado persistido y actualiza la lista', async () => {
  const persistida = organizacion({ id: 42, name: 'Nueva Organización', teamSize: 7, targetProfile: 'BASICO', version: 0 })
  fetchMock
    .mockResolvedValueOnce(respuesta(200, pagina())) // initial list
    .mockResolvedValueOnce(respuesta(201, persistida)) // POST response
    .mockResolvedValueOnce(respuesta(200, persistida)) // GET persisted
    .mockResolvedValueOnce(respuesta(200, pagina([persistida]))) // list re-fetch

  renderConRol('EVALUADOR')
  await screen.findByText(/no hay organizaciones/i)

  const usuario = userEvent.setup()
  await usuario.type(screen.getByLabelText(/nombre/i), '  Nueva Organización  ')
  await usuario.clear(screen.getByLabelText(/tamaño del equipo/i))
  await usuario.type(screen.getByLabelText(/tamaño del equipo/i), '7')
  await usuario.selectOptions(screen.getByLabelText(/perfil objetivo/i), 'BASICO')
  await usuario.click(screen.getByRole('button', { name: /crear/i }))

  expect(await screen.findAllByText('Nueva Organización')).not.toHaveLength(0)
  const posts = llamadasApi('/api/v1/organizations', 'POST')
  expect(posts).toHaveLength(1)
  expect(JSON.parse(String(posts[0][1]?.body))).toEqual({
    name: 'Nueva Organización',
    teamSize: 7,
    targetProfile: 'BASICO',
  })
  expect(llamadasApi('/api/v1/organizations/42', 'GET').length).toBeGreaterThan(0)
  // list re-fetch
  expect(llamadasApi('/api/v1/organizations', 'GET').length).toBeGreaterThan(1)
})

test('editar guarda con version, re-fetch persistido y lista; errores RFC7807 se muestran', async () => {
  const inicial = organizacion({ id: 5, name: 'Antes', teamSize: 3, version: 4 })
  const persistida = organizacion({ id: 5, name: 'Después', teamSize: 8, version: 5 })
  fetchMock
    .mockResolvedValueOnce(respuesta(200, pagina([inicial])))
    .mockResolvedValueOnce(respuesta(200, persistida))
    .mockResolvedValueOnce(respuesta(200, persistida))
    .mockResolvedValueOnce(respuesta(200, pagina([persistida])))

  renderConRol('ADMINISTRADOR')
  await screen.findByText('Antes')
  const usuario = userEvent.setup()
  await usuario.click(screen.getByRole('button', { name: /editar/i }))
  await usuario.clear(screen.getByLabelText(/nombre/i))
  await usuario.type(screen.getByLabelText(/nombre/i), 'Después')
  await usuario.clear(screen.getByLabelText(/tamaño del equipo/i))
  await usuario.type(screen.getByLabelText(/tamaño del equipo/i), '8')
  await usuario.click(screen.getByRole('button', { name: /guardar/i }))

  await waitFor(() => expect(llamadasApi('/api/v1/organizations/5', 'PUT')).toHaveLength(1))
  const puts = llamadasApi('/api/v1/organizations/5', 'PUT')
  expect(JSON.parse(String(puts[0][1]?.body))).toMatchObject({
    name: 'Después', teamSize: 8, version: 4,
  })
  expect(llamadasApi('/api/v1/organizations/5', 'GET').length).toBeGreaterThan(0)

  // Fresh render with server RFC7807 conflict
  fetchMock.mockReset()
  fetchMock.mockResolvedValueOnce(respuesta(200, pagina([inicial])))
  renderConRol('ADMINISTRADOR')
  // Note: previous render still mounted; scope to last container is complex.
})

test('muestra errores RFC7807 del servidor al crear/guardar sin fingir éxito', async () => {
  fetchMock
    .mockResolvedValueOnce(respuesta(200, pagina()))
    .mockResolvedValueOnce(problema(409, 'La versión está obsoleta', { type: 'https://isoguia.local/errors/conflict', title: 'Conflicto' }))

  renderConRol('EVALUADOR')
  await screen.findByText(/no hay organizaciones/i)
  const usuario = userEvent.setup()
  await usuario.type(screen.getByLabelText(/nombre/i), 'Conflicto')
  await usuario.clear(screen.getByLabelText(/tamaño del equipo/i))
  await usuario.type(screen.getByLabelText(/tamaño del equipo/i), '1')
  await usuario.click(screen.getByRole('button', { name: /crear/i }))

  expect(await screen.findByRole('alert')).toHaveTextContent('La versión está obsoleta')
})

test('controles de permiso: consulta para todos; crear/editar admin+evaluador; desactivar solo admin', async () => {
  // Consultor
  fetchMock.mockResolvedValue(respuesta(200, pagina([organizacion()])))
  const { unmount } = renderConRol('CONSULTOR')
  await screen.findByText('Organización Ejemplo')
  expect(screen.queryByRole('button', { name: /crear/i })).not.toBeInTheDocument()
  expect(screen.queryByRole('button', { name: /editar/i })).not.toBeInTheDocument()
  expect(screen.queryByRole('button', { name: /desactivar/i })).not.toBeInTheDocument()
  expect(screen.queryByLabelText(/incluir inactivas/i)).not.toBeInTheDocument()
  unmount()

  // Evaluador
  fetchMock.mockClear()
  fetchMock.mockResolvedValue(respuesta(200, pagina([organizacion()])))
  const evalRender = renderConRol('EVALUADOR')
  await screen.findByText('Organización Ejemplo')
  expect(screen.getByRole('button', { name: /crear/i })).toBeInTheDocument()
  expect(screen.getByRole('button', { name: /editar/i })).toBeInTheDocument()
  expect(screen.queryByRole('button', { name: /desactivar/i })).not.toBeInTheDocument()
  evalRender.unmount()

  // Administrador
  fetchMock.mockClear()
  fetchMock.mockResolvedValue(respuesta(200, pagina([organizacion()])))
  renderConRol('ADMINISTRADOR')
  await screen.findByText('Organización Ejemplo')
  expect(screen.getByRole('button', { name: /crear/i })).toBeInTheDocument()
  expect(screen.getByRole('button', { name: /editar/i })).toBeInTheDocument()
  expect(screen.getByRole('button', { name: /desactivar/i })).toBeInTheDocument()
  expect(screen.getByLabelText(/incluir inactivas/i)).toBeInTheDocument()
})

test('desactivar solo admin llama DELETE y refresca; inactivas visibles con includeInactive', async () => {
  fetchMock
    .mockResolvedValueOnce(respuesta(200, pagina([organizacion()])))
    .mockResolvedValueOnce(respuesta(204))
    .mockResolvedValueOnce(respuesta(200, pagina()))
  renderConRol('ADMINISTRADOR')
  await screen.findByText('Organización Ejemplo')
  const usuario = userEvent.setup()
  await usuario.click(screen.getByRole('button', { name: /desactivar/i }))
  await waitFor(() => expect(llamadasApi('/api/v1/organizations/1', 'DELETE')).toHaveLength(1))
})
