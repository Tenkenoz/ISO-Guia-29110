import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import { HistoryPage } from './HistoryPage'
import type { Comparison, HistoryEntry, HistoryResults } from './historyApi'

const history = vi.hoisted(() => ({ listHistory: vi.fn(), compareAssessments: vi.fn() }))
vi.mock('./historyApi', () => history)
const assessments = vi.hoisted(() => ({ reopenAssessment: vi.fn() }))
vi.mock('../assessments/assessmentsApi', () => assessments)
const dashboard = vi.hoisted(() => ({ loadTableroOptions: vi.fn() }))
vi.mock('../dashboard/dashboardApi', () => dashboard)
const auth = vi.hoisted(() => ({ rol: 'ADMINISTRADOR' }))
vi.mock('../auth/useAuth', () => ({
  useAuth: () => ({ sesion: { token: 't', usuario: { nombre: 'Ana', correo: 'ana@test', rol: auth.rol } } }),
}))

const counts = { totalItems: 2, answeredItems: 2, applicableItems: 2, evaluatedApplicableItems: 2, c: 1, p: 1, nc: 0, na: 0 }
const base = {
  organization: { id: 4, name: 'Equipo Demo' },
  standard: { id: 7, code: '29110-5-1-2', title: 'Guía básica' },
  evaluatorId: 3,
  evaluatorName: 'Eva',
  counts,
}
const cerrada: HistoryEntry = {
  ...base,
  id: 10,
  // 01:30 UTC del 13/12 es el 12/12 a las 20:30 en Ecuador.
  startedAt: '2026-12-13T01:30:00Z',
  finalizedAt: '2026-12-13T02:00:00Z',
  status: 'FINALIZADA',
  frozen: true,
  percentage: 75,
  state: 'EN_PROGRESO',
  reopenings: [
    {
      reopenedAt: '2026-12-12T15:00:00Z',
      reopenedById: 1,
      reopenedByName: 'Admin',
      reason: 'Corregir ítem 2',
      previousFinalizedAt: '2026-12-12T14:00:00Z',
      previousPercentage: 100,
      previousState: 'CONFORME',
    },
  ],
}
const abierta: HistoryEntry = {
  ...base,
  id: 11,
  startedAt: '2026-12-14T15:00:00Z',
  finalizedAt: null,
  status: 'EN_PROGRESO',
  frozen: false,
  percentage: 100 / 3,
  state: 'EN_INICIO',
  reopenings: [],
}
const antigua: HistoryEntry = {
  ...base,
  id: 9,
  startedAt: '2026-11-02T15:00:00Z',
  finalizedAt: '2026-11-03T15:00:00Z',
  status: 'FINALIZADA',
  frozen: true,
  percentage: 50,
  state: 'EN_PROGRESO',
  reopenings: [],
}

function pagina(content: HistoryEntry[], page = 0, size = 20, totalElements = content.length): HistoryResults {
  return { content, page, size, totalElements, totalPages: Math.ceil(totalElements / size) }
}

beforeEach(() => {
  auth.rol = 'ADMINISTRADOR'
  dashboard.loadTableroOptions.mockResolvedValue({
    organizations: [{ id: 4, name: 'Equipo Demo' }],
    standards: [{ id: 7, code: '29110-5-1-2', title: 'Guía básica' }],
  })
  // Orden del servidor: la más reciente primero.
  history.listHistory.mockResolvedValue(pagina([abierta, cerrada]))
})
afterEach(() => {
  cleanup()
  vi.clearAllMocks()
})

