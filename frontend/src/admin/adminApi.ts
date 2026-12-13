import { apiFetch } from '../auth/apiClient'

export type Rol = 'ADMINISTRADOR' | 'EVALUADOR' | 'CONSULTOR'
export type DocumentType = 'VISION_GENERAL' | 'PERFIL' | 'EVALUACION_CERTIFICACION' | 'GUIA'
export type AccessType = 'GRATUITO' | 'PAGO' | 'INSTITUCIONAL' | 'VERIFICAR'
export type SourceStatus = 'VERIFICADO' | 'PENDIENTE' | 'NO_DISPONIBLE'
export type ValidationStatus = 'PENDIENTE_VALIDACION' | 'VALIDADO' | 'DEMO_NO_NORMATIVO'

export const ROLES: Rol[] = ['ADMINISTRADOR', 'EVALUADOR', 'CONSULTOR']
export const DOCUMENT_TYPES: DocumentType[] = [
  'VISION_GENERAL',
  'PERFIL',
  'EVALUACION_CERTIFICACION',
  'GUIA',
]
export const ACCESS_TYPES: AccessType[] = ['GRATUITO', 'PAGO', 'INSTITUCIONAL', 'VERIFICAR']
export const SOURCE_STATUSES: SourceStatus[] = ['VERIFICADO', 'PENDIENTE', 'NO_DISPONIBLE']
export const VALIDATION_STATUSES: ValidationStatus[] = [
  'PENDIENTE_VALIDACION',
  'VALIDADO',
  'DEMO_NO_NORMATIVO',
]

export interface Family {
  id: number
  code: string
  name: string
  description: string
  sortOrder: number
}

export interface FamilyInput {
  code: string
  name: string
  description?: string
  sortOrder?: number
}

export interface Standard {
  id: number
  code: string
  title: string
  edition: string
  documentType: DocumentType
  accessType: AccessType
  sourceStatus: SourceStatus
  family: Family
  officialUrl: string
  sourceVerifiedAt: string | null
  active: boolean
  audience?: string
  purpose?: string
  introduction?: string
  contentSummary?: string
  sourceCitation?: string
  sortOrder?: number
}

export interface StandardInput {
  familyId: number
  code: string
  title: string
  edition: string
  documentType: DocumentType
  audience?: string
  purpose?: string
  introduction?: string
  contentSummary?: string
  officialUrl: string
  accessType: AccessType
  sourceCitation: string
  sourceStatus: SourceStatus
  sourceVerifiedAt?: string | null
  sortOrder?: number
  active?: boolean
}

export interface Section {
  id: number
  standardId: number
  code: string
  name: string
  description: string
  sortOrder: number
  active: boolean
}

export interface SectionInput {
  code: string
  name: string
  description?: string
  sortOrder: number
  active?: boolean
}

export interface ChecklistItem {
  id: number
  sectionId: number
  code: string
  statement: string
  expectedEvidence: string | null
  responsibleRole: string | null
  sortOrder: number
  active: boolean
  process: string | null
  activity: string | null
  task: string | null
  sourceDocument: string | null
  sourceReference: string | null
  sourceUrl: string | null
  validationStatus: ValidationStatus
}

export interface ItemInput {
  code: string
  statement: string
  expectedEvidence?: string
  responsibleRole?: string
  sortOrder: number
  active?: boolean
  process?: string
  activity?: string
  task?: string
  sourceDocument?: string
  sourceReference?: string
  sourceUrl?: string
  validationStatus?: ValidationStatus
}

export interface AdminUser {
  id: number
  fullName: string
  email: string
  role: Rol
  active: boolean
  lastLoginAt: string | null
  createdAt: string
}

export interface UserInput {
  fullName: string
  email: string
  role: Rol
  password?: string
  newPassword?: string
  active?: boolean
}

export interface AuditEntry {
  id: number
  actorId: number
  actorName: string
  action: string
  resource: string
  resourceId: number | null
  summary: string
  createdAt: string
}

export interface Page<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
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

export class AdminApiError extends Error {
  readonly status: number
  readonly problem: ProblemDetail | null

