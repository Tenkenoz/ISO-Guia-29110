import { API_BASE_URL, apiFetch } from '../auth/apiClient'

export type TargetProfile = 'ENTRADA' | 'BASICO' | 'INTERMEDIO' | 'AVANZADO'

export const TARGET_PROFILES: TargetProfile[] = ['ENTRADA', 'BASICO', 'INTERMEDIO', 'AVANZADO']

export interface Organization {
  id: number
  name: string
  teamSize: number
  targetProfile: TargetProfile
  active: boolean
  version: number
  createdAt: string
  updatedAt: string
}

export interface OrganizationPage {
  content: Organization[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export interface OrganizationCreateInput {
  name: string
  teamSize: number
  targetProfile: TargetProfile
}

export interface OrganizationUpdateInput extends OrganizationCreateInput {
  version: number
}

export interface FieldError {
  field?: string
  message?: string
}

export interface ProblemDetail {
  type?: string
  title?: string
  status?: number
  detail?: string
  instance?: string
  errors?: FieldError[]
}

export class OrganizationApiError extends Error {
  readonly status: number
  readonly problem: ProblemDetail | null

  constructor(message: string, status: number, problem: ProblemDetail | null) {
    super(message)
    this.name = 'OrganizationApiError'
    this.status = status
    this.problem = problem
  }
}

function esObjeto(valor: unknown): valor is Record<string, unknown> {
  return typeof valor === 'object' && valor !== null
}

// Muestra el mensaje RFC 7807 del backend; nunca inventa un éxito local.
async function leerProblema(respuesta: Response, porDefecto: string): Promise<OrganizationApiError> {
  let problem: ProblemDetail | null = null
  try {
    const datos: unknown = await respuesta.json()
    if (esObjeto(datos)) {
      problem = datos as ProblemDetail
    }
  } catch {
    // Respuesta sin cuerpo JSON: se conserva el mensaje por defecto.
  }
  const detalle = typeof problem?.detail === 'string' ? problem.detail.trim() : ''
  const titulo = typeof problem?.title === 'string' ? problem.title.trim() : ''
  let mensaje = detalle || titulo || porDefecto
  if (Array.isArray(problem?.errors) && problem.errors.length > 0) {
    const campos = problem.errors
      .map((error) => {
        const campo = typeof error.field === 'string' ? `${error.field}: ` : ''
        const texto = typeof error.message === 'string' ? error.message.trim() : ''
        return texto ? `${campo}${texto}` : ''
      })
      .filter(Boolean)
    if (campos.length > 0) mensaje = `${mensaje} ${campos.join(' ')}`
  }
  return new OrganizationApiError(mensaje, respuesta.status, problem)
}

async function leerJson<T>(respuesta: Response, mensaje: string): Promise<T> {
  try {
    return (await respuesta.json()) as T
  } catch {
    throw new OrganizationApiError(mensaje, respuesta.status, null)
  }
}

function ruta(params: URLSearchParams): string {
  const consulta = params.toString()
  return consulta ? `/organizations?${consulta}` : '/organizations'
}

export async function listOrganizations(opciones: {
  q?: string
  page?: number
  size?: number
  includeInactive?: boolean
} = {}): Promise<OrganizationPage> {
  const params = new URLSearchParams()
  const q = opciones.q?.trim()
  const page = opciones.page ?? 0
  const size = opciones.size ?? 20
  if (q) params.set('q', q)
  params.set('page', String(page))
  params.set('size', String(size))
  if (opciones.includeInactive) params.set('includeInactive', 'true')

  let respuesta: Response
  try {
    respuesta = await apiFetch(ruta(params))
  } catch (error) {
    throw new OrganizationApiError(
      error instanceof Error ? error.message : 'No se pudo conectar con el servidor',
      0,
      null,
    )
  }
  if (!respuesta.ok) throw await leerProblema(respuesta, 'No se pudieron cargar las organizaciones')
  return leerJson<OrganizationPage>(respuesta, 'Respuesta de organizaciones inválida')
}

export async function getOrganization(id: number): Promise<Organization> {
  let respuesta: Response
  try {
    respuesta = await apiFetch(`/organizations/${id}`)
  } catch (error) {
    throw new OrganizationApiError(
      error instanceof Error ? error.message : 'No se pudo conectar con el servidor',
      0,
      null,
    )
  }
  if (!respuesta.ok) throw await leerProblema(respuesta, 'No se pudo consultar la organización')
  return leerJson<Organization>(respuesta, 'Respuesta de organización inválida')
}

async function enviarJson(
  rutaPeticion: string,
  method: 'POST' | 'PUT',
  input: OrganizationCreateInput | OrganizationUpdateInput,
  porDefecto: string,
): Promise<Organization> {
  let respuesta: Response
  try {
    respuesta = await apiFetch(rutaPeticion, {
      method,
      body: JSON.stringify(input),
    })
  } catch (error) {
    throw new OrganizationApiError(
      error instanceof Error ? error.message : 'No se pudo conectar con el servidor',
      0,
      null,
    )
  }
  if (!respuesta.ok) throw await leerProblema(respuesta, porDefecto)
  return leerJson<Organization>(respuesta, 'Respuesta de organización inválida')
}

export function createOrganization(input: OrganizationCreateInput): Promise<Organization> {
  return enviarJson('/organizations', 'POST', input, 'No se pudo crear la organización')
}

export function updateOrganization(id: number, input: OrganizationUpdateInput): Promise<Organization> {
  return enviarJson(`/organizations/${id}`, 'PUT', input, 'No se pudo guardar la organización')
}

export async function deactivateOrganization(id: number): Promise<void> {
  let respuesta: Response
  try {
    respuesta = await apiFetch(`/organizations/${id}`, { method: 'DELETE' })
  } catch (error) {
    throw new OrganizationApiError(
      error instanceof Error ? error.message : 'No se pudo conectar con el servidor',
      0,
      null,
    )
  }
  if (!respuesta.ok) throw await leerProblema(respuesta, 'No se pudo desactivar la organización')
}

// Utilidad pública para que la pantalla muestre cualquier error de la API.
export function mensajeDeError(error: unknown): string {
  if (error instanceof OrganizationApiError) return error.message
  if (error instanceof Error) return error.message
  return 'Ocurrió un error inesperado'
}

export { API_BASE_URL }
