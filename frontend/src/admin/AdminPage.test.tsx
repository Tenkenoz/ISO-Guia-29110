import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { AuthContext } from '../auth/auth-context'
import { respuesta } from '../test/http'
import { AdminPage } from './AdminPage'

const fetchMock = vi.fn<(input: RequestInfo | URL, init?: RequestInit) => Promise<Response>>()

interface Backend {
  usuarioCreado?: () => Response
  familiaCreada?: () => Response
  usuarios?: unknown[]
  familias?: unknown[]
}

const USUARIO_ADMIN = {
  id: 1,
  fullName: 'Administradora Principal',
  email: 'admin@iso.test',
  role: 'ADMINISTRADOR',
  active: true,
  lastLoginAt: null,
  createdAt: '2026-01-01T00:00:00Z',
}

const USUARIO_EVALUADOR = {
  id: 2,
  fullName: 'Evaluador Secundario',
  email: 'evaluador@iso.test',
  role: 'EVALUADOR',
  active: false,
  lastLoginAt: '2026-12-01T10:00:00Z',
  createdAt: '2026-02-01T00:00:00Z',
}

const FAMILIA = {
  id: 1,
  code: 'ISO-IEC-29110',
  name: 'ISO/IEC 29110',
  description: 'Familia principal',
  sortOrder: 0,
}

function urlDe(input: RequestInfo | URL): string {
  return typeof input === 'string' ? input : input instanceof URL ? input.href : input.url
}

function instalarBackend(backend: Backend = {}) {
  fetchMock.mockImplementation((input, init) => {
    const url = urlDe(input)
    const method = init?.method ?? 'GET'
    if (url.startsWith('/api/v1/admin/users') && method === 'GET') {
      return Promise.resolve(respuesta(200, {
        content: backend.usuarios ?? [USUARIO_ADMIN, USUARIO_EVALUADOR],
        page: 0,
        size: 100,
        totalElements: (backend.usuarios ?? [USUARIO_ADMIN, USUARIO_EVALUADOR]).length,
        totalPages: 1,
      }))
    }
    if (url === '/api/v1/admin/users' && method === 'POST') {
      return Promise.resolve(backend.usuarioCreado
        ? backend.usuarioCreado()
        : respuesta(201, {
            id: 3,
            fullName: 'Nueva Persona',
            email: 'nueva@iso.test',
            role: 'EVALUADOR',
            active: true,
            lastLoginAt: null,
            createdAt: '2026-12-12T00:00:00Z',
          }))
    }
    if (url.startsWith('/api/v1/admin/users/') && method === 'PATCH') {
      return Promise.resolve(respuesta(200, { ...USUARIO_EVALUADOR, active: true }))
    }
    if (url === '/api/v1/admin/families' && method === 'GET') {
      return Promise.resolve(respuesta(200, backend.familias ?? [FAMILIA]))
    }
    if (url === '/api/v1/admin/families' && method === 'POST') {
      return Promise.resolve(backend.familiaCreada
        ? backend.familiaCreada()
        : respuesta(201, { ...FAMILIA, id: 9, code: 'NUEVA', name: 'Nueva familia' }))
    }
    if (url.startsWith('/api/v1/admin/standards?')) {
      return Promise.resolve(respuesta(200, {
        content: [],
        page: 0,
        size: 100,
        totalElements: 0,
        totalPages: 0,
      }))
    }
    if (url.startsWith('/api/v1/admin/audit')) {
      return Promise.resolve(respuesta(200, []))
    }
    return Promise.resolve(respuesta(404))
  })
}

function renderAdmin() {
  render(
    <AuthContext.Provider
      value={{
        sesion: {
          token: 'jwt-admin',
          usuario: {
            nombre: USUARIO_ADMIN.fullName,
            correo: USUARIO_ADMIN.email,
            rol: 'ADMINISTRADOR',
          },
        },
        cargando: false,
        avisoSesion: null,
        login: vi.fn(),
        logout: vi.fn(),
      }}
    >
      <AdminPage />
    </AuthContext.Provider>,
  )
}

beforeEach(() => {
  fetchMock.mockReset()
  vi.stubGlobal('fetch', fetchMock)
})

afterEach(() => {
  vi.unstubAllGlobals()
})

test('carga la lista de usuarios sin exponer contraseñas ni hashes', async () => {
  instalarBackend()
  renderAdmin()

  expect(await screen.findByRole('heading', { name: 'Usuarios registrados' })).toBeInTheDocument()
  expect(screen.getByText('Administradora Principal')).toBeInTheDocument()
  expect(screen.getByText('evaluador@iso.test')).toBeInTheDocument()
  expect(screen.queryByText(/contraseña_hash|\$2[aby]\$/i)).not.toBeInTheDocument()
  expect(screen.getByText('2 registros')).toBeInTheDocument()
})

