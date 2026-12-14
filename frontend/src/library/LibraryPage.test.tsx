import { render, screen, within, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, expect, test, vi } from 'vitest'
import { LibraryPage } from './LibraryPage'
import { StandardPartPage } from './StandardPartPage'
import { AuthContext } from '../auth/auth-context'

const family = { id: 1, code: 'F', name: 'Familia real' }
const one = { id: 1, code: 'A-1', title: 'Norma real', edition: '2024', documentType: 'STANDARD', accessType: 'GRATUITO', sourceStatus: 'VERIFIED', family, active: true }
const two = { ...one, id: 2, code: 'A-2', title: 'Otra norma', accessType: 'PAGO' }
const map = { families: [{ family, standards: [one, two] }], relations: [{ fromStandardId: 1, toStandardId: 2, relationType: 'COMPLEMENTA' }] }
const page = (content = [one], number = 0, totalPages = 2) => ({ content, page: number, size: 1, totalElements: totalPages, totalPages })
function response(data: unknown, status = 200) { return new Response(JSON.stringify(data), { status, headers: { 'Content-Type': 'application/json' } }) }
function renderLibrary(route = '/biblioteca') {
  return render(<AuthContext.Provider value={{
    sesion: { token: 'test-token', usuario: { nombre: 'Eva', correo: 'eva@example.test', rol: 'EVALUADOR' } },
    cargando: false, avisoSesion: null, login: vi.fn(), logout: vi.fn(),
  }}><MemoryRouter initialEntries={[route]}><Routes><Route path="/biblioteca" element={<LibraryPage />} /><Route path="/biblioteca/:codigo" element={<StandardPartPage />} /></Routes></MemoryRouter></AuthContext.Provider>)
}
afterEach(() => vi.unstubAllGlobals())

test('carga datos públicos reales, relaciones y páginas del servidor', async () => {
  const fetcher = vi.fn(async (input: RequestInfo | URL) => {
    const url = String(input)
    if (url.includes('/catalog/map')) return response(map)
    if (url.includes('/families')) return response([family])
    return response(url.includes('page=1') ? page([two], 1) : page())
  })
  vi.stubGlobal('fetch', fetcher)
  renderLibrary()
  expect(await screen.findByRole('heading', { name: 'Familia real' })).toBeInTheDocument()
  const catalog = screen.getByRole('region', { name: 'Catálogo' })
  const primeraTarjeta = within(catalog).getByText('A-1').closest('a')!
  expect(within(primeraTarjeta).getByText('GRATUITO').parentElement).toHaveClass('access-pill', 'access-gratuito')
  expect(primeraTarjeta.querySelector('.access-pill-icon')).not.toBeNull()
  const relaciones = screen.getByRole('region', { name: 'Relaciones entre normas' })
  expect(within(relaciones).getByText('1 relación')).toBeInTheDocument()
  expect(within(relaciones).queryByText('Complementa a')).not.toBeInTheDocument()
  const selector = within(relaciones).getByLabelText('Norma')
  await userEvent.selectOptions(selector, '1')
  expect(within(relaciones).getByText('Complementa a')).toBeInTheDocument()
  expect(within(relaciones).getByText('1 norma relacionada')).toBeInTheDocument()
  expect(within(relaciones).getByRole('link', { name: 'A-2: Otra norma' })).toBeInTheDocument()
  expect(within(relaciones).queryByRole('link', { name: 'A-1: Norma real' })).not.toBeInTheDocument()
  await userEvent.selectOptions(selector, '2')
  expect(within(relaciones).getByText('Complementada por')).toBeInTheDocument()
  expect(within(relaciones).getByRole('link', { name: 'A-1: Norma real' })).toBeInTheDocument()
  await userEvent.click(screen.getByRole('button', { name: /siguiente/i }))
  expect(await within(catalog).findByText('A-2')).toBeInTheDocument()
  const segundaTarjeta = within(catalog).getByText('A-2').closest('a')!
  expect(within(segundaTarjeta).getByText('PAGO').parentElement).toHaveClass('access-pill', 'access-pago')
  expect(segundaTarjeta.querySelector('.access-pill-icon')).not.toBeNull()
  expect(fetcher.mock.calls.some(([url]) => String(url).includes('page=1'))).toBe(true)
})

