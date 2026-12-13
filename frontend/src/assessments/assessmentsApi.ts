import { apiFetch } from '../auth/apiClient'
import type { StandardPage } from '../library/libraryApi'
import type { OrganizationPage } from '../organizations/organizationsApi'

// FINALIZADA: resultado congelado y solo lectura hasta una reapertura auditada (RF-14).
export type AssessmentStatus = 'EN_PROGRESO' | 'FINALIZADA'
export interface ChecklistItem { id: number; code: string; statement: string; expectedProduct: string | null; responsibleRole: string | null; order: number; process?: string | null; activity?: string | null; task?: string | null; expectedEvidence?: string | null; sourceDocument?: string | null; sourceReference?: string | null; sourceUrl?: string | null; validationStatus?: 'PENDIENTE_VALIDACION' | 'VALIDADO' | 'DEMO_NO_NORMATIVO' }
export interface ChecklistSection { id: number; code: string; name: string; order: number; items: ChecklistItem[] }
export interface AssessmentRecord { id: number; organizationId: number; organizationName: string; standardId: number; standardCode: string; standardTitle: string; evaluatorId: number; evaluatorName: string; startedAt: string; status: AssessmentStatus; finalizedAt: string | null }
export interface AnswerRecord { itemId: number; value: 'C' | 'P' | 'NC' | 'NA'; observation: string | null; responsibleId: number | null; responsibleName: string | null; answeredAt: string }
export interface AssessmentDetail { assessment: AssessmentRecord; answers: AnswerRecord[] }
export interface EvidenceRecord { id: number; type: 'ARCHIVO' | 'ENLACE'; originalFilename: string | null; link: string | null; mimeType: string | null; sizeBytes: number | null; description: string; observation: string | null; responsibleId: number | null; responsibleName: string | null; createdAt: string; updatedAt: string }
export interface ImprovementActionRecord { id: number; itemId: number; description: string; finding: string; priority: 'BAJA' | 'MEDIA' | 'ALTA' | 'CRITICA'; status: 'ABIERTA' | 'EN_CURSO' | 'CERRADA' | 'CANCELADA'; responsibleId: number; responsibleName: string; identifiedAt: string; dueDate: string | null; observation: string | null; updatedAt: string }
export interface ImprovementActionHistory { id: number; actionId: number; userId: number; userName: string; event: 'CREADA' | 'ACTUALIZADA'; detail: string; createdAt: string }

async function json<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await apiFetch(path, init)
  if (!response.ok) {
    let detail = `Error ${response.status}`
    try { const problem = await response.json() as { detail?: string; title?: string }; detail = problem.detail || problem.title || detail } catch { /* respuesta vacía */ }
    throw new Error(detail)
  }
  return response.json() as Promise<T>
}

export const listAssessmentOrganizations = () => json<OrganizationPage>('/organizations?page=0&size=100')
export const listAssessmentStandards = () => json<StandardPage>('/standards?page=0&size=100')
export const listAssessments = () => json<AssessmentRecord[]>('/assessments')
export const getChecklist = (standardId: number) => json<ChecklistSection[]>(`/standards/${standardId}/checklist`)
export const getAssessment = (id: number) => json<AssessmentDetail>(`/assessments/${id}`)
export const createAssessment = (organizationId: number, standardId: number) => json<AssessmentRecord>('/assessments', { method: 'POST', body: JSON.stringify({ organizationId, standardId }) })
export const saveAnswer = (assessmentId: number, itemId: number, value: AnswerRecord['value'], observation: string) => json<AssessmentDetail>(`/assessments/${assessmentId}/responses/${itemId}`, { method: 'PUT', body: JSON.stringify({ value, observation }) })
export const finalizeAssessment = (id: number) => json<AssessmentRecord>(`/assessments/${id}/finalize`, { method: 'POST' })
export const reopenAssessment = (id: number, reason: string) => json<AssessmentRecord>(`/assessments/${id}/reopen`, { method: 'POST', body: JSON.stringify({ reason }) })
export const listEvidence = (assessmentId: number, itemId: number) => json<EvidenceRecord[]>(`/assessments/${assessmentId}/responses/${itemId}/evidences`)
export const addEvidenceLink = (assessmentId: number, itemId: number, url: string, description: string, observation: string) => json<EvidenceRecord>(`/assessments/${assessmentId}/responses/${itemId}/evidences`, { method: 'POST', body: JSON.stringify({ url, description, observation }) })
export const uploadEvidence = (assessmentId: number, itemId: number, file: File, description: string, observation: string) => {
  const form = new FormData()
  form.set('file', file)
  form.set('description', description)
  if (observation.trim()) form.set('observation', observation)
  return json<EvidenceRecord>(`/assessments/${assessmentId}/responses/${itemId}/evidences/file`, { method: 'POST', body: form })
}
export const updateEvidence = (id: number, description: string, observation: string) => json<EvidenceRecord>(`/evidences/${id}`, { method: 'PUT', body: JSON.stringify({ description, observation }) })
export const deleteEvidence = async (id: number) => {
  const response = await apiFetch(`/evidences/${id}`, { method: 'DELETE' })
  if (!response.ok) throw new Error(`No se pudo eliminar la evidencia (${response.status})`)
}
export const downloadEvidence = async (id: number) => {
  const response = await apiFetch(`/evidences/${id}/download`)
  if (!response.ok) throw new Error(`No se pudo descargar la evidencia (${response.status})`)
  return response.blob()
}
export const getImprovementAction = (assessmentId: number, itemId: number) => json<ImprovementActionRecord>(`/assessments/${assessmentId}/responses/${itemId}/improvement-action`)
export const saveImprovementAction = (assessmentId: number, itemId: number, action: { description: string; finding: string; priority: ImprovementActionRecord['priority']; status: ImprovementActionRecord['status']; responsibleId: number | null; dueDate: string | null; observation: string | null }) => json<ImprovementActionRecord>(`/assessments/${assessmentId}/responses/${itemId}/improvement-action`, { method: 'PUT', body: JSON.stringify(action) })
export const getImprovementActionHistory = (assessmentId: number, itemId: number) => json<ImprovementActionHistory[]>(`/assessments/${assessmentId}/responses/${itemId}/improvement-action/history`)