test('valida el formulario antes de llamar a la API', async () => {
  instalarBackend()
  renderAdmin()
  const usuario = userEvent.setup()

  await screen.findByRole('heading', { name: 'Usuarios registrados' })
  await usuario.click(screen.getByRole('button', { name: 'Crear usuario' }))

  expect(screen.getByText('El nombre completo es obligatorio.')).toBeInTheDocument()
  expect(screen.getByText('El correo es obligatorio.')).toBeInTheDocument()
  expect(screen.getByText('La contraseña inicial es obligatoria.')).toBeInTheDocument()
  const llamadasPost = fetchMock.mock.calls.filter(
    ([url, init]) => urlDe(url) === '/api/v1/admin/users' && init?.method === 'POST',
  )
  expect(llamadasPost).toHaveLength(0)
})

test('crea un usuario con el contrato real y confirma la respuesta del servidor', async () => {
  instalarBackend()
  renderAdmin()
  const usuario = userEvent.setup()

  await screen.findByRole('heading', { name: 'Usuarios registrados' })
  await usuario.type(screen.getByLabelText('Nombre completo'), 'Nueva Persona')
  await usuario.type(screen.getByLabelText('Correo'), 'nueva@iso.test')
  await usuario.selectOptions(screen.getByLabelText('Rol asignado'), 'EVALUADOR')
  await usuario.type(screen.getByLabelText('Contraseña inicial'), 'ClaveSegura123')
  await usuario.click(screen.getByRole('button', { name: 'Crear usuario' }))

  expect(await screen.findByText(/creado con contraseña cifrada en el servidor/)).toBeInTheDocument()
  const llamadas = fetchMock.mock.calls.filter(
    ([url, init]) => urlDe(url) === '/api/v1/admin/users' && init?.method === 'POST',
  )
  expect(llamadas).toHaveLength(1)
  expect(JSON.parse(String(llamadas[0][1]?.body))).toEqual({
    fullName: 'Nueva Persona',
    email: 'nueva@iso.test',
    role: 'EVALUADOR',
    password: 'ClaveSegura123',
  })
})

test('cambia de pestaña con teclado y carga familias', async () => {
  instalarBackend()
  renderAdmin()
  const usuario = userEvent.setup()

  await screen.findByRole('heading', { name: 'Usuarios registrados' })
  const pestanaUsuarios = screen.getByRole('tab', { name: 'Usuarios y roles' })
  pestanaUsuarios.focus()
  await usuario.keyboard('{ArrowRight}')

  const pestanaFamilias = screen.getByRole('tab', { name: 'Familias' })
  expect(pestanaFamilias).toHaveAttribute('aria-selected', 'true')
  expect(await screen.findByRole('heading', { name: 'Familias de normas' })).toBeInTheDocument()
  expect(screen.getByText('ISO/IEC 29110')).toBeInTheDocument()
})

test('muestra el conflicto del servidor al intentar duplicar una familia', async () => {
  instalarBackend({
    familiaCreada: () =>
      respuesta(409, {
        type: 'https://isoguia.local/errors/conflict',
        title: 'Conflicto',
        status: 409,
        detail: 'Ya existe un registro con el mismo código.',
      }),
  })
  renderAdmin()
  const usuario = userEvent.setup()

  await screen.findByRole('heading', { name: 'Usuarios registrados' })
  await usuario.click(screen.getByRole('tab', { name: 'Familias' }))
  const formulario = screen.getByRole('form', { name: 'Crear familia' })
  await usuario.type(within(formulario).getByLabelText('Código'), 'ISO-IEC-29110')
  await usuario.type(within(formulario).getByLabelText('Nombre'), 'Duplicada')
  await usuario.click(within(formulario).getByRole('button', { name: 'Crear familia' }))

  const alerta = await screen.findByRole('alert')
  expect(alerta).toHaveTextContent('Ya existe un registro con el mismo código.')
})

test('desactivar y reactivar usa PATCH y anuncia el nuevo estado', async () => {
  instalarBackend()
  renderAdmin()
  const usuario = userEvent.setup()

  await screen.findByRole('heading', { name: 'Usuarios registrados' })
  const fila = screen.getByText('Evaluador Secundario').closest('tr')
  expect(fila).not.toBeNull()
  await usuario.click(within(fila as HTMLElement).getByRole('button', { name: 'Reactivar' }))

  await waitFor(() => {
    const llamadas = fetchMock.mock.calls.filter(
      ([url, init]) => urlDe(url) === '/api/v1/admin/users/2/status' && init?.method === 'PATCH',
    )
    expect(llamadas).toHaveLength(1)
    expect(JSON.parse(String(llamadas[0][1]?.body))).toEqual({ active: true })
  })
  expect(await screen.findByText(/reactivado y verificado en el servidor/)).toBeInTheDocument()
})
