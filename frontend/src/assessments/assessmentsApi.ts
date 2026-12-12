import { apiFetch } from '../auth/apiClient'
import type { StandardPage } from '../library/libraryApi'
import type { OrganizationPage } from '../organizations/organizationsApi'

// FINALIZADA: resultado congelado y solo lectura hasta una reapertura auditada (RF-14).
export type AssessmentStatus = 'EN_PROGRESO' | 'FINALIZADA'
export interface ChecklistItem { id: number; code: string; statement: string; expectedProduct: string | null; responsibleRole: string | null; order: number }
export interface ChecklistSection { id: number; code: string; name: string; order: number; items: ChecklistItem[] }
export interface AssessmentRecord { id: number; organizationId: number; organizationName: string; standardId: number; standardCode: string; standardTitle: string; evaluatorId: number; evaluatorName: string; startedAt: string; status: AssessmentStatus; finalizedAt: string | null }
export interface AnswerRecord { itemId: number; value: 'C' | 'P' | 'NC' | 'NA'; observation: string | null; responsibleId: number | null; responsibleName: string | null; answeredAt: string }
export interface AssessmentDetail { assessment: AssessmentRecord; answers: AnswerRecord[] }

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
