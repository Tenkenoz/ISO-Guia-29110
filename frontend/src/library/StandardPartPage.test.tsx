import { render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, expect, test, vi } from 'vitest'
import { StandardPartPage } from './StandardPartPage'

const family = { id: 1, code: 'F', name: 'Familia' }
const standard = { id: 1, code: 'A-1', title: 'Norma real', edition: '2024', documentType: 'GUIA', accessType: 'GRATUITO', sourceStatus: 'PENDIENTE', family, active: true, officialUrl: 'https://iso.org/norma' }
const map = { families: [{ family, standards: [standard] }], relations: [] }
const page = (content: unknown[], totalPages = 1) => ({ content, page: 0, size: 100, totalElements: content.length, totalPages })
const response = (data: unknown, status = 200) => new Response(JSON.stringify(data), { status })
function renderDetail() { render(<MemoryRouter initialEntries={['/biblioteca/1']}><Routes><Route path="/biblioteca/:codigo" element={<StandardPartPage />} /></Routes></MemoryRouter>) }
afterEach(() => vi.unstubAllGlobals())

test('recupera la URL del catálogo real e indica que está pendiente de verificación', async () => {
  vi.stubGlobal('fetch', vi.fn(async (input: RequestInfo | URL) => response(String(input).includes('/catalog/map') ? map : page([standard]))))
  renderDetail()
  const link = await screen.findByRole('link', { name: /fuente oficial/i })
  expect(link).toHaveAttribute('href', standard.officialUrl)
  expect(link).toHaveAttribute('rel', expect.stringContaining('noopener'))
  expect(screen.getByText(/pendiente de verificación/i)).toBeInTheDocument()
})


test('busca por ID exacto incluso en páginas posteriores', async () => {
  const other = { ...standard, id: 2, officialUrl: 'https://wrong.example/' }
  vi.stubGlobal('fetch', vi.fn(async (input: RequestInfo | URL) => {
    const url = String(input)
    if (url.includes('/catalog/map')) return response(map)
    return response(url.includes('page=1') ? page([standard], 2) : page([other], 2))
  }))
  renderDetail()
  expect(await screen.findByRole('link', { name: /abrir fuente oficial/i })).toHaveAttribute('href', standard.officialUrl)
})

test('no usa una coincidencia de otra norma', async () => {
  vi.stubGlobal('fetch', vi.fn(async (input: RequestInfo | URL) => response(String(input).includes('/catalog/map') ? map : page([{ ...standard, id: 2 }]))))
  renderDetail()
  expect(await screen.findByText(/fuente no disponible para esta norma/i)).toBeInTheDocument()
  expect(screen.queryByRole('link', { name: /abrir fuente oficial/i })).not.toBeInTheDocument()
})

test.each([null, '', 'javascript:alert(1)', 'data:text/html,abc', '/relativo', 'no es url'])('no enlaza URL ausente o insegura: %s', async (officialUrl) => {
  vi.stubGlobal('fetch', vi.fn(async (input: RequestInfo | URL) => response(String(input).includes('/catalog/map') ? map : page([{ ...standard, officialUrl }]))))
  renderDetail()
  expect(await screen.findByText(/enlace de la fuente no disponible/i)).toBeInTheDocument()
  expect(screen.queryByRole('link', { name: /abrir fuente oficial/i })).not.toBeInTheDocument()
})

test('comunica fallo del catálogo sin usar fuentes simuladas', async () => {
  vi.stubGlobal('fetch', vi.fn(async (input: RequestInfo | URL) => String(input).includes('/catalog/map') ? response(map) : response({}, 500)))
  renderDetail()
  expect(await screen.findByRole('alert')).toHaveTextContent(/no se pudo cargar la fuente/i)
  expect(screen.queryByRole('link', { name: /abrir fuente oficial/i })).not.toBeInTheDocument()
})
