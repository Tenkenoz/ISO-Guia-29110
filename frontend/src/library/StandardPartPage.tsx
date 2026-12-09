import { Link, useParams } from 'react-router-dom'
import { NoEncontradaPage } from '../pages/NoEncontradaPage'
import {
  PARTES_BIBLIOTECA,
  etiquetaAcceso,
  obtenerGrupo,
  obtenerParte,
} from './catalogo'

export function StandardPartPage() {
  const { codigo = '' } = useParams()
  const parte = obtenerParte(codigo)

  if (!parte) {
    return <NoEncontradaPage />
  }

  const grupo = obtenerGrupo(parte.grupo)
  const indice = PARTES_BIBLIOTECA.findIndex((item) => item.codigo === parte.codigo)
  const anterior = indice > 0 ? PARTES_BIBLIOTECA[indice - 1] : undefined
  const siguiente =
    indice >= 0 && indice < PARTES_BIBLIOTECA.length - 1
      ? PARTES_BIBLIOTECA[indice + 1]
      : undefined

  return (
    <div className="page">
      <section className="page-head library-detail-head">
        <div className="page-head-inner">
          <nav className="breadcrumb" aria-label="Ruta de navegación">
            <Link to="/biblioteca">Biblioteca</Link>
            <span aria-hidden="true">/</span>
            <span>{grupo.nombre}</span>
          </nav>

          <span className="library-code library-code-lg">{parte.codigo}</span>
          <p className="eyebrow">{grupo.nombre}</p>
          <h1 className="display-lg">{parte.titulo}</h1>
          <p className="lead">{parte.resumen}</p>

          <div className="tag-row">
            <span className="badge-chip">Edición {parte.edicion}</span>
            <span className={`access-pill access-${parte.acceso.toLowerCase()}`}>
              {etiquetaAcceso(parte.acceso)}
            </span>
            <span className="badge-chip">{grupo.nombre}</span>
          </div>
        </div>
      </section>

      <section className="content-band">
        <div className="library-detail-layout">
          <article className="library-detail-main">
            <div className="library-detail-card">
              <p className="eyebrow">Resumen</p>
              <h2 className="display-sm">Qué encontrarás</h2>
              <p>{parte.resumen}</p>
              <div className="keyword-list" aria-label="Palabras clave">
                {parte.palabrasClave.map((palabra) => (
                  <span className="badge-chip" key={palabra}>
                    {palabra}
                  </span>
                ))}
              </div>
            </div>

            <div className="library-detail-note">
              <p className="eyebrow">Ficha documental</p>
              <h2 className="display-sm">Parte del índice de la familia</h2>
              <p>
                Esta entrada pertenece al catálogo navegable de ISO/IEC 29110. La ficha
                ampliada con contenido, evidencias y materiales de apoyo se integrará en las
                siguientes etapas del módulo.
              </p>
              <Link to="/biblioteca" className="button button-outline-dark button-sm">
                Volver a la biblioteca
              </Link>
            </div>
          </article>

          <aside className="library-detail-aside">
            <div className="library-detail-card">
              <p className="eyebrow">Datos de la parte</p>
              <dl className="meta-list">
                <div>
                  <dt>Código</dt>
                  <dd>{parte.codigo}</dd>
                </div>
                <div>
                  <dt>Grupo</dt>
                  <dd>{grupo.nombre}</dd>
                </div>
                <div>
                  <dt>Edición</dt>
                  <dd>{parte.edicion}</dd>
                </div>
                <div>
                  <dt>Acceso</dt>
                  <dd>{etiquetaAcceso(parte.acceso)}</dd>
                </div>
              </dl>
            </div>

            <div className="library-detail-card">
              <p className="eyebrow">Fuente oficial</p>
              <p className="library-source-note">
                El documento se consulta en el sitio oficial de ISO. Se abrirá en una nueva
                pestaña.
              </p>
              <a
                className="button button-primary button-sm"
                href={parte.urlOficial}
                target="_blank"
                rel="noreferrer"
              >
                Abrir en ISO <span aria-hidden="true">↗</span>
              </a>
            </div>

            <nav className="part-nav" aria-label="Navegación entre partes">
              {anterior && (
                <Link className="part-nav-link" to={`/biblioteca/${anterior.codigo}`}>
                  <span>← Anterior</span>
                  <strong>{anterior.codigo}</strong>
                  <small>{anterior.titulo}</small>
                </Link>
              )}
              {siguiente && (
                <Link
                  className="part-nav-link part-nav-link--next"
                  to={`/biblioteca/${siguiente.codigo}`}
                >
                  <span>Siguiente →</span>
                  <strong>{siguiente.codigo}</strong>
                  <small>{siguiente.titulo}</small>
                </Link>
              )}
            </nav>
          </aside>
        </div>
      </section>
    </div>
  )
}