describe('HistoryPage', () => {
  it('lista evaluaciones con fechas de Ecuador, registro, porcentaje y reaperturas', async () => {
    render(<HistoryPage />)
    const tabla = await screen.findByRole('table', { name: 'Historial de evaluaciones' })
    const filas = within(tabla).getAllByRole('row')
    expect(filas).toHaveLength(3)
    expect(filas[1]).toHaveTextContent('En curso')
    expect(filas[1]).toHaveTextContent('33.3 %')
    expect(filas[1]).toHaveTextContent('En inicio')
    expect(filas[2]).toHaveTextContent('12/12/2026 20:30')
    expect(filas[2]).toHaveTextContent('12/12/2026 21:00')
    expect(filas[2]).toHaveTextContent('Finalizada')
    expect(filas[2]).toHaveTextContent('75.0 %')
    expect(filas[2]).toHaveTextContent('Reabierta 1 vez')
    expect(filas[2]).toHaveTextContent('Motivo: Corregir ítem 2')
    expect(filas[2]).toHaveTextContent('Resultado anterior: 100.0 % (Conforme)')
    expect(history.listHistory).toHaveBeenCalledWith({}, 0)
    expect(screen.getByRole('navigation', { name: 'Paginación del historial' })).toHaveTextContent(
      'Mostrando 1–2 de 2 · Página 1 de 1',
    )
  })

  it('aplica filtros de organización, registro y fechas', async () => {
    render(<HistoryPage />)
    await screen.findByRole('table', { name: 'Historial de evaluaciones' })
    await screen.findByRole('option', { name: 'Equipo Demo' })
    fireEvent.change(screen.getByLabelText('Organización'), { target: { value: '4' } })
    fireEvent.change(screen.getByLabelText('Registro'), { target: { value: 'FINALIZADA' } })
    fireEvent.change(screen.getByLabelText('Inicio desde'), { target: { value: '2026-12-01' } })
    fireEvent.change(screen.getByLabelText('Inicio hasta'), { target: { value: '2026-12-12' } })
    fireEvent.click(screen.getByRole('button', { name: 'Aplicar filtros' }))
    await waitFor(() =>
      expect(history.listHistory).toHaveBeenLastCalledWith({
        organizationId: 4,
        standardId: undefined,
        status: 'FINALIZADA',
        from: '2026-12-01',
        to: '2026-12-12',
      }, 0),
    )
  })

  it('pagina el historial y vuelve a la primera página al cambiar filtros', async () => {
    history.listHistory.mockImplementation((_filtros: unknown, page: number) =>
      Promise.resolve(page === 0 ? pagina([abierta, cerrada], 0, 2, 3) : pagina([antigua], 1, 2, 3)),
    )
    render(<HistoryPage />)
    const paginacion = await screen.findByRole('navigation', { name: 'Paginación del historial' })
    expect(paginacion).toHaveTextContent('Mostrando 1–2 de 3 · Página 1 de 2')
    const anterior = within(paginacion).getByRole('button', { name: 'Anterior' })
    expect(anterior).toHaveAttribute('aria-disabled', 'true')
    fireEvent.click(anterior)
    expect(history.listHistory).toHaveBeenCalledTimes(1)

    fireEvent.click(within(paginacion).getByRole('button', { name: 'Siguiente' }))
    await waitFor(() => expect(paginacion).toHaveTextContent('Mostrando 3–3 de 3 · Página 2 de 2'))
    expect(history.listHistory).toHaveBeenLastCalledWith({}, 1)
    expect(screen.getByLabelText('Comparar evaluación #9')).toBeInTheDocument()
    expect(within(paginacion).getByRole('button', { name: 'Siguiente' })).toHaveAttribute('aria-disabled', 'true')

    fireEvent.click(screen.getByRole('button', { name: 'Aplicar filtros' }))
    await waitFor(() => expect(history.listHistory).toHaveBeenLastCalledWith(expect.any(Object), 0))
  })

  it('compara evaluaciones marcadas en páginas distintas', async () => {
    history.listHistory.mockImplementation((_filtros: unknown, page: number) =>
      Promise.resolve(page === 0 ? pagina([abierta, cerrada], 0, 2, 3) : pagina([antigua], 1, 2, 3)),
    )
    history.compareAssessments.mockResolvedValue({
      base: antigua,
      target: abierta,
      percentageDifference: 100 / 3 - 50,
      stateChanged: true,
      trend: 'RETROCESO',
    } satisfies Comparison)
    render(<HistoryPage />)
    fireEvent.click(await screen.findByLabelText('Comparar evaluación #11'))
    expect(screen.getByText(/Seleccionada: #11\./)).toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: 'Siguiente' }))
    fireEvent.click(await screen.findByLabelText('Comparar evaluación #9'))
    expect(screen.getByText('Seleccionadas: #11 y #9.')).toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: 'Comparar seleccionadas' }))
    await waitFor(() => expect(history.compareAssessments).toHaveBeenCalledWith(9, 11))
  })

  it('compara dos evaluaciones usando la más antigua como base', async () => {
    const comparacion: Comparison = {
      base: cerrada,
      target: abierta,
      percentageDifference: 100 / 3 - 75,
      stateChanged: true,
      trend: 'RETROCESO',
    }
    history.compareAssessments.mockResolvedValue(comparacion)
    render(<HistoryPage />)
    const comparar = await screen.findByRole('button', { name: 'Comparar seleccionadas' })
    expect(comparar).toBeDisabled()
    fireEvent.click(screen.getByLabelText('Comparar evaluación #11'))
    fireEvent.click(screen.getByLabelText('Comparar evaluación #10'))
    fireEvent.click(comparar)
    await waitFor(() => expect(history.compareAssessments).toHaveBeenCalledWith(10, 11))
    const panel = await screen.findByRole('region', { name: 'Comparación de evaluaciones' })
    expect(panel).toHaveTextContent('Diferencia: -41.7 puntos porcentuales · Retroceso')
    expect(panel).toHaveTextContent('El estado cambió de «En progreso» a «En inicio».')
    expect(panel).toHaveTextContent('Incluye una evaluación en curso')
  })

  it('muestra el motivo del servidor cuando la comparación no es válida', async () => {
    history.compareAssessments.mockRejectedValue(
      new Error('Solo se comparan evaluaciones de la misma organización y norma'),
    )
    render(<HistoryPage />)
    await screen.findByRole('table', { name: 'Historial de evaluaciones' })
    fireEvent.click(screen.getByLabelText('Comparar evaluación #11'))
    fireEvent.click(screen.getByLabelText('Comparar evaluación #10'))
    fireEvent.click(screen.getByRole('button', { name: 'Comparar seleccionadas' }))
    expect(await screen.findByRole('alert')).toHaveTextContent(
      'Solo se comparan evaluaciones de la misma organización y norma',
    )
  })

  it('reabre una evaluación finalizada con motivo y recarga el historial', async () => {
    assessments.reopenAssessment.mockResolvedValue({})
    render(<HistoryPage />)
    fireEvent.click(await screen.findByRole('button', { name: 'Reabrir evaluación #10' }))
    expect(screen.queryByRole('button', { name: 'Reabrir evaluación #11' })).not.toBeInTheDocument()
    const confirmar = screen.getByRole('button', { name: 'Confirmar reapertura' })
    expect(confirmar).toBeDisabled()
    fireEvent.change(screen.getByLabelText('Motivo de la reapertura'), { target: { value: '  Corregir evidencias  ' } })
    fireEvent.click(confirmar)
    await waitFor(() => expect(assessments.reopenAssessment).toHaveBeenCalledWith(10, 'Corregir evidencias'))
    expect(await screen.findByRole('status')).toHaveTextContent('Evaluación #10 reabierta')
    expect(history.listHistory).toHaveBeenCalledTimes(2)
  })

  it('si la página actual queda vacía tras reabrir, pasa a la última con resultados', async () => {
    assessments.reopenAssessment.mockResolvedValue({})
    history.listHistory
      .mockResolvedValueOnce(pagina([abierta, cerrada], 0, 2, 3))
      .mockResolvedValueOnce(pagina([antigua], 1, 2, 3))
      // Con el filtro de finalizadas, #9 deja de aparecer y la página 2 ya no existe.
      .mockResolvedValueOnce(pagina([], 1, 2, 2))
      .mockResolvedValueOnce(pagina([abierta, cerrada], 0, 2, 2))
    render(<HistoryPage />)
    fireEvent.click(await screen.findByRole('button', { name: 'Siguiente' }))
    fireEvent.click(await screen.findByRole('button', { name: 'Reabrir evaluación #9' }))
    fireEvent.change(screen.getByLabelText('Motivo de la reapertura'), { target: { value: 'Revisar' } })
    fireEvent.click(screen.getByRole('button', { name: 'Confirmar reapertura' }))
    const paginacion = await screen.findByRole('navigation', { name: 'Paginación del historial' })
    await waitFor(() => expect(paginacion).toHaveTextContent('Mostrando 1–2 de 2 · Página 1 de 1'))
    expect(history.listHistory).toHaveBeenCalledTimes(4)
    expect(history.listHistory).toHaveBeenLastCalledWith({}, 0)
  })

  it('el consultor consulta y compara, pero no puede reabrir', async () => {
    auth.rol = 'CONSULTOR'
    render(<HistoryPage />)
    await screen.findByRole('table', { name: 'Historial de evaluaciones' })
    expect(screen.queryByRole('button', { name: /Reabrir/ })).not.toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Comparar seleccionadas' })).toBeInTheDocument()
  })
})
