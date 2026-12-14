import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { useAuth } from '../auth/useAuth'
import { HistoryIcon } from '../components/FieldIcons'
import { reopenAssessment } from '../assessments/assessmentsApi'
import type { AssessmentStatus } from '../assessments/assessmentsApi'
import { loadTableroOptions } from '../dashboard/dashboardApi'
import type { TableroOptions } from '../dashboard/dashboardApi'
import { estadoTexto, porcentajeTexto } from '../dashboard/cumplimiento'
import { formatFechaHora } from '../fechas'
import { compareAssessments, listHistory } from './historyApi'
import type { Comparison, HistoryEntry, HistoryFilters, HistoryResults, Trend } from './historyApi'
import '../dashboard/dashboard.css'
import './history.css'

const ETIQUETAS_TENDENCIA: Record<Trend, string> = {
  MEJORA: 'Mejora',
  RETROCESO: 'Retroceso',
  SIN_CAMBIO: 'Sin cambio',
}

function mensajeError(error: unknown, porDefecto: string): string {
  return error instanceof Error && error.message ? error.message : porDefecto
}

function fecha(instante: string | null): string {
  return formatFechaHora(instante) ?? '—'
}

function registroTexto(entrada: HistoryEntry): string {
  return entrada.status === 'FINALIZADA' ? 'Finalizada' : 'En curso'
}

function seleccionTexto(seleccion: HistoryEntry[]): string {
  if (seleccion.length === 2) return `Seleccionadas: #${seleccion[0].id} y #${seleccion[1].id}.`
  if (seleccion.length === 1)
    return `Seleccionada: #${seleccion[0].id}. Marca otra de la misma organización y norma; puede estar en otra página.`
  return 'Marca dos evaluaciones de la misma organización y norma para compararlas.'
}

function diferenciaTexto(diferencia: number | null): string {
  if (diferencia === null) return 'No aplica (sin ítems aplicables)'
  const redondeada = Math.round(diferencia * 10) / 10
  const signo = redondeada > 0 ? '+' : ''
  return `${signo}${redondeada.toFixed(1)} puntos porcentuales`
}

function Reaperturas({ entrada }: { entrada: HistoryEntry }) {
  if (entrada.reopenings.length === 0) return null
  const veces = entrada.reopenings.length
  return (
    <details>
      <summary>
        Reabierta {veces} {veces === 1 ? 'vez' : 'veces'}
      </summary>
      <ul>
        {entrada.reopenings.map((reapertura) => (
          <li key={`${reapertura.reopenedAt}-${reapertura.reopenedById}`}>
            {fecha(reapertura.reopenedAt)} · {reapertura.reopenedByName} · Motivo: {reapertura.reason}.
            Resultado anterior: {porcentajeTexto(reapertura.previousPercentage, reapertura.previousState)}
            {' '}({estadoTexto(reapertura.previousState)}), finalizada {fecha(reapertura.previousFinalizedAt)}.
          </li>
        ))}
      </ul>
    </details>
  )
}

