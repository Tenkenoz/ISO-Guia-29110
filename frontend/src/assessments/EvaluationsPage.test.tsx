import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import { MemoryRouter, Route, Routes, useLocation } from 'react-router-dom'
import { EvaluationsPage } from './EvaluationsPage'
import type { AssessmentDetail, AssessmentRecord } from './assessmentsApi'

const api = vi.hoisted(() => ({
  listAssessmentOrganizations: vi.fn(), listAssessmentStandards: vi.fn(), listAssessments: vi.fn(),
  createAssessment: vi.fn(), getAssessment: vi.fn(), getChecklist: vi.fn(), saveAnswer: vi.fn(), finalizeAssessment: vi.fn(),
  listEvidence: vi.fn(), addEvidenceLink: vi.fn(), uploadEvidence: vi.fn(), updateEvidence: vi.fn(), deleteEvidence: vi.fn(),
  downloadEvidence: vi.fn(), getImprovementAction: vi.fn(), saveImprovementAction: vi.fn(), getImprovementActionHistory: vi.fn(),
}))
vi.mock('./assessmentsApi', () => api)

const record: AssessmentRecord = { id: 9, organizationId: 4, organizationName: 'Equipo Demo', standardId: 7, standardCode: '29110-5-1-2', standardTitle: 'Guía básica', evaluatorId: 3, evaluatorName: 'Eva', startedAt: '2026-12-09T12:00:00Z', status: 'EN_PROGRESO', finalizedAt: null }
const detail: AssessmentDetail = { assessment: record, answers: [] }

function renderEvaluations() {
  render(<MemoryRouter initialEntries={['/evaluaciones']}>
    <Routes><Route path="/evaluaciones" element={<EvaluationsPage />} /></Routes>
  </MemoryRouter>)
}

afterEach(() => { cleanup(); vi.clearAllMocks() })
beforeEach(() => {
  api.listEvidence.mockResolvedValue([])
  api.getImprovementAction.mockRejectedValue(new Error('404'))
  api.getImprovementActionHistory.mockResolvedValue([])
})

