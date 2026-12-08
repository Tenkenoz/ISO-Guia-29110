// URL base exacta del contrato OpenAPI. Incluye el prefijo /api/v1.
const configurada = import.meta.env.VITE_API_BASE_URL?.trim()

export const API_BASE_URL: string = (
  configurada && configurada.length > 0 ? configurada : '/api/v1'
).replace(/\/+$/, '')
