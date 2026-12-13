import { apiFetch } from '../auth/apiClient'
import type { AssessmentStatus } from '../assessments/assessmentsApi'
import type { AssessmentCounts, ComplianceState } from '../dashboard/dashboardApi'

/** Reapertura auditada: quién, cuándo, por qué y el resultado congelado que había antes. */
export interface Reopening {
  reopenedAt: string
  reopenedById: number
  reopenedByName: string
  reason: string
  previousFinalizedAt: string
  previousPercentage: number | null
  previousState: ComplianceState | null
}

export interface HistoryEntry {
  id: number
  organization: { id: number; name: string }
  standard: { id: number; code: string; title: string }
  evaluatorId: number
  evaluatorName: string
  startedAt: string
  finalizedAt: string | null
  status: AssessmentStatus
  // true: resultado congelado al finalizar; false: cálculo en vivo sobre el checklist activo.
  frozen: boolean
  percentage: number | null
  state: ComplianceState
  counts: AssessmentCounts
  reopenings: Reopening[]
}

export type Trend = 'MEJORA' | 'RETROCESO' | 'SIN_CAMBIO'

export interface Comparison {
  base: HistoryEntry
  target: HistoryEntry
  // Puntos porcentuales: destino − base; null si alguna no tiene ítems aplicables.
  percentageDifference: number | null
  stateChanged: boolean
  trend: Trend | null
}

export interface HistoryFilters {
  organizationId?: number
  standardId?: number
  status?: AssessmentStatus
  // Día de inicio `yyyy-MM-dd` en hora de Ecuador; ambos extremos incluidos.
  from?: string
  to?: string
}

/** Tamaño de página del historial; el backend usa el mismo valor por defecto (máximo 100). */
export const HISTORY_PAGE_SIZE = 20

export interface HistoryResults {
  content: HistoryEntry[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

async function json<T>(path: string, porDefecto: string): Promise<T> {
  const respuesta = await apiFetch(path)
  if (!respuesta.ok) {
    let mensaje = porDefecto
    try {
      const problema = (await respuesta.json()) as { detail?: string; title?: string }
      mensaje = problema.detail || problema.title || mensaje
    } catch {
      // Respuesta sin cuerpo JSON: se conserva el mensaje por defecto.
    }
    throw new Error(mensaje)
  }
  return (await respuesta.json()) as T
}

export function listHistory(
  filters: HistoryFilters = {},
  page = 0,
  size = HISTORY_PAGE_SIZE,
): Promise<HistoryResults> {
  const params = new URLSearchParams()
  for (const [clave, valor] of Object.entries(filters)) {
    if (valor !== undefined && valor !== '') params.set(clave, String(valor))
  }
  params.set('page', String(page))
  params.set('size', String(size))
  return json<HistoryResults>(`/assessments/history?${params.toString()}`, 'No se pudo cargar el historial')
}

export function compareAssessments(baseId: number, targetId: number): Promise<Comparison> {
  const params = new URLSearchParams({ baseId: String(baseId), targetId: String(targetId) })
  return json<Comparison>(`/assessments/compare?${params.toString()}`, 'No se pudo comparar las evaluaciones')
}