function PanelComparacion({ comparacion, onCerrar }: { comparacion: Comparison; onCerrar: () => void }) {
  const { base, target } = comparacion
  const incluyeEnCurso = base.status === 'EN_PROGRESO' || target.status === 'EN_PROGRESO'
  return (
    <section className="tablero-detail" aria-labelledby="historial-comparacion-titulo">
      <div className="tablero-detail-head">
        <div>
          <p className="eyebrow">
            {base.organization.name} · {base.standard.code}
          </p>
          <h2 id="historial-comparacion-titulo" className="display-sm">
            Comparación de evaluaciones
          </h2>
        </div>
        <button type="button" className="button button-outline-dark button-sm" onClick={onCerrar}>
          Cerrar comparación
        </button>
      </div>
      <div className="table-scroll">
        <table className="tablero-table" aria-label="Comparación de evaluaciones">
          <thead>
            <tr>
              <th scope="col">Dato</th>
              <th scope="col">Anterior (#{base.id})</th>
              <th scope="col">Posterior (#{target.id})</th>
            </tr>
          </thead>
          <tbody>
            <tr>
              <th scope="row">Inicio</th>
              <td>{fecha(base.startedAt)}</td>
              <td>{fecha(target.startedAt)}</td>
            </tr>
            <tr>
              <th scope="row">Registro</th>
              <td>{registroTexto(base)}</td>
              <td>{registroTexto(target)}</td>
            </tr>
            <tr>
              <th scope="row">Cumplimiento</th>
              <td>{porcentajeTexto(base.percentage, base.state)}</td>
              <td>{porcentajeTexto(target.percentage, target.state)}</td>
            </tr>
            <tr>
              <th scope="row">Estado</th>
              <td>{estadoTexto(base.state)}</td>
              <td>{estadoTexto(target.state)}</td>
            </tr>
            <tr>
              <th scope="row">Responsable</th>
              <td>{base.evaluatorName}</td>
              <td>{target.evaluatorName}</td>
            </tr>
          </tbody>
        </table>
      </div>
      <p className="historial-diferencia">
        Diferencia: {diferenciaTexto(comparacion.percentageDifference)}
        {comparacion.trend && ` · ${ETIQUETAS_TENDENCIA[comparacion.trend]}`}
      </p>
      <p>
        {comparacion.stateChanged
          ? `El estado cambió de «${estadoTexto(base.state)}» a «${estadoTexto(target.state)}».`
          : `El estado se mantiene en «${estadoTexto(target.state)}».`}
      </p>
      {incluyeEnCurso && (
        <p className="tablero-muted" role="note">
          Incluye una evaluación en curso: su resultado se calcula con el checklist actual y puede cambiar
          hasta que se finalice.
        </p>
      )}
    </section>
  )
}

export function HistoryPage() {
  const { sesion } = useAuth()
  const rol = sesion?.usuario.rol ?? 'CONSULTOR'
  // El evaluador solo recibe sus evaluaciones, así que puede reabrir cualquiera de la lista.
  const puedeReabrir = rol === 'ADMINISTRADOR' || rol === 'EVALUADOR'

  const [opciones, setOpciones] = useState<TableroOptions | null>(null)
  const [organizationId, setOrganizationId] = useState('')
  const [standardId, setStandardId] = useState('')
  const [estado, setEstado] = useState<'' | AssessmentStatus>('')
  const [desde, setDesde] = useState('')
  const [hasta, setHasta] = useState('')
  const [filtros, setFiltros] = useState<HistoryFilters>({})
  const [pagina, setPagina] = useState(0)
  const [resultados, setResultados] = useState<HistoryResults | null>(null)
  const [cargando, setCargando] = useState(true)
  const [error, setError] = useState('')
  const [aviso, setAviso] = useState('')
  // Se guardan las entradas completas para poder comparar evaluaciones de páginas distintas.
  const [seleccion, setSeleccion] = useState<HistoryEntry[]>([])
  const [comparacion, setComparacion] = useState<Comparison | null>(null)
  const [comparando, setComparando] = useState(false)
  const [reabriendo, setReabriendo] = useState<HistoryEntry | null>(null)
  const [motivo, setMotivo] = useState('')
  const [ocupado, setOcupado] = useState(false)
  const [recarga, setRecarga] = useState(0)

  useEffect(() => {
    let vigente = true
    loadTableroOptions()
      .then((resultado) => {
        if (vigente) setOpciones(resultado)
      })
      .catch((e: unknown) => {
        if (vigente) setError(mensajeError(e, 'No se pudieron cargar los filtros'))
      })
    return () => {
      vigente = false
    }
  }, [])

  // Cada cambio de filtros, página o `recarga` vuelve a pedir el historial; `cargando` se activa en el evento.
  useEffect(() => {
    let vigente = true
    listHistory(filtros, pagina)
      .then((resultado) => {
        if (!vigente) return
        // Si la página quedó fuera de rango (p. ej., tras reabrir con un filtro de registro), se pasa a la última.
        if (resultado.content.length === 0 && resultado.totalPages > 0 && pagina >= resultado.totalPages) {
          setPagina(resultado.totalPages - 1)
          return
        }
        setResultados(resultado)
        setCargando(false)
      })
      .catch((e: unknown) => {
        if (!vigente) return
        setResultados(null)
        setError(mensajeError(e, 'No se pudo cargar el historial'))
        setCargando(false)
      })
    return () => {
      vigente = false
    }
  }, [filtros, pagina, recarga])

  const entradas = resultados?.content ?? []
  const totalPaginas = resultados?.totalPages ?? 0
  const primera = resultados ? resultados.page * resultados.size + 1 : 0
  const ultima = primera + entradas.length - 1

  function irAPagina(nueva: number) {
    if (cargando || nueva < 0 || nueva >= totalPaginas || nueva === pagina) return
    setError('')
    setCargando(true)
    setPagina(nueva)
  }

  function aplicarFiltros(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault()
    setAviso('')
    setError('')
    setCargando(true)
    setSeleccion([])
    setComparacion(null)
    setPagina(0)
    setFiltros({
      organizationId: organizationId ? Number(organizationId) : undefined,
      standardId: standardId ? Number(standardId) : undefined,
      status: estado || undefined,
      from: desde || undefined,
      to: hasta || undefined,
    })
  }

  function alternarSeleccion(entrada: HistoryEntry) {
    setComparacion(null)
    setSeleccion((actual) => {
      if (actual.some((elegida) => elegida.id === entrada.id))
        return actual.filter((elegida) => elegida.id !== entrada.id)
      // Se conservan las dos últimas marcadas.
      return [...actual, entrada].slice(-2)
    })
  }

  async function comparar() {
    if (seleccion.length !== 2) return
    // La más antigua es la base.
    const elegidas = [...seleccion].sort((a, b) => a.startedAt.localeCompare(b.startedAt) || a.id - b.id)
    setComparando(true)
    setError('')
    try {
      setComparacion(await compareAssessments(elegidas[0].id, elegidas[1].id))
    } catch (e) {
      setComparacion(null)
      setError(mensajeError(e, 'No se pudo comparar las evaluaciones'))
    } finally {
      setComparando(false)
    }
  }

  async function confirmarReapertura(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault()
    if (!reabriendo || !motivo.trim()) return
    setOcupado(true)
    setError('')
    try {
      await reopenAssessment(reabriendo.id, motivo.trim())
      setAviso(
        `Evaluación #${reabriendo.id} reabierta. Su resultado anterior quedó registrado; ya puede corregirse en Listas de verificación.`,
      )
      setReabriendo(null)
      setMotivo('')
      setComparacion(null)
      setSeleccion([])
      setCargando(true)
      setRecarga((n) => n + 1)
    } catch (e) {
      setError(mensajeError(e, 'No se pudo reabrir la evaluación'))
    } finally {
      setOcupado(false)
    }
  }

  return (
    <div className="page">
      <section className="page-head">
        <div className="page-head-inner page-head-inner--split">
          <div className="page-head-copy">
            <p className="eyebrow">M5 · RF-14</p>
            <h1 className="display-lg">Historial de evaluaciones</h1>
            <p className="lead">
              Consulta las evaluaciones por organización, norma y fecha de inicio, y compara dos de la misma organización
              y norma. Las finalizadas conservan el resultado con el que se cerraron; las que siguen en curso se
              calculan con el checklist actual.
            </p>
          </div>
          <span className="page-head-icon" aria-hidden="true">
            <HistoryIcon />
          </span>
        </div>
      </section>

      <section className="content-band">
        {error && <p role="alert">{error}</p>}
        {aviso && <p role="status">{aviso}</p>}

        <form className="tablero-filters historial-filtros" onSubmit={aplicarFiltros} aria-label="Filtros del historial">
          <div className="field">
            <label className="field-label" htmlFor="historial-organizacion">
              Organización
            </label>
            <select
              id="historial-organizacion"
              value={organizationId}
              onChange={(e) => setOrganizationId(e.target.value)}
            >
              <option value="">Todas</option>
              {opciones?.organizations.map((organizacion) => (
                <option key={organizacion.id} value={organizacion.id}>
                  {organizacion.name}
                </option>
              ))}
            </select>
          </div>
          <div className="field">
            <label className="field-label" htmlFor="historial-norma">
              Norma
            </label>
            <select id="historial-norma" value={standardId} onChange={(e) => setStandardId(e.target.value)}>
              <option value="">Todas</option>
              {opciones?.standards.map((norma) => (
                <option key={norma.id} value={norma.id}>
                  {norma.code} · {norma.title}
                </option>
              ))}
            </select>
          </div>
          <div className="field">
            <label className="field-label" htmlFor="historial-estado">
              Registro
            </label>
            <select
              id="historial-estado"
              value={estado}
              onChange={(e) => setEstado(e.target.value as '' | AssessmentStatus)}
            >
              <option value="">Todas</option>
              <option value="EN_PROGRESO">En curso</option>
              <option value="FINALIZADA">Finalizadas</option>
            </select>
          </div>
          <div className="field">
            <label className="field-label" htmlFor="historial-desde">
              Inicio desde
            </label>
            <input id="historial-desde" type="date" value={desde} max={hasta || undefined} onChange={(e) => setDesde(e.target.value)} />
          </div>
          <div className="field">
            <label className="field-label" htmlFor="historial-hasta">
              Inicio hasta
            </label>
            <input id="historial-hasta" type="date" value={hasta} min={desde || undefined} onChange={(e) => setHasta(e.target.value)} />
          </div>
          <button type="submit" className="button button-primary button-sm" disabled={cargando}>
            Aplicar filtros
          </button>
        </form>
        <p className="tablero-muted">
          Las fechas se muestran en hora de Ecuador. «Inicio desde» e «Inicio hasta» filtran por el día en que
          empezó cada evaluación.
        </p>

        {cargando && <p role="status">Cargando historial…</p>}
        {!cargando && !error && entradas.length === 0 && (
          <p className="tablero-empty">No hay evaluaciones que coincidan con los filtros.</p>
        )}
        {/* Mientras carga otra página se mantiene la tabla anterior para no perder el foco de la paginación. */}
        {entradas.length > 0 && (
          <>
            <div className="tablero-actions">
              <button
                type="button"
                className="button button-primary button-sm"
                disabled={seleccion.length !== 2 || comparando}
                onClick={() => void comparar()}
              >
                Comparar seleccionadas
              </button>
              <span className="tablero-muted">{seleccionTexto(seleccion)}</span>
            </div>
            <div className="table-scroll">
              <table className="tablero-table" aria-label="Historial de evaluaciones">
                <thead>
                  <tr>
                    <th scope="col">Comparar</th>
                    <th scope="col">Evaluación</th>
                    <th scope="col">Responsable</th>
                    <th scope="col">Inicio</th>
                    <th scope="col">Cierre</th>
                    <th scope="col">Registro</th>
                    <th scope="col">Cumplimiento</th>
                    {puedeReabrir && <th scope="col">Acciones</th>}
                  </tr>
                </thead>
                <tbody>
                  {entradas.map((entrada) => (
                    <tr key={entrada.id}>
                      <td>
                        <input
                          type="checkbox"
                          aria-label={`Comparar evaluación #${entrada.id}`}
                          checked={seleccion.some((elegida) => elegida.id === entrada.id)}
                          onChange={() => alternarSeleccion(entrada)}
                        />
                      </td>
                      <td>
                        <strong>#{entrada.id}</strong> · {entrada.organization.name}
                        <br />
                        <span className="tablero-muted">
                          {entrada.standard.code} · {entrada.standard.title}
                        </span>
                      </td>
                      <td>{entrada.evaluatorName}</td>
                      <td>{fecha(entrada.startedAt)}</td>
                      <td>{fecha(entrada.finalizedAt)}</td>
                      <td>
                        {registroTexto(entrada)}
                        {entrada.status === 'FINALIZADA' && !entrada.frozen && (
                          <span className="tablero-muted"> (sin resultado guardado; calculado ahora)</span>
                        )}
                        <Reaperturas entrada={entrada} />
                      </td>
                      <td>
                        {porcentajeTexto(entrada.percentage, entrada.state)}
                        <br />
                        <span className="tablero-muted">{estadoTexto(entrada.state)}</span>
                      </td>
                      {puedeReabrir && (
                        <td>
                          {entrada.status === 'FINALIZADA' && (
                            <button
                              type="button"
                              className="button button-outline-dark button-sm"
                              disabled={ocupado}
                              aria-label={`Reabrir evaluación #${entrada.id}`}
                              onClick={() => {
                                setAviso('')
                                setMotivo('')
                                setReabriendo(entrada)
                              }}
                            >
                              Reabrir
                            </button>
                          )}
                        </td>
                      )}
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <nav aria-label="Paginación del historial" className="pagination">
              <button
                type="button"
                className="button button-outline-dark button-sm"
                aria-disabled={cargando || pagina <= 0}
                onClick={() => irAPagina(pagina - 1)}
              >
                Anterior
              </button>
              <span className="pagination-info">
                Mostrando {primera}–{ultima} de {resultados?.totalElements ?? 0} · Página {(resultados?.page ?? 0) + 1} de{' '}
                {Math.max(totalPaginas, 1)}
              </span>
              <button
                type="button"
                className="button button-outline-dark button-sm"
                aria-disabled={cargando || pagina >= totalPaginas - 1}
                onClick={() => irAPagina(pagina + 1)}
              >
                Siguiente
              </button>
            </nav>
          </>
        )}

        {reabriendo && (
          <form
            className="library-detail-card historial-reapertura"
            onSubmit={(e) => void confirmarReapertura(e)}
            aria-labelledby="historial-reabrir-titulo"
          >
            <h2 id="historial-reabrir-titulo" className="display-sm">
              Reabrir evaluación #{reabriendo.id}
            </h2>
            <p>
              El resultado actual ({porcentajeTexto(reabriendo.percentage, reabriendo.state)},{' '}
              {estadoTexto(reabriendo.state)}) se guarda en el historial junto con el motivo, la fecha y quién
              reabre. La evaluación vuelve a estar en curso hasta que se finalice de nuevo.
            </p>
            <div className="field">
              <label className="field-label" htmlFor="historial-motivo">
                Motivo de la reapertura
              </label>
              <textarea
                id="historial-motivo"
                required
                maxLength={500}
                value={motivo}
                onChange={(e) => setMotivo(e.target.value)}
              />
            </div>
            <div className="tablero-actions">
              <button type="submit" className="button button-primary button-sm" disabled={ocupado || !motivo.trim()}>
                Confirmar reapertura
              </button>
              <button
                type="button"
                className="button button-outline-dark button-sm"
                disabled={ocupado}
                onClick={() => setReabriendo(null)}
              >
                Cancelar
              </button>
            </div>
          </form>
        )}

        {comparacion && <PanelComparacion comparacion={comparacion} onCerrar={() => setComparacion(null)} />}
      </section>
    </div>
  )
}