test('muestra error sin recurrir al catálogo local', async () => {
  vi.stubGlobal('fetch', vi.fn(async () => response({}, 500)))
  renderLibrary()
  expect(await screen.findAllByRole('alert')).not.toHaveLength(0)
  expect(screen.queryByText('29110-1-1')).not.toBeInTheDocument()
})

test('abre la ficha desde la biblioteca con la API de detalle y no inventa un enlace oficial', async () => {
  const detail = { ...one, officialUrl: null, audience: 'Audiencia', purpose: 'Propósito real', introduction: 'Introducción', contentSummary: 'Contenido', sourceCitation: 'Cita', relatedStandards: [{ id: 2, code: 'A-2', title: 'Otra norma', relationType: 'COMPLEMENTA', description: null }] }
  vi.stubGlobal('fetch', vi.fn(async (input: RequestInfo | URL) => {
    const url = String(input)
    if (url.endsWith('/standards/1')) return response(detail)
    if (url.includes('/catalog/map')) return response(map)
    if (url.includes('/families')) return response([family])
    return response(page())
  }))
  renderLibrary()
  const catalog = await screen.findByRole('region', { name: 'Catálogo' })
  await userEvent.click(await within(catalog).findByRole('link', { name: /Norma real/ }))
  expect(await screen.findByRole('heading', { level: 1, name: 'Norma real' })).toBeInTheDocument()
  expect(screen.getByText('Propósito real')).toBeInTheDocument()
  expect(screen.queryByRole('link', { name: 'Abrir sitio oficial' })).not.toBeInTheDocument()
  expect(screen.getByText(/Complementa a/)).toBeInTheDocument()
})

test('ignora resultados obsoletos de búsqueda y muestra vacío', async () => {
  let resolveOld!: (response: Response) => void
  const old = new Promise<Response>((resolve) => { resolveOld = resolve })
  vi.stubGlobal('fetch', vi.fn((input: RequestInfo | URL) => {
    const url = String(input)
    if (url.includes('/catalog/map')) return Promise.resolve(response(map))
    if (url.includes('/families')) return Promise.resolve(response([family]))
    if (url.includes('q=viejo')) return old
    if (url.includes('q=nuevo')) return Promise.resolve(response(page([], 0, 0)))
    return Promise.resolve(response(page()))
  }))
  renderLibrary()
  await screen.findByRole('heading', { name: 'Familia real' })
  const input = screen.getByLabelText(/buscar en la biblioteca/i)
  await userEvent.type(input, 'viejo')
  await userEvent.clear(input)
  await userEvent.type(input, 'nuevo')
  expect(await screen.findByText(/sin resultados/i)).toBeInTheDocument()
  resolveOld(response(page([one])))
  await waitFor(() => expect(screen.getByText(/sin resultados/i)).toBeInTheDocument())
})