  constructor(message: string, status: number, problem: ProblemDetail | null) {
    super(message)
    this.name = 'AdminApiError'
    this.status = status
    this.problem = problem
  }
}

function esObjeto(valor: unknown): valor is Record<string, unknown> {
  return typeof valor === 'object' && valor !== null
}

async function leerProblema(respuesta: Response, porDefecto: string): Promise<AdminApiError> {
  let problem: ProblemDetail | null = null
  try {
    const datos: unknown = await respuesta.json()
    if (esObjeto(datos)) problem = datos as ProblemDetail
  } catch {
    // Respuesta sin cuerpo JSON.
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
  return new AdminApiError(mensaje, respuesta.status, problem)
}

async function pedir<T>(
  ruta: string,
  init: RequestInit = {},
  porDefecto = 'No se pudo completar la operación',
): Promise<T> {
  let respuesta: Response
  try {
    respuesta = await apiFetch(ruta, init)
  } catch (error) {
    throw new AdminApiError(
      error instanceof Error ? error.message : 'No se pudo conectar con el servidor',
      0,
      null,
    )
  }
  if (!respuesta.ok) throw await leerProblema(respuesta, porDefecto)
  if (respuesta.status === 204) return undefined as T
  try {
    return (await respuesta.json()) as T
  } catch {
    throw new AdminApiError('Respuesta del servidor inválida', respuesta.status, null)
  }
}

export function mensajeDeError(error: unknown): string {
  if (error instanceof AdminApiError) return error.message
  if (error instanceof Error) return error.message
  return 'Ocurrió un error inesperado'
}

// ------------------------------------------------------------------ familias

export function listFamilies(): Promise<Family[]> {
  return pedir<Family[]>('/admin/families', {}, 'No se pudieron cargar las familias')
}

export function createFamily(input: FamilyInput): Promise<Family> {
  return pedir<Family>('/admin/families', {
    method: 'POST',
    body: JSON.stringify(input),
  }, 'No se pudo crear la familia')
}

export function updateFamily(id: number, input: FamilyInput): Promise<Family> {
  return pedir<Family>(`/admin/families/${id}`, {
    method: 'PUT',
    body: JSON.stringify(input),
  }, 'No se pudo guardar la familia')
}

export function deleteFamily(id: number): Promise<void> {
  return pedir<void>(`/admin/families/${id}`, { method: 'DELETE' }, 'No se pudo eliminar la familia')
}

// -------------------------------------------------------------------- normas

export function listStandards(opciones: {
  q?: string
  includeInactive?: boolean
  page?: number
  size?: number
} = {}): Promise<Page<Standard>> {
  const params = new URLSearchParams()
  if (opciones.q?.trim()) params.set('q', opciones.q.trim())
  params.set('includeInactive', String(opciones.includeInactive ?? true))
  params.set('page', String(opciones.page ?? 0))
  params.set('size', String(opciones.size ?? 50))
  return pedir<Page<Standard>>(
    `/admin/standards?${params.toString()}`,
    {},
    'No se pudieron cargar las normas',
  )
}

export function getStandard(id: number): Promise<Standard> {
  return pedir<Standard>(`/admin/standards/${id}`, {}, 'No se pudo consultar la norma')
}

export function createStandard(input: StandardInput): Promise<Standard> {
  return pedir<Standard>('/admin/standards', {
    method: 'POST',
    body: JSON.stringify(input),
  }, 'No se pudo crear la norma')
}

export function updateStandard(id: number, input: StandardInput): Promise<Standard> {
  return pedir<Standard>(`/admin/standards/${id}`, {
    method: 'PUT',
    body: JSON.stringify(input),
  }, 'No se pudo guardar la norma')
}

export function deactivateStandard(id: number): Promise<void> {
  return pedir<void>(`/admin/standards/${id}`, { method: 'DELETE' }, 'No se pudo desactivar la norma')
}

// ----------------------------------------------------------------- apartados

export function listSections(standardId: number): Promise<Section[]> {
  return pedir<Section[]>(
    `/admin/standards/${standardId}/sections`,
    {},
    'No se pudieron cargar los apartados',
  )
}

export function createSection(standardId: number, input: SectionInput): Promise<Section> {
  return pedir<Section>(`/admin/standards/${standardId}/sections`, {
    method: 'POST',
    body: JSON.stringify(input),
  }, 'No se pudo crear el apartado')
}

export function updateSection(id: number, input: SectionInput): Promise<Section> {
  return pedir<Section>(`/admin/sections/${id}`, {
    method: 'PUT',
    body: JSON.stringify(input),
  }, 'No se pudo guardar el apartado')
}

export function deactivateSection(id: number): Promise<void> {
  return pedir<void>(`/admin/sections/${id}`, { method: 'DELETE' }, 'No se pudo desactivar el apartado')
}

// --------------------------------------------------------------------- ítems

export function listItems(sectionId: number): Promise<ChecklistItem[]> {
  return pedir<ChecklistItem[]>(
    `/admin/sections/${sectionId}/items`,
    {},
    'No se pudieron cargar los ítems',
  )
}

export function createItem(sectionId: number, input: ItemInput): Promise<ChecklistItem> {
  return pedir<ChecklistItem>(`/admin/sections/${sectionId}/items`, {
    method: 'POST',
    body: JSON.stringify(input),
  }, 'No se pudo crear el ítem')
}

export function updateItem(id: number, input: ItemInput): Promise<ChecklistItem> {
  return pedir<ChecklistItem>(`/admin/items/${id}`, {
    method: 'PUT',
    body: JSON.stringify(input),
  }, 'No se pudo guardar el ítem')
}

export function deactivateItem(id: number): Promise<void> {
  return pedir<void>(`/admin/items/${id}`, { method: 'DELETE' }, 'No se pudo desactivar el ítem')
}

// ------------------------------------------------------------------ usuarios

export function listUsers(opciones: {
  q?: string
  role?: Rol | ''
  active?: boolean | null
  page?: number
  size?: number
} = {}): Promise<Page<AdminUser>> {
  const params = new URLSearchParams()
  if (opciones.q?.trim()) params.set('q', opciones.q.trim())
  if (opciones.role) params.set('role', opciones.role)
  if (opciones.active !== null && opciones.active !== undefined) {
    params.set('active', String(opciones.active))
  }
  params.set('page', String(opciones.page ?? 0))
  params.set('size', String(opciones.size ?? 20))
  return pedir<Page<AdminUser>>(
    `/admin/users?${params.toString()}`,
    {},
    'No se pudieron cargar los usuarios',
  )
}

export function createUser(input: UserInput): Promise<AdminUser> {
  return pedir<AdminUser>('/admin/users', {
    method: 'POST',
    body: JSON.stringify({
      fullName: input.fullName,
      email: input.email,
      password: input.password,
      role: input.role,
    }),
  }, 'No se pudo crear el usuario')
}

export function updateUser(id: number, input: UserInput): Promise<AdminUser> {
  return pedir<AdminUser>(`/admin/users/${id}`, {
    method: 'PUT',
    body: JSON.stringify({
      fullName: input.fullName,
      email: input.email,
      role: input.role,
      newPassword: input.newPassword || null,
      active: input.active,
    }),
  }, 'No se pudo guardar el usuario')
}

export function setUserStatus(id: number, active: boolean): Promise<AdminUser> {
  return pedir<AdminUser>(`/admin/users/${id}/status`, {
    method: 'PATCH',
    body: JSON.stringify({ active }),
  }, 'No se pudo cambiar el estado del usuario')
}

export function deleteUser(id: number): Promise<void> {
  return pedir<void>(`/admin/users/${id}`, { method: 'DELETE' }, 'No se pudo desactivar el usuario')
}

// ----------------------------------------------------------------- auditoría

export function listAudit(limit = 50): Promise<AuditEntry[]> {
  return pedir<AuditEntry[]>(`/admin/audit?limit=${limit}`, {}, 'No se pudo cargar la auditoría')
}
