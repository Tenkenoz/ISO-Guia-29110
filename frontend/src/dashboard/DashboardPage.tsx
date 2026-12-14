import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from '../auth/useAuth'
import { MODULOS } from '../auth/permisos'
import { DashboardIcon } from '../components/FieldIcons'
import {
  downloadReport,
  getDashboard,
  getGaps,
  getMetrics,
  loadTableroOptions,
} from './dashboardApi'
import type {
  AssessmentCounts,
  ComplianceState,
  DashboardResponse,
  DashboardStandard,
  Gap,
  GapList,
  MetricsResponse,
  TableroOptions,
} from './dashboardApi'
import { diaTexto, estadoTexto, porcentajeTexto } from './cumplimiento'
import { formatFechaHora } from '../fechas'
import './dashboard.css'

function conteosTexto(conteos: AssessmentCounts | null): string {
  if (!conteos) return 'Sin conteos'
  return `${conteos.c}C · ${conteos.p}P · ${conteos.nc}NC · ${conteos.na}NA`
}

function mensajeError(error: unknown, porDefecto: string): string {
  return error instanceof Error && error.message ? error.message : porDefecto
}

const ETIQUETAS_ACCION: Record<string, string> = {
  ABIERTA: 'Abierta',
  EN_CURSO: 'En curso',
  CERRADA: 'Cerrada',
  CANCELADA: 'Cancelada',
}

function estadoAccionTexto(estado: string | null | undefined): string {
  return estado ? ETIQUETAS_ACCION[estado] ?? estado : 'Sin acción'
}

function BarraAccesible({
  etiqueta,
  porcentaje,
  estado,
}: {
  etiqueta: string
  porcentaje: number | null
  estado: ComplianceState | null
}) {
  const texto = porcentajeTexto(porcentaje, estado)
  return (
    <li className="tablero-bar-row">
      <span className="tablero-bar-label">
        {etiqueta}: {texto}
      </span>
      {porcentaje !== null && estado !== 'SIN_ITEMS_APLICABLES' ? (
        <span
          className="tablero-bar-track"
          role="progressbar"
          aria-label={`${etiqueta}: ${texto}`}
          aria-valuemin={0}
          aria-valuemax={100}
          aria-valuenow={porcentaje}
          aria-valuetext={`${texto}, ${estadoTexto(estado)}`}
        >
          <span
            className="tablero-bar-fill"
            style={{ width: `${Math.max(0, Math.min(100, porcentaje))}%` }}
          />
        </span>
      ) : (
        <span className="tablero-bar-empty" aria-hidden="true" />
      )}
    </li>
  )
}

function TarjetaNorma({
  fila,
  puedeExportar,
  puedeEvaluar,
  onVerDesglose,
  onExportar,
  exportando,
}: {
  fila: DashboardStandard
  puedeExportar: boolean
  puedeEvaluar: boolean
  onVerDesglose: (fila: DashboardStandard) => void
  onExportar: (id: number, formato: 'pdf' | 'xlsx') => void
  exportando: 'pdf' | 'xlsx' | null
}) {
  const { standard, latestAssessmentId } = fila
  return (
    <article className="tablero-standard-card" aria-label={`Norma ${standard.code}`}>
      <div className="tablero-standard-head">
        <div>
          <p className="eyebrow">{standard.code}</p>
          <h2 className="display-sm">{standard.title}</h2>
        </div>
        <span className={`tablero-state tablero-state-${(fila.state ?? 'sin-evaluacion').toLowerCase()}`}>
          {estadoTexto(fila.state)}
        </span>
      </div>

      {latestAssessmentId === null ? (
        <p className="tablero-empty">Sin evaluaciones registradas para esta norma.</p>
      ) : (
        <>
          <p className="tablero-percentage">{porcentajeTexto(fila.percentage, fila.state)}</p>
          <p className="tablero-counts">{conteosTexto(fila.counts)}</p>
          <p className="tablero-meta">
            Última evaluación #{latestAssessmentId}
            {fila.finalizedAt ? ` · Finalizada ${formatFechaHora(fila.finalizedAt)}` : ''}
          </p>
          <div className="tablero-actions">
            <button
              type="button"
              className="button button-outline-dark button-sm"
              aria-label={`Ver desglose de ${standard.code}`}
              onClick={() => onVerDesglose(fila)}
            >
              Ver desglose
            </button>
            {puedeExportar && (
              <>
                <button
                  type="button"
                  className="button button-primary button-sm"
                  aria-label={`Descargar PDF de ${standard.code}`}
                  disabled={exportando !== null}
                  onClick={() => onExportar(latestAssessmentId, 'pdf')}
                >
                  {exportando === 'pdf' ? 'Generando PDF…' : 'Descargar PDF'}
                </button>
                <button
                  type="button"
                  className="button button-outline-red button-sm"
                  aria-label={`Descargar XLSX de ${standard.code}`}
                  disabled={exportando !== null}
                  onClick={() => onExportar(latestAssessmentId, 'xlsx')}
                >
                  {exportando === 'xlsx' ? 'Generando XLSX…' : 'Descargar XLSX'}
                </button>
              </>
            )}
          </div>
        </>
      )}

      <div className="tablero-trend">
        <h3>Tendencia</h3>
        {fila.trend.length === 0 ? (
          <p className="tablero-muted">Sin historial de evaluaciones.</p>
        ) : (
          <ul aria-label={`Tendencia de ${standard.code}`}>
            {fila.trend.map((punto) => (
              <li key={punto.assessmentId}>
                <span>{diaTexto(punto.date)}</span>
                <strong>{porcentajeTexto(punto.percentage, punto.state)}</strong>
                <span>{estadoTexto(punto.state)}</span>
              </li>
            ))}
          </ul>
        )}
      </div>

      <div className="tablero-links">
        {puedeEvaluar && latestAssessmentId !== null && (
          <Link to="/evaluaciones" aria-label="Ir al listado de evaluaciones">
            Ir al listado de evaluaciones
          </Link>
        )}
        <Link to={`/biblioteca/${standard.code}`} aria-label={`Ver ficha de ${standard.code}`}>
          Ver ficha de la norma
        </Link>
      </div>
    </article>
  )
}

