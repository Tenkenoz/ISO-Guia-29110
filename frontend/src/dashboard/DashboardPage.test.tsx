import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import type { DashboardResponse, Gap, MetricsResponse } from './dashboardApi'

const api = vi.hoisted(() => ({
  loadTableroOptions: vi.fn(),
  getDashboard: vi.fn(),
  getMetrics: vi.fn(),
  getGaps: vi.fn(),
  downloadReport: vi.fn(),
}))
vi.mock('./dashboardApi', () => api)

const auth = vi.hoisted(() => ({ rol: 'ADMINISTRADOR' }))
vi.mock('../auth/useAuth', () => ({
  useAuth: () => ({
    sesion: {
      token: 'jwt',
      usuario: { nombre: 'Ana', correo: 'ana@test', rol: auth.rol },
    },
  }),
}))

import { DashboardPage } from './DashboardPage'

function renderPage() {
  return render(<MemoryRouter><DashboardPage /></MemoryRouter>)
}

const dashboard: DashboardResponse = {
  organization: { id: 1, name: 'Equipo Demo' },
  generatedAt: '2026-12-11T10:00:00Z',
  standards: [
    {
      standard: { id: 7, code: '29110-5-1-2', title: 'Guía básica' },
      latestAssessmentId: 9,
      percentage: 79.9,
      state: 'EN_PROGRESO',
      counts: {
        totalItems: 10, answeredItems: 9, applicableItems: 8,
        evaluatedApplicableItems: 8, c: 5, p: 2, nc: 1, na: 2,
      },
      finalizedAt: null,
      trend: [
        { assessmentId: 8, date: '2026-11-01', percentage: 39.6, state: 'EN_INICIO' },
        { assessmentId: 9, date: '2026-12-01', percentage: 79.9, state: 'EN_PROGRESO' },
      ],
    },
    {
      standard: { id: 8, code: '29110-5-2-1', title: 'Implementación' },
      latestAssessmentId: null,
      percentage: null,
      state: null,
      counts: null,
      finalizedAt: null,
      trend: [],
    },
  ],
}

const metrics: MetricsResponse = {
  assessmentId: 9,
  percentage: 79.9,
  state: 'EN_PROGRESO',
  counts: {
    totalItems: 10, answeredItems: 9, applicableItems: 8,
    evaluatedApplicableItems: 8, c: 5, p: 2, nc: 1, na: 2,
  },
  bySection: [
    {
      sectionId: 3, sectionCode: 'SEC-1', sectionName: 'Planificación',
      percentage: 100, state: 'CONFORME', c: 3, p: 0, nc: 0, na: 0,
      applicableItems: 3, evaluatedApplicableItems: 3,
    },
    {
      sectionId: 4, sectionCode: 'SEC-2', sectionName: 'Ejecución',
      percentage: 59.6, state: 'EN_INICIO', c: 2, p: 2, nc: 1, na: 2,
      applicableItems: 5, evaluatedApplicableItems: 5,
    },
  ],
  gaps: [],
}

const gaps: Gap[] = [
  {
    itemId: 11, itemCode: 'ITEM-01', sectionCode: 'SEC-2',
    statement: 'El plan no está aprobado', value: 'NC',
    observation: 'Falta firma', improvementAction: null,
    actionText: 'Revisar y aprobar el plan',
  },
  {
    itemId: 12, itemCode: 'ITEM-02', sectionCode: 'SEC-2',
    statement: 'La evidencia está incompleta', value: 'P',
    observation: null,
    improvementAction: {
      description: 'Cargar la evidencia faltante',
      responsible: 'Sebastián Lasso',
      dueDate: '2026-12-20',
      status: 'EN_CURSO',
    },
    actionText: null,
  },
]

function opciones() {
  return {
    organizations: [
      { id: 1, name: 'Equipo Demo', teamSize: 4, targetProfile: 'BASICO', active: true, version: 1, createdAt: '', updatedAt: '' },
      { id: 2, name: 'Otro Equipo', teamSize: 3, targetProfile: 'ENTRADA', active: true, version: 1, createdAt: '', updatedAt: '' },
    ],
    standards: [
      { id: 7, code: '29110-5-1-2', title: 'Guía básica', edition: '1', documentType: 'GUIA', accessType: 'ABIERTO', sourceStatus: 'VIGENTE', active: true },
      { id: 8, code: '29110-5-2-1', title: 'Implementación', edition: '1', documentType: 'GUIA', accessType: 'ABIERTO', sourceStatus: 'VIGENTE', active: true },
    ],
  }
}

