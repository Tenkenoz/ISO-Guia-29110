import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, expect, test, vi } from 'vitest'
import { StandardPartPage } from './StandardPartPage'
import { AuthContext } from '../auth/auth-context'

const family = { id: 1, code: 'ISO-IEC-29110', name: 'ISO/IEC 29110' }

const basica = {
  id: 7,
  code: '29110-5-1-2',
  title: 'Guía del Perfil Básico',
  edition: '2011',
  documentType: 'GUIA',
  accessType: 'GRATUITO',
  sourceStatus: 'VERIFICADO',
  family,
  officialUrl: 'https://www.iso.org/standard/51153.html',
  sourceVerifiedAt: '2026-12-09T18:24:00Z',
  active: true,
  audience: 'VSE que desarrollan software y gestionan un proyecto a la vez.',
  purpose: 'Orienta la aplicación del Perfil Básico.',
  introduction: 'Es la guía central de las listas de verificación.',
  contentSummary: 'Describe los procesos de gestión de proyectos e implementación de software.',
  sourceCitation: 'ISO & IEC. (2011). ISO/IEC TR 29110-5-1-2:2011. https://www.iso.org/standard/51153.html',
  relatedStandards: [
    { id: 3, code: '29110-4-1', title: 'Especificaciones de perfiles', relationType: 'GUIA_DE', description: null },
    { id: 9, code: '29110-5-1-3', title: 'Guía del Perfil Intermedio', relationType: 'AMPLIADA_POR', description: 'El Perfil Intermedio amplía el Básico.' },
  ],
}

const perfiles = {
  ...basica,
  id: 3,
  code: '29110-4-1',
  title: 'Especificaciones de perfiles',
  edition: '2018',
  documentType: 'PERFIL',
  accessType: 'PAGO',
  sourceStatus: 'PENDIENTE',
  sourceVerifiedAt: null,
  relatedStandards: [{ id: 7, code: '29110-5-1-2', title: 'Guía del Perfil Básico', relationType: 'GUIADA_POR', description: null }],
}

const json = (data: unknown, status = 200) => new Response(JSON.stringify(data), { status })