function Desglose({
  metrics,
  gaps,
  onCerrar,
}: {
  metrics: MetricsResponse
  gaps: GapList
  onCerrar: () => void
}) {
  return (
    <section className="tablero-detail" aria-labelledby="tablero-desglose-title">
      <div className="tablero-detail-head">
        <div>
          <p className="eyebrow">Evaluación #{metrics.assessmentId}</p>
          <h2 id="tablero-desglose-title" className="display-sm">
            Desglose por apartado
          </h2>
          <p className="tablero-muted">
            Datos enviados por el servidor. El porcentaje y el estado no se recalculan en el navegador.
          </p>
        </div>
        <button type="button" className="button button-outline-dark button-sm" onClick={onCerrar}>
          Cerrar desglose
        </button>
      </div>

      <div className="tablero-summary" aria-label="Resumen de conteos">
        <span>{conteosTexto(metrics.counts)}</span>
        <span>Ítems: {metrics.counts.totalItems}</span>
        <span>Respondidos: {metrics.counts.answeredItems}</span>
        <span>Aplicables: {metrics.counts.applicableItems}</span>
        <span>Evaluados aplicables: {metrics.counts.evaluatedApplicableItems}</span>
      </div>

      <h3>Barras de cumplimiento por apartado</h3>
      <ul className="tablero-bars" aria-label="Barras de cumplimiento por apartado">
        {metrics.bySection.map((seccion) => (
          <BarraAccesible
            key={seccion.sectionId}
            etiqueta={seccion.sectionName}
            porcentaje={seccion.percentage}
            estado={seccion.state}
          />
        ))}
      </ul>

      <div className="table-scroll">
        <table className="tablero-table" aria-label="Métricas por apartado">
          <thead>
            <tr>
              <th scope="col">Código</th>
              <th scope="col">Apartado</th>
              <th scope="col">%</th>
              <th scope="col">Estado</th>
              <th scope="col">C</th>
              <th scope="col">P</th>
              <th scope="col">NC</th>
              <th scope="col">NA</th>
              <th scope="col">Aplicables</th>
              <th scope="col">Evaluados</th>
            </tr>
          </thead>
          <tbody>
            {metrics.bySection.map((seccion) => (
              <tr key={seccion.sectionId}>
                <td>{seccion.sectionCode}</td>
                <td>{seccion.sectionName}</td>
                <td>{porcentajeTexto(seccion.percentage, seccion.state)}</td>
                <td>{estadoTexto(seccion.state)}</td>
                <td>{seccion.c}</td>
                <td>{seccion.p}</td>
                <td>{seccion.nc}</td>
                <td>{seccion.na}</td>
                <td>{seccion.applicableItems}</td>
                <td>{seccion.evaluatedApplicableItems}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <h3>Brechas y acciones</h3>
      <p className="tablero-pending">
        Vista de solo lectura: las brechas y su acción de mejora se muestran tal como están
        registradas. La edición de acciones y evidencias se realiza en la ficha de evaluación.
      </p>
      {gaps.gaps.length === 0 ? (
        <p className="tablero-muted">No hay brechas P/NC registradas para esta evaluación.</p>
      ) : (
        <div className="table-scroll">
          <table className="tablero-table" aria-label="Brechas y acciones">
            <thead>
              <tr>
                <th scope="col">Ítem</th>
                <th scope="col">Apartado</th>
                <th scope="col">Valor</th>
                <th scope="col">Enunciado</th>
                <th scope="col">Observación</th>
                <th scope="col">Acción de mejora</th>
                <th scope="col">Responsable</th>
                <th scope="col">Fecha objetivo</th>
                <th scope="col">Estado</th>
              </tr>
            </thead>
            <tbody>
              {gaps.gaps.map((brecha) => (
                <GapRow key={brecha.itemId} brecha={brecha} />
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  )
}

function GapRow({ brecha }: { brecha: Gap }) {
  const accion = brecha.improvementAction
  return (
    <tr>
      <td>{brecha.itemCode}</td>
      <td>{brecha.sectionCode}</td>
      <td>
        <span className={`tablero-gap tablero-gap-${brecha.value.toLowerCase()}`}>{brecha.value}</span>
      </td>
      <td>{brecha.statement}</td>
      <td>{brecha.observation ?? '—'}</td>
      <td>{accion?.description ?? brecha.actionText ?? 'Pendiente de registrar'}</td>
      <td>{accion?.responsible ?? '—'}</td>
      <td>{accion?.dueDate ? diaTexto(accion.dueDate) : '—'}</td>
      <td>{estadoAccionTexto(accion?.status)}</td>
    </tr>
  )
}

export function DashboardPage() {
  const { sesion } = useAuth()
  const rol = sesion?.usuario.rol ?? 'CONSULTOR'
  const puedeExportar = rol === 'ADMINISTRADOR' || rol === 'EVALUADOR'
  const puedeEvaluar = MODULOS.some(
    (modulo) => modulo.ruta === '/evaluaciones' && modulo.roles.includes(rol),
  )

  const [options, setOptions] = useState<TableroOptions | null>(null)
  const [organizationId, setOrganizationId] = useState('')
  const [standardId, setStandardId] = useState('')
  const [dashboard, setDashboard] = useState<DashboardResponse | null>(null)
  const [loadingOptions, setLoadingOptions] = useState(true)
  const [loadingDashboard, setLoadingDashboard] = useState(false)
  const [optionsError, setOptionsError] = useState('')
  const [dashboardError, setDashboardError] = useState('')
  const [reload, setReload] = useState(0)

  const [selected, setSelected] = useState<DashboardStandard | null>(null)
  const [metrics, setMetrics] = useState<MetricsResponse | null>(null)
  const [gaps, setGaps] = useState<GapList | null>(null)
  const [loadingDetail, setLoadingDetail] = useState(false)
  const [detailError, setDetailError] = useState('')
  const [exportando, setExportando] = useState<'pdf' | 'xlsx' | null>(null)
  const [downloadNotice, setDownloadNotice] = useState('')

  useEffect(() => {
    let activo = true
    setLoadingOptions(true)
    setOptionsError('')
    void loadTableroOptions()
      .then((cargadas) => {
        if (!activo) return
        setOptions(cargadas)
        const primera = cargadas.organizations[0]
        if (primera) setOrganizationId((actual) => actual || String(primera.id))
      })
      .catch((error) => {
        if (activo) setOptionsError(mensajeError(error, 'No se pudieron cargar los filtros del tablero'))
      })
      .finally(() => {
        if (activo) setLoadingOptions(false)
      })
    return () => {
      activo = false
    }
  }, [reload])

  useEffect(() => {
    if (!organizationId) return
    let activo = true
    setLoadingDashboard(true)
    setDashboardError('')
    setSelected(null)
    setMetrics(null)
    setGaps(null)
    setDetailError('')
    void getDashboard(Number(organizationId), standardId ? Number(standardId) : undefined)
      .then((datos) => {
        if (activo) setDashboard(datos)
      })
      .catch((error) => {
        if (!activo) return
        setDashboard(null)
        setDashboardError(mensajeError(error, 'No se pudo cargar el tablero'))
      })
      .finally(() => {
        if (activo) setLoadingDashboard(false)
      })
    return () => {
      activo = false
    }
  }, [organizationId, standardId, reload])

  useEffect(() => {
    if (!selected?.latestAssessmentId) return
    let activo = true
    const assessmentId = selected.latestAssessmentId
    setMetrics(null)
    setGaps(null)
    setLoadingDetail(true)
    setDetailError('')
    void Promise.all([getMetrics(assessmentId), getGaps(assessmentId)])
      .then(([metricas, brechas]) => {
        if (!activo) return
        setMetrics(metricas)
        setGaps(brechas)
      })
      .catch((error) => {
        if (activo) setDetailError(mensajeError(error, 'No se pudo cargar el desglose de la evaluación'))
      })
      .finally(() => {
        if (activo) setLoadingDetail(false)
      })
    return () => {
      activo = false
    }
  }, [selected])

  async function exportar(assessmentId: number, formato: 'pdf' | 'xlsx') {
    setExportando(formato)
    setDownloadNotice('')
    try {
      const archivo = await downloadReport(assessmentId, formato)
      const url = URL.createObjectURL(archivo.blob)
      const enlace = document.createElement('a')
      enlace.href = url
      enlace.download = archivo.filename
      enlace.click()
      URL.revokeObjectURL(url)
      setDownloadNotice(`Descarga preparada: ${archivo.filename}`)
    } catch (error) {
      setDownloadNotice(mensajeError(error, 'No se pudo descargar el reporte'))
    } finally {
      setExportando(null)
    }
  }

  const sinOrganizaciones = !loadingOptions && !optionsError && (options?.organizations.length ?? 0) === 0

  return (
    <div className="page">
      <section className="page-head">
        <div className="page-head-inner page-head-inner--split">
          <div className="page-head-copy">
            <p className="eyebrow">M5 · M6 · RF-09 / RF-10 / RF-11 / RF-13</p>
            <h1 className="display-lg">Tablero y reportes</h1>
            <p className="lead">
              Consulta el cumplimiento por organización y norma, revisa brechas y descarga los
              reportes de la última evaluación.
            </p>
          </div>
          <span className="page-head-icon" aria-hidden="true">
            <DashboardIcon />
          </span>
        </div>
      </section>

      <section className="content-band">
        <p className="tablero-demo" role="note">
          DEMO: el contenido de lista de verificación es sintético y limitado. Los datos de
          métricas provienen del servidor; este tablero no certifica cumplimiento académico.
          Las evaluaciones finalizadas muestran su resultado congelado; el historial y la comparación
          están en el módulo Historial. Acciones y evidencias siguen en modo lectura.
        </p>

        {loadingOptions && <p role="status">Cargando filtros del tablero…</p>}
        {optionsError && <p role="alert">{optionsError}</p>}

        {sinOrganizaciones && (
          <p className="tablero-empty">No hay organizaciones activas para consultar el tablero.</p>
        )}

        {options && options.organizations.length > 0 && (
          <div className="tablero-filters">
            <div className="field">
              <label className="field-label" htmlFor="tablero-organization">
                Organización
              </label>
              <select
                id="tablero-organization"
                value={organizationId}
                onChange={(evento) => setOrganizationId(evento.target.value)}
              >
                {options.organizations.map((organizacion) => (
                  <option key={organizacion.id} value={organizacion.id}>
                    {organizacion.name}
                  </option>
                ))}
              </select>
            </div>
            <div className="field">
              <label className="field-label" htmlFor="tablero-standard">
                Norma
              </label>
              <select
                id="tablero-standard"
                value={standardId}
                onChange={(evento) => setStandardId(evento.target.value)}
              >
                <option value="">Todas las normas activas</option>
                {options.standards.map((norma) => (
                  <option key={norma.id} value={norma.id}>
                    {norma.code} · {norma.title}
                  </option>
                ))}
              </select>
            </div>
            <button
              type="button"
              className="button button-outline-dark button-sm"
              onClick={() => setReload((valor) => valor + 1)}
            >
              Actualizar tablero
            </button>
          </div>
        )}

        {downloadNotice && <p role="status">{downloadNotice}</p>}
        {loadingDashboard && <p role="status">Cargando tablero…</p>}
        {dashboardError && <p role="alert">{dashboardError}</p>}

        {dashboard && !loadingDashboard && (
          <>
            <p className="tablero-generated">
              Datos generados por el servidor: {formatFechaHora(dashboard.generatedAt)} (hora de Ecuador)
            </p>
            {dashboard.standards.length === 0 ? (
              <p className="tablero-empty">No hay normas activas para esta organización.</p>
            ) : (
              <div className="tablero-grid">
                {dashboard.standards.map((fila) => (
                  <TarjetaNorma
                    key={fila.standard.id}
                    fila={fila}
                    puedeExportar={puedeExportar}
                    puedeEvaluar={puedeEvaluar}
                    onVerDesglose={setSelected}
                    onExportar={(id, formato) => void exportar(id, formato)}
                    exportando={exportando}
                  />
                ))}
              </div>
            )}
          </>
        )}

        {selected && loadingDetail && <p role="status">Cargando desglose de la evaluación…</p>}
        {selected && detailError && <p role="alert">{detailError}</p>}
        {selected && metrics && gaps && !loadingDetail && (
          <Desglose metrics={metrics} gaps={gaps} onCerrar={() => setSelected(null)} />
        )}

        <div className="tablero-footnote">
          <p>
            Exportaciones disponibles solo para ADMINISTRADOR y EVALUADOR. El reporte se descarga
            con la sesión autenticada actual y conserva el reintento de renovación del cliente API.
          </p>
          <p>
            El detalle de acciones y evidencias persistidas se muestra en modo lectura mientras
            Sebastian integra su edición.
          </p>
        </div>
      </section>
    </div>
  )
}