beforeEach(() => {
  auth.rol = 'ADMINISTRADOR'
  api.loadTableroOptions.mockResolvedValue(opciones())
  api.getDashboard.mockResolvedValue(dashboard)
  api.getMetrics.mockResolvedValue(metrics)
  api.getGaps.mockResolvedValue({ assessmentId: 9, gaps })
  api.downloadReport.mockResolvedValue({ blob: new Blob(['pdf']), filename: 'reporte.pdf', contentType: 'application/pdf' })
})

afterEach(() => {
  cleanup()
  vi.clearAllMocks()
  vi.unstubAllGlobals()
})

describe('DashboardPage', () => {
  it('muestra métricas del servidor, tendencia, desglose accesible y brechas en solo lectura', async () => {
    renderPage()

    expect(await screen.findByRole('heading', { name: 'Tablero y reportes' })).toBeInTheDocument()
    expect(await screen.findByText('Equipo Demo')).toBeInTheDocument()
    expect((await screen.findAllByText('79.9 %')).length).toBeGreaterThan(0)
    expect(screen.getAllByText('En progreso').length).toBeGreaterThan(0)
    expect(screen.getByText(/5C · 2P · 1NC · 2NA/)).toBeInTheDocument()
    expect(screen.getByText(/39\.6 %/)).toBeInTheDocument()

    fireEvent.click(screen.getByRole('button', { name: /Ver desglose de 29110-5-1-2/ }))

    expect(await screen.findByRole('heading', { name: /Desglose por apartado/ })).toBeInTheDocument()
    const tabla = screen.getByRole('table', { name: /Métricas por apartado/ })
    expect(within(tabla).getByText('Planificación')).toBeInTheDocument()
    expect(within(tabla).getByText('SEC-2')).toBeInTheDocument()
    expect(screen.getByText('59.6 %')).toBeInTheDocument()

    const barras = screen.getByRole('list', { name: /Barras de cumplimiento por apartado/ })
    expect(within(barras).getByText(/Planificación: 100\.0 %/)).toBeInTheDocument()
    expect(within(barras).getByText(/Ejecución: 59\.6 %/)).toBeInTheDocument()

    const brechas = screen.getByRole('table', { name: /Brechas y acciones/ })
    expect(within(brechas).getByText('ITEM-01')).toBeInTheDocument()
    expect(within(brechas).getByText('Revisar y aprobar el plan')).toBeInTheDocument()
    expect(within(brechas).getByText('Falta firma')).toBeInTheDocument()
    expect(within(brechas).getByText('Cargar la evidencia faltante')).toBeInTheDocument()
    expect(within(brechas).getByText('Sebastián Lasso')).toBeInTheDocument()
    expect(within(brechas).getByText('20/12/2026')).toBeInTheDocument()
    expect(within(brechas).getByText('En curso')).toBeInTheDocument()
    expect(within(brechas).getByText('Sin acción')).toBeInTheDocument()
    expect(screen.getByText(/la edición de acciones y evidencias se realiza en la ficha de evaluación/i)).toBeInTheDocument()
    expect(screen.getAllByText(/DEMO/i).length).toBeGreaterThan(0)
  })

  it('ofrece navegación honesta al listado y a la ficha para el evaluador', async () => {
    auth.rol = 'EVALUADOR'
    renderPage()
    await screen.findByRole('article', { name: /Norma 29110-5-1-2/ })
    expect(screen.getByRole('link', { name: /Ver ficha de 29110-5-1-2/ })).toHaveAttribute('href', '/biblioteca/29110-5-1-2')
    expect(screen.getByRole('link', { name: 'Ir al listado de evaluaciones' })).toHaveAttribute('href', '/evaluaciones')
  })

  it('renderiza sin evaluación, cero, allNA y errores con reintento', async () => {
    api.getDashboard.mockResolvedValueOnce({
      organization: { id: 1, name: 'Equipo Demo' },
      generatedAt: '2026-12-11T10:00:00Z',
      standards: [
        {
          standard: { id: 8, code: '29110-5-2-1', title: 'Implementación' },
          latestAssessmentId: null, percentage: null, state: null, counts: null,
          finalizedAt: null, trend: [],
        },
        {
          standard: { id: 9, code: '29110-5-3-1', title: 'Sin aplicables' },
          latestAssessmentId: 12, percentage: null, state: 'SIN_ITEMS_APLICABLES',
          counts: { totalItems: 4, answeredItems: 4, applicableItems: 4, evaluatedApplicableItems: 4, c: 0, p: 0, nc: 0, na: 4 },
          finalizedAt: null, trend: [{ assessmentId: 12, date: '2026-12-05', percentage: null, state: 'SIN_ITEMS_APLICABLES' }],
        },
        {
          standard: { id: 10, code: '29110-5-4-1', title: 'Cero' },
          latestAssessmentId: 13, percentage: 0, state: 'NO_INICIADO',
          counts: { totalItems: 5, answeredItems: 0, applicableItems: 5, evaluatedApplicableItems: 0, c: 0, p: 0, nc: 0, na: 0 },
          finalizedAt: null, trend: [],
        },
      ],
    })

    renderPage()
    expect(await screen.findByText('Sin evaluaciones registradas para esta norma.')).toBeInTheDocument()
    expect(screen.getAllByText('Sin ítems aplicables').length).toBeGreaterThan(0)
    expect(screen.getByText('0.0 %')).toBeInTheDocument()

    api.getDashboard.mockRejectedValueOnce(new Error('Servidor no disponible'))
    fireEvent.click(screen.getByRole('button', { name: 'Actualizar tablero' }))
    expect(await screen.findByRole('alert')).toHaveTextContent('Servidor no disponible')
  })

  it('no conserva un desglose anterior cuando falla la siguiente evaluación', async () => {
    const segunda = {
      ...dashboard.standards[0],
      standard: { id: 8, code: '29110-1-1', title: 'Otra norma' },
      latestAssessmentId: 10,
    }
    api.getDashboard.mockResolvedValue({ ...dashboard, standards: [dashboard.standards[0], segunda] })
    renderPage()
    fireEvent.click(await screen.findByRole('button', { name: 'Ver desglose de 29110-5-1-2' }))
    expect(await screen.findByRole('table', { name: 'Métricas por apartado' })).toBeInTheDocument()
    api.getMetrics.mockRejectedValueOnce(new Error('No se pudo leer la segunda evaluación'))
    fireEvent.click(screen.getByRole('button', { name: 'Ver desglose de 29110-1-1' }))
    expect(await screen.findByRole('alert')).toHaveTextContent('No se pudo leer la segunda evaluación')
    expect(screen.queryByRole('table', { name: 'Métricas por apartado' })).not.toBeInTheDocument()
    expect(screen.queryByRole('table', { name: 'Brechas y acciones' })).not.toBeInTheDocument()
  })

  it('no enlaza a evaluaciones para roles sin acceso ni para una norma sin evaluación', async () => {
    for (const rol of ['ADMINISTRADOR', 'CONSULTOR', 'EVALUADOR']) {
      auth.rol = rol
      const { unmount } = renderPage()
      await screen.findByRole('article', { name: 'Norma 29110-5-1-2' })
      const enlaces = screen.queryAllByRole('link').filter(link => link.getAttribute('href') === '/evaluaciones')
      expect(enlaces).toHaveLength(rol === 'EVALUADOR' ? 1 : 0)
      const sinEvaluacion = screen.getByRole('article', { name: 'Norma 29110-5-2-1' })
      expect(within(sinEvaluacion).queryAllByRole('link').filter(link => link.getAttribute('href') === '/evaluaciones')).toHaveLength(0)
      unmount()
    }
  })

  it('aplica el filtro de norma y vuelve a consultar el tablero', async () => {
    renderPage()
    await screen.findByRole('article', { name: /Norma 29110-5-1-2/ })
    expect(api.getDashboard).toHaveBeenCalledWith(1, undefined)

    fireEvent.change(screen.getByLabelText('Norma'), { target: { value: '8' } })
    await waitFor(() => expect(api.getDashboard).toHaveBeenCalledWith(1, 8))
  })

  it('oculta exportaciones al consultor y las ofrece a administrador y evaluador', async () => {
    auth.rol = 'CONSULTOR'
    const { unmount } = renderPage()
    await screen.findByRole('article', { name: /Norma 29110-5-1-2/ })
    expect(screen.queryByRole('button', { name: /Descargar PDF/ })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /Descargar XLSX/ })).not.toBeInTheDocument()
    unmount()

    auth.rol = 'EVALUADOR'
    renderPage()
    await screen.findByRole('article', { name: /Norma 29110-5-1-2/ })
    expect(screen.getByRole('button', { name: /Descargar PDF/ })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /Descargar XLSX/ })).toBeInTheDocument()
  })

  it('descarga reportes reales por el cliente autenticado y crea el enlace del archivo', async () => {
    const createObjectURL = vi.fn(() => 'blob:reporte')
    const revokeObjectURL = vi.fn()
    vi.stubGlobal('URL', { ...URL, createObjectURL, revokeObjectURL })
    const click = vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => {})

    renderPage()
    await screen.findByRole('article', { name: /Norma 29110-5-1-2/ })
    fireEvent.click(screen.getByRole('button', { name: /Descargar PDF/ }))

    await waitFor(() => expect(api.downloadReport).toHaveBeenCalledWith(9, 'pdf'))
    expect(createObjectURL).toHaveBeenCalled()
    expect(click).toHaveBeenCalled()
    expect(revokeObjectURL).toHaveBeenCalledWith('blob:reporte')
  })
})
