import { API_BASE_URL } from '../config'

export interface Family { id: number; code: string; name: string; description?: string | null }
export interface MapStandard { id: number; code: string; title: string; edition: string; documentType: string; accessType: string; sourceStatus: string }
export interface Standard extends MapStandard { family: Family; active: boolean; officialUrl?: string | null }
export interface CatalogMap { families: { family: Family; standards: MapStandard[] }[]; relations: { fromStandardId: number; toStandardId: number; relationType: string }[] }
export interface StandardPage { content: Standard[]; page: number; size: number; totalElements: number; totalPages: number }
export interface RelatedStandard { id: number; code: string; title: string; relationType: string; description?: string | null }
export interface StandardDetail extends Standard {
  sourceVerifiedAt?: string | null
  audience: string
  purpose: string
  introduction: string
  contentSummary?: string | null
  sourceCitation: string
  relatedStandards: RelatedStandard[]
}

/** Error HTTP de la API pública; conserva el código para distinguir 404 de otros fallos. */
export class PublicApiError extends Error {
  readonly status: number
  constructor(status: number) {
    super(`HTTP ${status}`)
    this.name = 'PublicApiError'
    this.status = status
  }
}

export async function publicGet<T>(path: string, signal: AbortSignal): Promise<T> {
  const response = await fetch(`${API_BASE_URL}${path}`, { signal })
  if (!response.ok) throw new PublicApiError(response.status)
  return response.json() as Promise<T>
}