describe('EvaluationsPage', () => {
  it('crea una evaluación y permite registrar una respuesta y observación', async () => {
    api.listAssessmentOrganizations.mockResolvedValue({ content: [{ id: 4, name: 'Equipo Demo' }] })
    api.listAssessmentStandards.mockResolvedValue({ content: [{ id: 7, code: '29110-5-1-2', title: 'Guía básica' }] })
    api.listAssessments.mockResolvedValue([])
    api.createAssessment.mockResolvedValue(record)
    api.getAssessment.mockResolvedValue(detail)
    api.getChecklist.mockResolvedValue([{ id: 2, code: 'DEMO-01', name: 'DEMO no normativo', order: 1, items: [{ id: 11, code: 'DEMO-1', statement: 'Ítem ficticio', expectedProduct: null, responsibleRole: 'DEMO', order: 1 }] }])
    api.saveAnswer.mockResolvedValue({ assessment: record, answers: [{ itemId: 11, value: 'P', observation: 'En revisión', responsibleId: 3, responsibleName: 'Eva', answeredAt: '2026-12-09T12:01:00Z' }] })
    renderEvaluations()
    fireEvent.click(await screen.findByRole('button', { name: 'Iniciar evaluación' }))
    expect(await screen.findByText(/Ítem ficticio/)).toBeInTheDocument()
    fireEvent.change(screen.getByLabelText('Observación'), { target: { value: 'En revisión' } })
    fireEvent.click(screen.getByLabelText('Parcial'))
    await waitFor(() => expect(api.saveAnswer).toHaveBeenCalledWith(9, 11, 'P', 'En revisión'))
    expect(await screen.findByText(/Responsable: Eva/)).toBeInTheDocument()
    expect(screen.getByRole('heading', { name: 'Listas de verificación' })).toBeInTheDocument()
  })

  it('registra y recupera un enlace de evidencia y una acción para una brecha P', async () => {
    api.listAssessmentOrganizations.mockResolvedValue({ content: [{ id: 4, name: 'Equipo Demo' }] })
    api.listAssessmentStandards.mockResolvedValue({ content: [{ id: 7, code: '29110-5-1-2', title: 'Guía básica' }] })
    api.listAssessments.mockResolvedValue([])
    api.createAssessment.mockResolvedValue(record)
    api.getAssessment.mockResolvedValue(detail)
    api.getChecklist.mockResolvedValue([{ id: 2, code: 'DEMO-01', name: 'DEMO no normativo', order: 1, items: [{ id: 11, code: 'DEMO-1', statement: 'Ítem ficticio', expectedProduct: null, responsibleRole: 'DEMO', order: 1 }] }])
    api.saveAnswer.mockResolvedValue({ assessment: record, answers: [{ itemId: 11, value: 'P', observation: null, responsibleId: 3, responsibleName: 'Eva', answeredAt: '2026-12-09T12:01:00Z' }] })
    api.addEvidenceLink.mockResolvedValue({ id: 21, type: 'ENLACE', originalFilename: null, link: 'https://example.org/acta', mimeType: null, sizeBytes: null, description: 'Acta de prueba', observation: null, responsibleId: 3, responsibleName: 'Eva', createdAt: '2026-12-09T12:02:00Z', updatedAt: '2026-12-09T12:02:00Z' })
    api.saveImprovementAction.mockResolvedValue({ id: 31, itemId: 11, description: 'Aprobar procedimiento', finding: 'Falta aprobación', priority: 'ALTA', status: 'ABIERTA', responsibleId: 3, responsibleName: 'Eva', identifiedAt: '2026-12-09', dueDate: null, observation: null, updatedAt: '2026-12-09T12:03:00Z' })
    api.getImprovementActionHistory.mockResolvedValue([{ id: 41, actionId: 31, userId: 3, userName: 'Eva', event: 'CREADA', detail: 'Aprobar procedimiento', createdAt: '2026-12-09T12:03:00Z' }])

    renderEvaluations()
    fireEvent.click(await screen.findByRole('button', { name: 'Iniciar evaluación' }))
    fireEvent.click(await screen.findByLabelText('Parcial'))
    expect(await screen.findByRole('heading', { name: 'Brecha y acción de mejora' })).toBeInTheDocument()

    fireEvent.change(screen.getByLabelText('Nueva descripción evidencia 11'), { target: { value: 'Acta de prueba' } })
    fireEvent.change(screen.getByLabelText('Enlace evidencia 11'), { target: { value: 'https://example.org/acta' } })
    fireEvent.click(screen.getByRole('button', { name: 'Registrar enlace' }))
    expect(await screen.findByRole('link', { name: 'Abrir enlace de evidencia' })).toHaveAttribute('href', 'https://example.org/acta')
    expect(api.addEvidenceLink).toHaveBeenCalledWith(9, 11, 'https://example.org/acta', 'Acta de prueba', '')

    fireEvent.change(screen.getByLabelText('Hallazgo'), { target: { value: 'Falta aprobación' } })
    fireEvent.change(screen.getByLabelText('Acción de mejora'), { target: { value: 'Aprobar procedimiento' } })
    fireEvent.click(screen.getByRole('button', { name: 'Guardar acción de mejora' }))
    expect(await within(screen.getByRole('region', { name: 'Acción de mejora 11' })).findByRole('status')).toHaveTextContent('Acción de mejora guardada.')
    expect(api.saveImprovementAction).toHaveBeenCalledWith(9, 11, expect.objectContaining({
      finding: 'Falta aprobación', description: 'Aprobar procedimiento', priority: 'MEDIA', status: 'ABIERTA',
    }))
    expect(await screen.findByText(/Historial de cambios \(1\)/)).toBeInTheDocument()
  })

  it('reutiliza una evaluación en curso y consume el parámetro iniciar', async () => {
    api.listAssessmentOrganizations.mockResolvedValue({ content: [{ id: 4, name: 'Equipo Demo' }] })
    api.listAssessmentStandards.mockResolvedValue({ content: [{ id: 7, code: '29110-5-1-2', title: 'Guía básica' }] })
    api.listAssessments.mockResolvedValue([record])
    api.createAssessment.mockResolvedValue(record)
    api.getAssessment.mockResolvedValue(detail)
    api.getChecklist.mockResolvedValue([{ id: 2, code: 'DEMO-01', name: 'DEMO', order: 1, items: [{ id: 11, code: 'DEMO-1', statement: 'Ítem existente', expectedProduct: null, responsibleRole: 'DEMO', order: 1 }] }])
    function LocationProbe() { const location = useLocation(); return <output data-testid="location">{location.search}</output> }
    render(<MemoryRouter initialEntries={['/evaluaciones?standardId=7&iniciar=1']}>
      <Routes><Route path="/evaluaciones" element={<><LocationProbe /><EvaluationsPage /></>} /></Routes>
    </MemoryRouter>)
    expect(await screen.findByText(/Ítem existente/)).toBeInTheDocument()
    expect(api.getAssessment).toHaveBeenCalledWith(9)
    expect(api.createAssessment).not.toHaveBeenCalled()
    await waitFor(() => expect(screen.getByTestId('location')).toHaveTextContent('?standardId=7'))
    expect(screen.getByTestId('location')).not.toHaveTextContent('iniciar=1')
  })

  it('explica por qué no puede iniciar si falta una organización', async () => {
    api.listAssessmentOrganizations.mockResolvedValue({ content: [] })
    api.listAssessmentStandards.mockResolvedValue({ content: [{ id: 7, code: '29110-5-1-2', title: 'Guía básica' }] })
    api.listAssessments.mockResolvedValue([])
    render(<MemoryRouter initialEntries={['/evaluaciones?standardId=7&iniciar=1']}>
      <Routes><Route path="/evaluaciones" element={<EvaluationsPage />} /></Routes>
    </MemoryRouter>)
    expect(await screen.findByText(/Selecciona una organización y una norma/)).toBeInTheDocument()
    expect(api.createAssessment).not.toHaveBeenCalled()
  })

  it('inicia desde la ficha con la norma enlazada y muestra el ítem para responder', async () => {
    api.listAssessmentOrganizations.mockResolvedValue({ content: [{ id: 4, name: 'Equipo Demo' }] })
    api.listAssessmentStandards.mockResolvedValue({ content: [{ id: 7, code: '29110-5-1-2', title: 'Guía básica' }] })
    api.listAssessments.mockResolvedValue([])
    api.createAssessment.mockResolvedValue(record)
    api.getAssessment.mockResolvedValue(detail)
    api.getChecklist.mockResolvedValue([{ id: 2, code: 'DEMO-01', name: 'DEMO no normativo', order: 1, items: [{ id: 11, code: 'DEMO-1', statement: 'Ítem sintético', expectedProduct: null, responsibleRole: 'DEMO', order: 1 }] }])

    render(<MemoryRouter initialEntries={['/evaluaciones?standardId=7&iniciar=1']}>
      <Routes><Route path="/evaluaciones" element={<EvaluationsPage />} /></Routes>
    </MemoryRouter>)

    expect(await screen.findByText('Evaluación iniciada desde la ficha de la norma.')).toBeInTheDocument()
    expect(api.createAssessment).toHaveBeenCalledOnce()
    expect(api.createAssessment).toHaveBeenCalledWith(4, 7)
    expect(await screen.findByLabelText('Parcial')).toBeEnabled()
    expect(await screen.findByText(/Ítem sintético/)).toBeInTheDocument()
  })

  it('finaliza cuando todos los ítems están respondidos y deja la evaluación en solo lectura', async () => {
    const answered: AssessmentDetail = { assessment: record, answers: [{ itemId: 11, value: 'C', observation: null, responsibleId: 3, responsibleName: 'Eva', answeredAt: '2026-12-13T01:30:00Z' }] }
    api.listAssessmentOrganizations.mockResolvedValue({ content: [{ id: 4, name: 'Equipo Demo' }] })
    api.listAssessmentStandards.mockResolvedValue({ content: [{ id: 7, code: '29110-5-1-2', title: 'Guía básica' }] })
    api.listAssessments.mockResolvedValue([record])
    api.getAssessment.mockResolvedValue(answered)
    api.getChecklist.mockResolvedValue([{ id: 2, code: 'DEMO-01', name: 'DEMO no normativo', order: 1, items: [{ id: 11, code: 'DEMO-1', statement: 'Ítem ficticio', expectedProduct: null, responsibleRole: 'DEMO', order: 1 }] }])
    api.finalizeAssessment.mockResolvedValue({ ...record, status: 'FINALIZADA', finalizedAt: '2026-12-13T02:00:00Z' })
    renderEvaluations()
    fireEvent.click(await screen.findByRole('button', { name: /Equipo Demo · 29110-5-1-2/ }))
    // Fechas en hora de Ecuador: 01:30 UTC del 13/12 es el 12/12 a las 20:30.
    expect(await screen.findByText(/Respondido: 12\/12\/2026 20:30/)).toBeInTheDocument()
    expect(screen.getByText(/Respondidos 1 de 1 ítems/)).toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: 'Finalizar evaluación' }))
    await waitFor(() => expect(api.finalizeAssessment).toHaveBeenCalledWith(9))
    expect(await screen.findByRole('note')).toHaveTextContent('Evaluación finalizada el 12/12/2026 21:00')
    expect(screen.getByLabelText('Cumple')).toBeDisabled()
    expect(screen.getByLabelText('Observación')).toHaveAttribute('readonly')
    expect(screen.queryByRole('button', { name: 'Finalizar evaluación' })).not.toBeInTheDocument()
  })

  it('no permite finalizar con ítems pendientes', async () => {
    api.listAssessmentOrganizations.mockResolvedValue({ content: [{ id: 4, name: 'Equipo Demo' }] })
    api.listAssessmentStandards.mockResolvedValue({ content: [{ id: 7, code: '29110-5-1-2', title: 'Guía básica' }] })
    api.listAssessments.mockResolvedValue([record])
    api.getAssessment.mockResolvedValue(detail)
    api.getChecklist.mockResolvedValue([{ id: 2, code: 'DEMO-01', name: 'DEMO no normativo', order: 1, items: [{ id: 11, code: 'DEMO-1', statement: 'Ítem ficticio', expectedProduct: null, responsibleRole: 'DEMO', order: 1 }] }])
    renderEvaluations()
    fireEvent.click(await screen.findByRole('button', { name: /Equipo Demo · 29110-5-1-2/ }))
    expect(await screen.findByRole('button', { name: 'Finalizar evaluación' })).toBeDisabled()
    expect(screen.getByText(/Responde todos los ítems para poder finalizar/)).toBeInTheDocument()
  })

  it('muestra los errores de carga del servicio', async () => {
    api.listAssessmentOrganizations.mockRejectedValue(new Error('API no disponible'))
    renderEvaluations()
    expect(await screen.findByRole('alert')).toHaveTextContent('API no disponible')
  })

  it('mantiene visible y de solo lectura la acción existente cuando la respuesta es Cumple', async () => {
    const answered: AssessmentDetail = { assessment: record, answers: [{ itemId: 11, value: 'C', observation: null, responsibleId: 3, responsibleName: 'Eva', answeredAt: '2026-12-09T12:01:00Z' }] }
    api.listAssessmentOrganizations.mockResolvedValue({ content: [{ id: 4, name: 'Equipo Demo' }] })
    api.listAssessmentStandards.mockResolvedValue({ content: [{ id: 7, code: '29110-5-1-2', title: 'Guía básica' }] })
    api.listAssessments.mockResolvedValue([record])
    api.getAssessment.mockResolvedValue(answered)
    api.getChecklist.mockResolvedValue([{ id: 2, code: 'DEMO-01', name: 'DEMO', order: 1, items: [{ id: 11, code: 'DEMO-1', statement: 'Ítem existente', expectedProduct: null, responsibleRole: 'DEMO', order: 1 }] }])
    api.getImprovementAction.mockResolvedValue({ id: 31, itemId: 11, description: 'Aprobar procedimiento', finding: 'Falta aprobación', priority: 'ALTA', status: 'EN_CURSO', responsibleId: 3, responsibleName: 'Eva', identifiedAt: '2026-12-09', dueDate: null, observation: null, updatedAt: '2026-12-09T12:03:00Z' })
    api.getImprovementActionHistory.mockResolvedValue([{ id: 41, actionId: 31, userId: 3, userName: 'Eva', event: 'CREADA', detail: 'Aprobar procedimiento', createdAt: '2026-12-09T12:03:00Z' }])

    renderEvaluations()
    fireEvent.click(await screen.findByRole('button', { name: /Equipo Demo · 29110-5-1-2/ }))

    const region = await screen.findByRole('region', { name: 'Acción de mejora 11' })
    expect(within(region).getByLabelText('Acción de mejora')).toHaveValue('Aprobar procedimiento')
    expect(within(region).getByLabelText('Acción de mejora')).toHaveAttribute('readonly')
    expect(within(region).queryByRole('button', { name: 'Guardar acción de mejora' })).not.toBeInTheDocument()
    expect(within(region).getByText(/Historial de cambios \(1\)/)).toBeInTheDocument()
  })

  it.each([
    ['403', new Error('No puede acceder a esta brecha')],
    ['500', new Error('Error 500')],
    ['red', new TypeError('Failed to fetch')],
    ['C sin acceso', new Error('No puede acceder a esta brecha')],
  ])('muestra una alerta visible cuando la acción falla con %s en lugar de tratarlo como ausencia', async (_caso, failure) => {
    api.listAssessmentOrganizations.mockResolvedValue({ content: [{ id: 4, name: 'Equipo Demo' }] })
    api.listAssessmentStandards.mockResolvedValue({ content: [{ id: 7, code: '29110-5-1-2', title: 'Guía básica' }] })
    api.listAssessments.mockResolvedValue([record])
    api.getAssessment.mockResolvedValue({ assessment: record, answers: [{ itemId: 11, value: _caso === 'C sin acceso' ? 'C' : 'P', observation: null, responsibleId: 3, responsibleName: 'Eva', answeredAt: '2026-12-09T12:01:00Z' }] })
    api.getChecklist.mockResolvedValue([{ id: 2, code: 'DEMO-01', name: 'DEMO', order: 1, items: [{ id: 11, code: 'DEMO-1', statement: 'Ítem existente', expectedProduct: null, responsibleRole: 'DEMO', order: 1 }] }])
    api.getImprovementAction.mockRejectedValue(failure)

    renderEvaluations()
    fireEvent.click(await screen.findByRole('button', { name: /Equipo Demo · 29110-5-1-2/ }))

    const alert = await screen.findByRole('alert')
    expect(alert).toHaveTextContent('No se pudo cargar la acción de mejora')
    expect(alert).toHaveTextContent((failure as Error).message)
  })

  it('trata el 404 genuino como ausencia de acción sin mostrar alerta', async () => {
    api.listAssessmentOrganizations.mockResolvedValue({ content: [{ id: 4, name: 'Equipo Demo' }] })
    api.listAssessmentStandards.mockResolvedValue({ content: [{ id: 7, code: '29110-5-1-2', title: 'Guía básica' }] })
    api.listAssessments.mockResolvedValue([record])
    api.getAssessment.mockResolvedValue({ assessment: record, answers: [{ itemId: 11, value: 'P', observation: null, responsibleId: 3, responsibleName: 'Eva', answeredAt: '2026-12-09T12:01:00Z' }] })
    api.getChecklist.mockResolvedValue([{ id: 2, code: 'DEMO-01', name: 'DEMO', order: 1, items: [{ id: 11, code: 'DEMO-1', statement: 'Ítem existente', expectedProduct: null, responsibleRole: 'DEMO', order: 1 }] }])

    renderEvaluations()
    fireEvent.click(await screen.findByRole('button', { name: /Equipo Demo · 29110-5-1-2/ }))

    expect(await screen.findByRole('region', { name: 'Acción de mejora 11' })).toBeInTheDocument()
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
  })

  it('muestra una alerta visible cuando falla la carga del historial de la acción', async () => {
    api.listAssessmentOrganizations.mockResolvedValue({ content: [{ id: 4, name: 'Equipo Demo' }] })
    api.listAssessmentStandards.mockResolvedValue({ content: [{ id: 7, code: '29110-5-1-2', title: 'Guía básica' }] })
    api.listAssessments.mockResolvedValue([record])
    api.getAssessment.mockResolvedValue({ assessment: record, answers: [{ itemId: 11, value: 'P', observation: null, responsibleId: 3, responsibleName: 'Eva', answeredAt: '2026-12-09T12:01:00Z' }] })
    api.getChecklist.mockResolvedValue([{ id: 2, code: 'DEMO-01', name: 'DEMO', order: 1, items: [{ id: 11, code: 'DEMO-1', statement: 'Ítem existente', expectedProduct: null, responsibleRole: 'DEMO', order: 1 }] }])
    api.getImprovementAction.mockResolvedValue({ id: 31, itemId: 11, description: 'Aprobar procedimiento', finding: 'Falta aprobación', priority: 'ALTA', status: 'EN_CURSO', responsibleId: 3, responsibleName: 'Eva', identifiedAt: '2026-12-09', dueDate: null, observation: null, updatedAt: '2026-12-09T12:03:00Z' })
    api.getImprovementActionHistory.mockRejectedValue(new Error('Error 500'))

    renderEvaluations()
    fireEvent.click(await screen.findByRole('button', { name: /Equipo Demo · 29110-5-1-2/ }))

    const alert = await screen.findByRole('alert')
    expect(alert).toHaveTextContent('No se pudo cargar el historial de la acción')
    expect(alert).toHaveTextContent('Error 500')
  })

  it('pide confirmación antes de eliminar una evidencia', async () => {
    api.listAssessmentOrganizations.mockResolvedValue({ content: [{ id: 4, name: 'Equipo Demo' }] })
    api.listAssessmentStandards.mockResolvedValue({ content: [{ id: 7, code: '29110-5-1-2', title: 'Guía básica' }] })
    api.listAssessments.mockResolvedValue([record])
    api.getAssessment.mockResolvedValue({ assessment: record, answers: [{ itemId: 11, value: 'P', observation: null, responsibleId: 3, responsibleName: 'Eva', answeredAt: '2026-12-09T12:01:00Z' }] })
    api.getChecklist.mockResolvedValue([{ id: 2, code: 'DEMO-01', name: 'DEMO', order: 1, items: [{ id: 11, code: 'DEMO-1', statement: 'Ítem existente', expectedProduct: null, responsibleRole: 'DEMO', order: 1 }] }])
    api.listEvidence.mockResolvedValue([{ id: 21, type: 'ENLACE', originalFilename: null, link: 'https://example.org/acta', mimeType: null, sizeBytes: null, description: 'Acta', observation: null, responsibleId: 3, responsibleName: 'Eva', createdAt: '2026-12-09T12:02:00Z', updatedAt: '2026-12-09T12:02:00Z' }])
    const confirmar = vi.spyOn(window, 'confirm').mockReturnValue(false)

    renderEvaluations()
    fireEvent.click(await screen.findByRole('button', { name: /Equipo Demo · 29110-5-1-2/ }))
    fireEvent.click(await screen.findByRole('button', { name: 'Eliminar evidencia' }))

    expect(confirmar).toHaveBeenCalled()
    expect(api.deleteEvidence).not.toHaveBeenCalled()
    confirmar.mockReturnValue(true)
    fireEvent.click(screen.getByRole('button', { name: 'Eliminar evidencia' }))
    await waitFor(() => expect(api.deleteEvidence).toHaveBeenCalledWith(21))
    confirmar.mockRestore()
  })

  it('no recarga los selectores al aplicar los valores por defecto (regresión)', async () => {
    api.listAssessmentOrganizations.mockResolvedValue({ content: [{ id: 4, name: 'Equipo Demo' }] })
    api.listAssessmentStandards.mockResolvedValue({ content: [{ id: 7, code: '29110-5-1-2', title: 'Guía básica' }] })
    api.listAssessments.mockResolvedValue([])

    renderEvaluations()

    expect(await screen.findByRole('heading', { name: 'Listas de verificación' })).toBeInTheDocument()
    await waitFor(() => expect(api.listAssessmentOrganizations).toHaveBeenCalledTimes(1))
    await new Promise((resolver) => setTimeout(resolver, 20))
    expect(api.listAssessmentOrganizations).toHaveBeenCalledTimes(1)
    expect(api.listAssessmentStandards).toHaveBeenCalledTimes(1)
    expect(api.listAssessments).toHaveBeenCalledTimes(1)
    expect(screen.getByLabelText('Organización')).toHaveValue('4')
    expect(screen.getByLabelText('Norma')).toHaveValue('7')
  })
})
