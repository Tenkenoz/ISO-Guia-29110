import { apiFetch } from '../auth/apiClient'
import { listOrganizations } from '../organizations/organizationsApi'
import type { Organization } from '../organizations/organizationsApi'
import { listAssessmentStandards } from '../assessments/assessmentsApi'
import type { Standard } from '../library/libraryApi'

export type ComplianceState =
  | 'NO_INICIADO'
  | 'EN_INICIO'
  | 'EN_PROGRESO'
  | 'CASI_CONFORME'
  | 'CONFORME'
  | 'SIN_ITEMS_APLICABLES'

export interface AssessmentCounts {
  totalItems: number
  answeredItems: number
  applicableItems: number
  evaluatedApplicableItems: number
  c: number
  p: number
  nc: number
  na: number
}

export interface ImprovementAction {
  description: string
  responsible: string | null
  dueDate: string | null
  status: string | null
}

export interface Gap {
  itemId: number
  itemCode: string
  sectionCode: string
  statement: string
  value: 'P' | 'NC'
  observation: string | null
  improvementAction: ImprovementAction | null
  // Additive field from the shared contract: persisted legacy action text.
  actionText?: string | null
}

export interface SectionMetric {
  sectionId: number
  sectionCode: string
  sectionName: string
  percentage: number | null
  state: ComplianceState
  c: number
  p: number
  nc: number
  na: number
  applicableItems: number
  evaluatedApplicableItems: number
}

export interface MetricsResponse {
  assessmentId: number
  percentage: number | null
  state: ComplianceState
  counts: AssessmentCounts
  bySection: SectionMetric[]
  gaps: Gap[]
}

export interface TrendPoint {
  assessmentId: number
  date: string
  percentage: number | null
  state: ComplianceState
}

export interface DashboardStandard {
  standard: { id: number; code: string; title: string }
  latestAssessmentId: number | null
  percentage: number | null
  state: ComplianceState | null
  counts: AssessmentCounts | null
  finalizedAt: string | null
  trend: TrendPoint[]
}

export interface DashboardResponse {
  organization: { id: number; name: string }
  generatedAt: string
  standards: DashboardStandard[]
}

export interface GapList {
  assessmentId: number
  gaps: Gap[]
}

export interface ReportDownload {
  blob: Blob
  filename: string
  contentType: string
}

export interface TableroOptions {
  organizations: Organization[]
  standards: Standard[]
}

async function leerError(respuesta: Response, porDefecto: string): Promise<Error> {
  let mensaje = porDefecto
  try {
    const problema = (await respuesta.json()) as { detail?: string; title?: string }
    mensaje = problema.detail || problema.title || mensaje
  } catch {
    // Respuesta sin cuerpo JSON: se conserva el mensaje por defecto.
  }
  return new Error(mensaje)
}

async function json<T>(path: string, porDefecto: string): Promise<T> {
  const respuesta = await apiFetch(path)
  if (!respuesta.ok) throw await leerError(respuesta, porDefecto)
  try {
    return (await respuesta.json()) as T
  } catch {
    throw new Error('Respuesta del servidor inválida')
  }
}

export async function loadTableroOptions(): Promise<TableroOptions> {
  const [organizaciones, normas] = await Promise.all([
    listOrganizations({ page: 0, size: 100 }),
    listAssessmentStandards(),
  ])
  return {
    organizations: organizaciones.content,
    standards: normas.content.filter((norma) => norma.active !== false),
  }
}

export function getDashboard(organizationId: number, standardId?: number): Promise<DashboardResponse> {
  const params = new URLSearchParams({ organizationId: String(organizationId) })
  if (standardId !== undefined) params.set('standardId', String(standardId))
  return json<DashboardResponse>(`/dashboard?${params.toString()}`, 'No se pudo cargar el tablero')
}

export function getMetrics(assessmentId: number): Promise<MetricsResponse> {
  return json<MetricsResponse>(`/assessments/${assessmentId}/metrics`, 'No se pudieron cargar las métricas')
}

export function getGaps(assessmentId: number): Promise<GapList> {
  return json<GapList>(`/assessments/${assessmentId}/gaps`, 'No se pudieron cargar las brechas')
}

function nombreDesdeContentDisposition(cabecera: string | null, formato: 'pdf' | 'xlsx'): string {
  if (cabecera) {
    const utf8 = /filename\*=UTF-8''([^;]+)/i.exec(cabecera)
    if (utf8?.[1]) {
      try {
        return decodeURIComponent(utf8[1].trim().replace(/^"|"$/g, ''))
      } catch {
        // Se intenta el nombre simple a continuación.
      }
    }
    const simple = /filename="?([^";]+)"?/i.exec(cabecera)
    if (simple?.[1]) return simple[1].trim()
  }
  return `reporte-evaluacion.${formato}`
}

// El reporte es binario y pasa por el mismo cliente autenticado de la API:
// conserva Bearer, cookie/credenciales y el reintento único de refresh ante 401.
export async function downloadReport(
  assessmentId: number,
  formato: 'pdf' | 'xlsx',
): Promise<ReportDownload> {
  const respuesta = await apiFetch(`/assessments/${assessmentId}/report?format=${formato}`)
  if (!respuesta.ok) throw await leerError(respuesta, 'No se pudo descargar el reporte')
  return {
    blob: await respuesta.blob(),
    filename: nombreDesdeContentDisposition(respuesta.headers.get('Content-Disposition'), formato),
    contentType: respuesta.headers.get('Content-Type') || '',
  }
}
