import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import {
  guardarTokenAcceso,
  obtenerTokenAcceso,
  reiniciarApiClientParaPruebas,
} from '../auth/apiClient'
import { downloadReport } from './dashboardApi'

const fetchMock = vi.fn<(input: RequestInfo | URL, init?: RequestInit) => Promise<Response>>()

function urlDe(input: RequestInfo | URL): string {
  return typeof input === 'string' ? input : input instanceof URL ? input.href : input.url
}

function respuestaBinaria(
  status: number,
  cuerpo: string,
  cabeceras: Record<string, string> = {},
): Response {
  return {
    ok: status >= 200 && status < 300,
    status,
    headers: new Headers(cabeceras),
    json: async () => JSON.parse(cuerpo),
    blob: async () => new Blob([cuerpo]),
    text: async () => cuerpo,
  } as unknown as Response
}

beforeEach(() => {
  reiniciarApiClientParaPruebas()
  fetchMock.mockReset()
  vi.stubGlobal('fetch', fetchMock)
})

afterEach(() => {
  vi.unstubAllGlobals()
  reiniciarApiClientParaPruebas()
})

test('descarga el reporte por el cliente autenticado y renueva una vez tras 401', async () => {
  guardarTokenAcceso('jwt-viejo', 1800)
  let reportes = 0

  fetchMock.mockImplementation((input, init) => {
    const url = urlDe(input)
    if (url === '/api/v1/auth/refresh') {
      return Promise.resolve(respuestaBinaria(200, JSON.stringify({
        accessToken: 'jwt-renovado',
        tokenType: 'Bearer',
        expiresIn: 1800,
      }), { 'Content-Type': 'application/json' }))
    }
    if (url === '/api/v1/assessments/9/report?format=pdf') {
      reportes += 1
      if (reportes === 1) return Promise.resolve(respuestaBinaria(401, '{}'))
      return Promise.resolve(respuestaBinaria(200, 'PDF-REAL', {
        'Content-Type': 'application/pdf',
        'Content-Disposition': "attachment; filename*=UTF-8''reporte-%C3%A1cido.pdf",
      }))
    }
    throw new Error(`URL inesperada: ${url} ${init?.method ?? ''}`)
  })

  const descarga = await downloadReport(9, 'pdf')

  expect(await descarga.blob.text()).toBe('PDF-REAL')
  expect(descarga.contentType).toBe('application/pdf')
  expect(descarga.filename).toBe('reporte-ácido.pdf')
  expect(obtenerTokenAcceso()).toBe('jwt-renovado')

  const reporte = fetchMock.mock.calls.filter(([input]) => urlDe(input).includes('/report'))
  expect(reporte).toHaveLength(2)
  expect((reporte[0][1]?.headers as Record<string, string>).Authorization).toBe('Bearer jwt-viejo')
  expect((reporte[1][1]?.headers as Record<string, string>).Authorization).toBe('Bearer jwt-renovado')
  expect(reporte[1][1]?.credentials).toBe('include')
  expect(fetchMock.mock.calls.filter(([input]) => urlDe(input) === '/api/v1/auth/refresh')).toHaveLength(1)
})
