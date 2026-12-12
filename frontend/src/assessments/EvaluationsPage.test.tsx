import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { EvaluationsPage } from './EvaluationsPage'
import type { AssessmentDetail, AssessmentRecord } from './assessmentsApi'

const api = vi.hoisted(() => ({
  listAssessmentOrganizations: vi.fn(), listAssessmentStandards: vi.fn(), listAssessments: vi.fn(),
  createAssessment: vi.fn(), getAssessment: vi.fn(), getChecklist: vi.fn(), saveAnswer: vi.fn(), finalizeAssessment: vi.fn(),
}))
vi.mock('./assessmentsApi', () => api)

const record: AssessmentRecord = { id: 9, organizationId: 4, organizationName: 'Equipo Demo', standardId: 7, standardCode: '29110-5-1-2', standardTitle: 'Guía básica', evaluatorId: 3, evaluatorName: 'Eva', startedAt: '2026-12-09T12:00:00Z', status: 'EN_PROGRESO', finalizedAt: null }
const detail: AssessmentDetail = { assessment: record, answers: [] }

afterEach(() => { cleanup(); vi.clearAllMocks() })

describe('EvaluationsPage', () => {
  it('crea una evaluación y permite registrar una respuesta y observación', async () => {
    api.listAssessmentOrganizations.mockResolvedValue({ content: [{ id: 4, name: 'Equipo Demo' }] })
    api.listAssessmentStandards.mockResolvedValue({ content: [{ id: 7, code: '29110-5-1-2', title: 'Guía básica' }] })
    api.listAssessments.mockResolvedValue([])
    api.createAssessment.mockResolvedValue(record)
    api.getAssessment.mockResolvedValue(detail)
    api.getChecklist.mockResolvedValue([{ id: 2, code: 'DEMO-01', name: 'DEMO no normativo', order: 1, items: [{ id: 11, code: 'DEMO-1', statement: 'Ítem ficticio', expectedProduct: null, responsibleRole: 'DEMO', order: 1 }] }])
    api.saveAnswer.mockResolvedValue({ assessment: record, answers: [{ itemId: 11, value: 'P', observation: 'En revisión', responsibleId: 3, responsibleName: 'Eva', answeredAt: '2026-12-09T12:01:00Z' }] })
    render(<EvaluationsPage />)
    fireEvent.click(await screen.findByRole('button', { name: 'Iniciar evaluación' }))
    expect(await screen.findByText(/Ítem ficticio/)).toBeInTheDocument()
    fireEvent.change(screen.getByLabelText('Observación'), { target: { value: 'En revisión' } })
    fireEvent.click(screen.getByLabelText('Parcial'))
    await waitFor(() => expect(api.saveAnswer).toHaveBeenCalledWith(9, 11, 'P', 'En revisión'))
    expect(await screen.findByText(/Responsable: Eva/)).toBeInTheDocument()
    expect(screen.getByRole('heading', { name: 'Listas de verificación' })).toBeInTheDocument()
  })

  it('finaliza cuando todos los ítems están respondidos y deja la evaluación en solo lectura', async () => {
    const answered: AssessmentDetail = { assessment: record, answers: [{ itemId: 11, value: 'C', observation: null, responsibleId: 3, responsibleName: 'Eva', answeredAt: '2026-12-13T01:30:00Z' }] }
    api.listAssessmentOrganizations.mockResolvedValue({ content: [{ id: 4, name: 'Equipo Demo' }] })
    api.listAssessmentStandards.mockResolvedValue({ content: [{ id: 7, code: '29110-5-1-2', title: 'Guía básica' }] })
    api.listAssessments.mockResolvedValue([record])
    api.getAssessment.mockResolvedValue(answered)
    api.getChecklist.mockResolvedValue([{ id: 2, code: 'DEMO-01', name: 'DEMO no normativo', order: 1, items: [{ id: 11, code: 'DEMO-1', statement: 'Ítem ficticio', expectedProduct: null, responsibleRole: 'DEMO', order: 1 }] }])
    api.finalizeAssessment.mockResolvedValue({ ...record, status: 'FINALIZADA', finalizedAt: '2026-12-13T02:00:00Z' })
    render(<EvaluationsPage />)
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
    render(<EvaluationsPage />)
    fireEvent.click(await screen.findByRole('button', { name: /Equipo Demo · 29110-5-1-2/ }))
    expect(await screen.findByRole('button', { name: 'Finalizar evaluación' })).toBeDisabled()
    expect(screen.getByText(/Responde todos los ítems para poder finalizar/)).toBeInTheDocument()
  })

  it('muestra los errores de carga del servicio', async () => {
    api.listAssessmentOrganizations.mockRejectedValue(new Error('API no disponible'))
    render(<EvaluationsPage />)
    expect(await screen.findByRole('alert')).toHaveTextContent('API no disponible')
  })

  it('no recarga los selectores al aplicar los valores por defecto (regresión)', async () => {
    api.listAssessmentOrganizations.mockResolvedValue({ content: [{ id: 4, name: 'Equipo Demo' }] })
    api.listAssessmentStandards.mockResolvedValue({ content: [{ id: 7, code: '29110-5-1-2', title: 'Guía básica' }] })
    api.listAssessments.mockResolvedValue([])

    render(<EvaluationsPage />)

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