test('el mapa usa todos los resultados filtrados, no solo la página visible', async () => {
  const third = { ...two, id: 3, code: 'A-3' }
  vi.stubGlobal('fetch', vi.fn(async (input: RequestInfo | URL) => {
    const url = new URL(String(input), 'http://localhost')
    if (url.pathname.endsWith('/catalog/map')) return response({ families: [{ family, standards: [one, two, third] }], relations: [...map.relations, { fromStandardId: 2, toStandardId: 3, relationType: 'OTRA' }] })
    if (url.pathname.endsWith('/families')) return response([family])
    if (url.searchParams.get('q')) {
      if (url.searchParams.get('size') === '100') return response({ ...page(url.searchParams.get('page') === '1' ? [third] : [two]), totalElements: 101, totalPages: 2 })
      return response(page([two]))
    }
    return response(page())
  }))
  renderLibrary()
  await screen.findByRole('heading', { name: 'Familia real' })
  await userEvent.type(screen.getByLabelText(/buscar en la biblioteca/i), 'busqueda')
  const region = screen.getByRole('region', { name: 'Mapa del catálogo' })
  await waitFor(() => expect(within(region).getByRole('link', { name: /Abrir A-3/ })).toBeInTheDocument())
  expect(within(region).queryByRole('link', { name: /Abrir A-1/ })).not.toBeInTheDocument()
  expect(within(region).queryByText(/Complementa a/)).not.toBeInTheDocument()
  expect(within(region).queryByText(/OTRA/)).not.toBeInTheDocument()
  await userEvent.selectOptions(within(region).getByLabelText('Norma'), '2')
  expect(within(region).getByText(/OTRA/)).toBeInTheDocument()
  expect(within(region).queryByText(/Complementa a/)).not.toBeInTheDocument()
})


test('agrupa las tarjetas del catálogo por tipo de documento', async () => {
  const guide = { ...two, documentType: 'GUIA' }
  vi.stubGlobal('fetch', vi.fn(async (input: RequestInfo | URL) => {
    const url = String(input)
    if (url.includes('/catalog/map')) return response(map)
    if (url.includes('/families')) return response([family])
    return response(page([one, guide], 0, 1))
  }))
  renderLibrary()
  const catalog = screen.getByRole('region', { name: 'Catálogo' })
  const heading = await within(catalog).findByRole('heading', { name: 'Guías' })
  expect(within(heading.closest('section')!).getByText('A-2')).toBeInTheDocument()
  expect(within(heading.closest('section')!).queryByText('A-1')).not.toBeInTheDocument()
})


test('mantiene el foco de paginación durante la carga y anuncia el resultado', async () => {
  let finish!: (r: Response) => void
  const pending = new Promise<Response>(resolve => { finish = resolve })
  vi.stubGlobal('fetch', vi.fn((input: RequestInfo | URL) => {
    const url = String(input)
    if (url.includes('/catalog/map')) return Promise.resolve(response(map))
    if (url.includes('/families')) return Promise.resolve(response([family]))
    if (url.includes('page=1')) return pending
    return Promise.resolve(response(page()))
  }))
  renderLibrary()
  const next = await screen.findByRole('button', { name: 'Siguiente' })
  await userEvent.click(next)
  expect(next).toHaveFocus()
  expect(next).toBeInTheDocument()
  finish(response(page([two], 1)))
  await waitFor(() => expect(screen.getByText(/Página 2 de 2/)).toBeInTheDocument())
  expect(next).toHaveFocus()
  expect(screen.getByText(/Página 2 de 2/).closest('[aria-live="polite"]')).not.toBeNull()
})


test('filtra familias y anuncia que el mapa no tiene coincidencias', async () => {
  const secondFamily = { id: 2, code: 'G', name: 'Otra familia' }
  vi.stubGlobal('fetch', vi.fn(async (input: RequestInfo | URL) => {
    const url = new URL(String(input), 'http://localhost')
    if (url.pathname.endsWith('/catalog/map')) return response(map)
    if (url.pathname.endsWith('/families')) return response([family, secondFamily])
    return response(url.searchParams.get('familyId') === '2' ? page([], 0, 0) : page())
  }))
  renderLibrary()
  await screen.findByRole('heading', { name: 'Familia real' })
  await userEvent.selectOptions(screen.getByLabelText('Familia'), '2')
  const region = screen.getByRole('region', { name: 'Mapa del catálogo' })
  await waitFor(() => expect(within(region).getByText('No hay resultados en el mapa.')).toBeInTheDocument())
  expect(within(region).queryByRole('link', { name: /Abrir A-1/ })).not.toBeInTheDocument()
  expect(within(region).getByText('No hay resultados en el mapa.').closest('[aria-live="polite"]')).not.toBeNull()
})
