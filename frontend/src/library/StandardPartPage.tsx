import { useEffect, useId, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { useAuth } from '../auth/useAuth'
import { formatFechaHora } from '../fechas'
import { NoEncontradaPage } from '../pages/NoEncontradaPage'
import { AccessBadge } from './AccessBadge'
import {
  accessTypeHints,
  accessTypeLabels,
  documentTypeLabels,
  etiqueta,
  relationTypeLabels,
  sourceStatusLabels,
} from './catalogLabels'
import { PublicApiError, publicGet, type StandardDetail, type StandardPage } from './libraryApi'

type Estado = { state: 'loading' } | { state: 'error' } | { state: 'not-found' } | { state: 'ready'; data: StandardDetail }

/** El enlace oficial solo se muestra si es una URL http(s) absoluta. */
function urlSegura(valor: string | null | undefined): string | null {
  if (!valor) return null
  try {
    const url = new URL(valor)
    return url.protocol === 'http:' || url.protocol === 'https:' ? url.href : null
  } catch {
    return null
  }
}

/** La ruta acepta el id (enlaces de la biblioteca) o el código de la parte, p. ej. 29110-5-1-2. */
async function cargarFicha(codigo: string, signal: AbortSignal): Promise<StandardDetail | null> {
  let id = /^\d{1,18}$/.test(codigo) ? codigo : null
  if (!id) {
    const params = new URLSearchParams({ q: codigo, size: '100' })
    const pagina = await publicGet<StandardPage>(`/standards?${params}`, signal)
    const encontrada = pagina.content.find((norma) => norma.code === codigo)
    if (!encontrada) return null
    id = String(encontrada.id)
  }
  try {
    return await publicGet<StandardDetail>(`/standards/${id}`, signal)
  } catch (error) {
    if (error instanceof PublicApiError && (error.status === 404 || error.status === 400)) return null
    throw error
  }
}

function Seccion({ titulo, texto }: { titulo: string; texto?: string | null }) {
  const id = useId()
  return (
    <section className="library-detail-card" aria-labelledby={id}>
      <h2 id={id}>{titulo}</h2>
      <p>{texto?.trim() ? texto : 'Sin información registrada.'}</p>
    </section>
  )
}

function AccesoOficial({ norma }: { norma: StandardDetail }) {
  const enlace = urlSegura(norma.officialUrl)
  const verificada = formatFechaHora(norma.sourceVerifiedAt)
  return (
    <section className="library-detail-card" aria-labelledby="acceso-oficial">
      <h2 id="acceso-oficial">Acceso oficial</h2>
      <dl className="meta-list">
        <div>
          <dt>Tipo de acceso</dt>
          <dd>{etiqueta(accessTypeLabels, norma.accessType)}</dd>
        </div>
        <div>
          <dt>Estado de la fuente</dt>
          <dd>{etiqueta(sourceStatusLabels, norma.sourceStatus)}</dd>
        </div>
        {verificada && (
          <div>
            <dt>Verificada el</dt>
            <dd>{verificada}</dd>
          </div>
        )}
      </dl>
      {accessTypeHints[norma.accessType] && <p>{accessTypeHints[norma.accessType]}</p>}
      {enlace ? (
        <a className="button button-primary" href={enlace} target="_blank" rel="noopener noreferrer">
          Abrir sitio oficial
        </a>
      ) : (
        <p>Enlace oficial no disponible.</p>
      )}
    </section>
  )
}

function NormasRelacionadas({ norma }: { norma: StandardDetail }) {
  const relacionadas = norma.relatedStandards ?? []
  return (
    <section className="library-detail-card" aria-labelledby="normas-relacionadas">
      <h2 id="normas-relacionadas">Normas relacionadas</h2>
      {relacionadas.length === 0 ? (
        <p>Sin normas relacionadas.</p>
      ) : (
        <ul className="related-chip-list">
          {relacionadas.map((relacion, index) => {
            const tooltipId = `norma-relacionada-${relacion.id}-${index}`
            return (
              <li className="related-chip-item" key={`${relacion.id}-${relacion.relationType}`}>
                <Link
                  className="related-chip"
                  to={`/biblioteca/${relacion.id}`}
                  aria-label={`${relacion.code}: ${relacion.title}`}
                  aria-describedby={tooltipId}
                >
                  <span className="related-chip-type">
                    {etiqueta(relationTypeLabels, relacion.relationType)}
                  </span>
                  <span className="related-chip-code">{relacion.code}</span>
                </Link>
                <span className="related-chip-tooltip" id={tooltipId} role="tooltip">
                  <strong>{relacion.title}</strong>
                  {relacion.description && <span>{relacion.description}</span>}
                </span>
              </li>
            )
          })}
        </ul>
      )}
    </section>
  )
}

export function StandardPartPage() {
  const { codigo = '' } = useParams()
  const { sesion } = useAuth()
  const [retry, setRetry] = useState(0)
  const clave = `${codigo}#${retry}`
  const [resultado, setResultado] = useState<{ clave: string; estado: Estado } | null>(null)

  useEffect(() => {
    const controller = new AbortController()
    let actual = true
    cargarFicha(codigo, controller.signal)
      .then((data) => {
        if (actual) setResultado({ clave, estado: data ? { state: 'ready', data } : { state: 'not-found' } })
      })
      .catch(() => {
        if (actual) setResultado({ clave, estado: { state: 'error' } })
      })
    return () => {
      actual = false
      controller.abort()
    }
  }, [codigo, clave])

  const estado: Estado = resultado?.clave === clave ? resultado.estado : { state: 'loading' }

  if (estado.state === 'loading') return <div className="content-band" role="status">Cargando ficha...</div>
  if (estado.state === 'not-found') return <NoEncontradaPage />
  if (estado.state === 'error') {
    return (
      <div className="content-band">
        <p role="alert">No se pudo cargar la ficha de la norma.</p>
        <button className="button button-outline-dark button-sm" onClick={() => setRetry((n) => n + 1)}>
          Reintentar
        </button>
      </div>
    )
  }

  const norma = estado.data
  return (
    <div className="page">
      <section className="page-head library-detail-head">
        <div className="page-head-inner">
          <nav className="breadcrumb" aria-label="Ruta de navegación">
            <Link to="/biblioteca">Biblioteca</Link>
            <span aria-hidden="true">/</span>
            <span>{norma.family?.name}</span>
          </nav>
          <span className="library-code library-code-lg">{norma.code}</span>
          <p className="eyebrow">{etiqueta(documentTypeLabels, norma.documentType)}</p>
          <h1 className="display-lg">{norma.title}</h1>
          <div className="tag-row">
            <span className="badge-chip">Edición {norma.edition}</span>
            <AccessBadge accessType={norma.accessType} />
          </div>
        </div>
      </section>
      <section className="content-band">
        <div className="library-detail-layout">
          <article className="library-detail-main">
            {sesion?.usuario.rol === 'EVALUADOR' && (
              <section className="library-detail-card" aria-label="Evaluar esta norma">
                <h2>¿Listo para evaluar?</h2>
                <p>Inicia una evaluación para la organización predeterminada y responde el primer ítem.</p>
                <Link className="button button-primary" to={`/evaluaciones?standardId=${norma.id}&iniciar=1`}>
                  Iniciar evaluación
                </Link>
              </section>
            )}
            <Seccion titulo="Propósito" texto={norma.purpose} />
            <Seccion titulo="Audiencia y perfiles" texto={norma.audience} />
            <Seccion titulo="Introducción" texto={norma.introduction} />
            <Seccion titulo="Contenido principal" texto={norma.contentSummary} />
            <Seccion titulo="Fuente citada" texto={norma.sourceCitation} />
            <div className="library-detail-note">
              <p>Esta ficha resume la norma con fines académicos y no reproduce su texto. El documento completo está en el sitio oficial.</p>
              <Link to="/biblioteca" className="button button-outline-dark button-sm">
                Volver a la biblioteca
              </Link>
            </div>
          </article>
          <aside className="library-detail-aside">
            <AccesoOficial norma={norma} />
            <NormasRelacionadas norma={norma} />
          </aside>
        </div>
      </section>
    </div>
  )
}