function stubFetch(responder: (url: string) => Response) {
  const fetchMock = vi.fn(async (input: RequestInfo | URL) => responder(String(input)))
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

const porId = (fichas: Record<number, unknown>) => (url: string) => {
  const id = Number(url.match(/\/standards\/(\d+)$/)?.[1])
  return fichas[id] ? json(fichas[id]) : json({ status: 404, title: 'No encontrado' }, 404)
}

function renderFicha(ruta = '/biblioteca/7') {
  render(
    <AuthContext.Provider value={{
      sesion: { token: 'test-token', usuario: { nombre: 'Eva', correo: 'eva@example.test', rol: 'EVALUADOR' } },
      cargando: false, avisoSesion: null, login: vi.fn(), logout: vi.fn(),
    }}>
      <MemoryRouter initialEntries={[ruta]}>
        <Routes>
          <Route path="/biblioteca" element={<p>Biblioteca</p>} />
          <Route path="/biblioteca/:codigo" element={<StandardPartPage />} />
        </Routes>
      </MemoryRouter>
    </AuthContext.Provider>,
  )
}

afterEach(() => vi.unstubAllGlobals())

test('muestra la ficha completa con una sola consulta a GET /standards/{id}', async () => {
  const fetchMock = stubFetch(porId({ 7: basica }))
  renderFicha()

  expect(await screen.findByRole('heading', { level: 1, name: 'Guía del Perfil Básico' })).toBeInTheDocument()
  expect(screen.getByText('29110-5-1-2', { selector: '.library-code' })).toBeInTheDocument()
  expect(screen.getByText('Edición 2011')).toBeInTheDocument()
  expect(screen.getByText('Guía', { selector: '.eyebrow' })).toBeInTheDocument()
  expect(within(screen.getByRole('region', { name: 'Propósito' })).getByText(basica.purpose)).toBeInTheDocument()
  expect(within(screen.getByRole('region', { name: 'Audiencia y perfiles' })).getByText(basica.audience)).toBeInTheDocument()
  expect(within(screen.getByRole('region', { name: 'Introducción' })).getByText(basica.introduction)).toBeInTheDocument()
  expect(within(screen.getByRole('region', { name: 'Contenido principal' })).getByText(basica.contentSummary)).toBeInTheDocument()
  expect(within(screen.getByRole('region', { name: 'Fuente citada' })).getByText(basica.sourceCitation)).toBeInTheDocument()

  expect(fetchMock).toHaveBeenCalledTimes(1)
  expect(String(fetchMock.mock.calls[0][0])).toBe('/api/v1/standards/7')
  expect(screen.getByRole('link', { name: 'Iniciar evaluación' })).toHaveAttribute('href', '/evaluaciones?standardId=7&iniciar=1')
})

test('el botón oficial abre el sitio de forma segura y muestra el tipo de acceso y la verificación en hora de Ecuador', async () => {
  stubFetch(porId({ 7: basica }))
  renderFicha()

  const acceso = await screen.findByRole('region', { name: 'Acceso oficial' })
  const enlace = within(acceso).getByRole('link', { name: 'Abrir sitio oficial' })
  expect(enlace).toHaveAttribute('href', basica.officialUrl)
  expect(enlace).toHaveAttribute('target', '_blank')
  expect(enlace).toHaveAttribute('rel', expect.stringContaining('noopener'))
  expect(enlace).toHaveAttribute('rel', expect.stringContaining('noreferrer'))
  expect(within(acceso).getByText('Acceso gratuito')).toBeInTheDocument()
  expect(within(acceso).getByText('Fuente verificada')).toBeInTheDocument()
  expect(within(acceso).getByText('09/12/2026 13:24')).toBeInTheDocument()
  expect(within(acceso).queryByText('Se abre en una pestaña nueva, en el sitio oficial.')).not.toBeInTheDocument()
})

test('lista las normas relacionadas en ambos sentidos y navega a su ficha', async () => {
  const fetchMock = stubFetch(porId({ 7: basica, 3: perfiles }))
  renderFicha()

  const relacionadas = await screen.findByRole('region', { name: 'Normas relacionadas' })
  expect(within(relacionadas).getByText(/Es guía de/)).toBeInTheDocument()
  expect(within(relacionadas).getByText(/Ampliada por/)).toBeInTheDocument()
  const chipAmpliada = within(relacionadas).getByRole('link', { name: '29110-5-1-3: Guía del Perfil Intermedio' })
  const tooltipId = chipAmpliada.getAttribute('aria-describedby')
  expect(tooltipId).toBeTruthy()
  const tooltip = within(relacionadas).getByRole('tooltip', { name: /El Perfil Intermedio amplía el Básico/ })
  expect(tooltip).toHaveAttribute('id', tooltipId)
  expect(tooltip).toHaveTextContent('Guía del Perfil Intermedio')

  await userEvent.click(within(relacionadas).getByRole('link', { name: '29110-4-1: Especificaciones de perfiles' }))

  expect(await screen.findByRole('heading', { level: 1, name: 'Especificaciones de perfiles' })).toBeInTheDocument()
  expect(within(screen.getByRole('region', { name: 'Normas relacionadas' })).getByText(/Guiada por/)).toBeInTheDocument()
  const acceso = screen.getByRole('region', { name: 'Acceso oficial' })
  expect(within(acceso).getByText('Acceso de pago')).toBeInTheDocument()
  expect(within(acceso).getByText('Fuente pendiente de verificación')).toBeInTheDocument()
  expect(within(acceso).queryByText('Verificada el')).not.toBeInTheDocument()
  expect(String(fetchMock.mock.calls.at(-1)?.[0])).toBe('/api/v1/standards/3')
})

test('acepta el código de la parte en la URL y usa la coincidencia exacta', async () => {
  stubFetch((url) => {
    if (url.includes('/standards?')) {
      return json({ content: [{ ...perfiles, id: 3 }, { ...basica, id: 7 }], page: 0, size: 100, totalElements: 2, totalPages: 1 })
    }
    return porId({ 7: basica, 3: perfiles })(url)
  })
  renderFicha('/biblioteca/29110-5-1-2')

  expect(await screen.findByRole('heading', { level: 1, name: 'Guía del Perfil Básico' })).toBeInTheDocument()
})

test.each([null, '', 'javascript:alert(1)', 'data:text/html,abc', '/relativo', 'no es url'])(
  'no enlaza una URL oficial ausente o insegura: %s',
  async (officialUrl) => {
    stubFetch(porId({ 7: { ...basica, officialUrl } }))
    renderFicha()

    expect(await screen.findByText('Enlace oficial no disponible.')).toBeInTheDocument()
    expect(screen.queryByRole('link', { name: 'Abrir sitio oficial' })).not.toBeInTheDocument()
  },
)

test.each(['/biblioteca/999', '/biblioteca/29110-9-9'])('muestra la página 404 si la norma no existe o no está activa: %s', async (ruta) => {
  stubFetch((url) =>
    url.includes('/standards?') ? json({ content: [], page: 0, size: 100, totalElements: 0, totalPages: 0 }) : porId({})(url),
  )
  renderFicha(ruta)

  expect(await screen.findByRole('heading', { name: 'Página no encontrada (404)' })).toBeInTheDocument()
})

test('comunica un fallo del servidor y permite reintentar', async () => {
  let intentos = 0
  stubFetch((url) => (++intentos === 1 ? json({ status: 500 }, 500) : porId({ 7: basica })(url)))
  renderFicha()

  expect(await screen.findByRole('alert')).toHaveTextContent('No se pudo cargar la ficha de la norma.')
  await userEvent.click(screen.getByRole('button', { name: 'Reintentar' }))

  expect(await screen.findByRole('heading', { level: 1, name: 'Guía del Perfil Básico' })).toBeInTheDocument()
})

test('indica los datos que faltan en lugar de ocultarlos', async () => {
  stubFetch(porId({ 7: { ...basica, contentSummary: null, relatedStandards: [] } }))
  renderFicha()

  const contenido = await screen.findByRole('region', { name: 'Contenido principal' })
  expect(within(contenido).getByText('Sin información registrada.')).toBeInTheDocument()
  expect(screen.getByText('Sin normas relacionadas.')).toBeInTheDocument()
})
