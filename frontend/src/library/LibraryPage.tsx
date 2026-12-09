import { useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import isoLogo from '../assets/iso-logo.svg'
import { SearchIcon } from '../components/FieldIcons'
import { Speechmark } from '../components/Speechmark'
import {
  GRUPOS_BIBLIOTECA,
  PARTES_BIBLIOTECA,
  buscarPartes,
  etiquetaAcceso,
} from './catalogo'

function contarPartes(cantidad: number): string {
  return `${cantidad} ${cantidad === 1 ? 'parte' : 'partes'}`
}

export function LibraryPage() {
  const [consulta, setConsulta] = useState('')
  const termino = consulta.trim()
  const resultados = useMemo(() => buscarPartes(consulta), [consulta])
  const hayBusqueda = termino.length > 0

  const gruposConResultados = GRUPOS_BIBLIOTECA.map((grupo) => ({
    grupo,
    partes: resultados.filter((parte) => parte.grupo === grupo.id),
  })).filter(({ partes }) => partes.length > 0)

  return (
    <div className="page">
      <section className="page-head library-head">
        <div className="page-head-inner library-head-inner">
          <div className="library-head-copy">
            <p className="eyebrow">M1 · Biblioteca y guía</p>
            <h1 className="display-lg">Biblioteca</h1>
            <p className="lead">
              Explora la familia ISO/IEC 29110 como un libro navegable. Consulta el índice
              general, recorre sus grupos y encuentra cada parte por código, título o
              palabra clave.
            </p>
            <div className="tag-row">
              <span className="badge-chip">{contarPartes(PARTES_BIBLIOTECA.length)}</span>
              <span className="badge-chip">{GRUPOS_BIBLIOTECA.length} grupos</span>
              <span className="badge-chip">Buscador por palabra clave</span>
              <span className="badge-chip">Mapa de la familia</span>
            </div>
          </div>
          <div className="library-head-logo">
            <img src={isoLogo} alt="Logo ISO" />
          </div>
        </div>
      </section>

      <section className="content-band library-toolbar-band" aria-label="Buscador de la biblioteca">
        <div className="library-toolbar">
          <form
            className="library-search"
            role="search"
            aria-label="Buscador de partes"
            onSubmit={(evento) => evento.preventDefault()}
          >
            <div className="field">
              <label className="field-label" htmlFor="library-search">
                Buscar en la biblioteca
              </label>
              <span className="field-control">
                <SearchIcon className="field-icon" />
                <input
                  id="library-search"
                  name="q"
                  type="search"
                  value={consulta}
                  maxLength={120}
                  autoComplete="off"
                  aria-controls="mapa-familia catalogo"
                  placeholder="Código, título o palabra clave"
                  onChange={(evento) => setConsulta(evento.target.value)}
                />
              </span>
            </div>
            {hayBusqueda && (
              <button
                type="button"
                className="button button-outline-dark button-sm"
                onClick={() => setConsulta('')}
              >
                Limpiar
              </button>
            )}
          </form>

          <div className="library-toolbar-meta">
            {resultados.length > 0 && (
              <a className="library-map-link" href="#mapa-familia">
                Ver mapa de la familia
              </a>
            )}
            <p className="library-count" role="status" aria-live="polite">
              {hayBusqueda
                ? `${contarPartes(resultados.length)} para “${termino}”`
                : `${contarPartes(PARTES_BIBLIOTECA.length)} disponibles en ${GRUPOS_BIBLIOTECA.length} grupos`}
            </p>
          </div>
        </div>
      </section>

      {resultados.length > 0 && (
        <section
          id="mapa-familia"
          className="content-band library-map-band"
          aria-labelledby="mapa-familia-title"
        >
          <div className="section-head">
            <div>
              <p className="eyebrow">
                {hayBusqueda ? 'Mapa filtrado' : 'Mapa de la familia'}
              </p>
              <h2 id="mapa-familia-title" className="display-lg">
                {hayBusqueda ? 'Coincidencias en la familia' : 'Una familia, cuatro grupos'}
              </h2>
            </div>
            <p className="section-note">
              {hayBusqueda
                ? `El mapa muestra ${contarPartes(resultados.length)} que coinciden con “${termino}”.`
                : 'Cada nodo representa una parte publicada. Selecciona cualquiera para abrir su ficha y revisar sus datos principales.'}
            </p>
          </div>

          <div className="family-map">
            <div className="family-map-hub">
              <span className="family-map-kicker">ISO/IEC</span>
              <strong>29110</strong>
              <span className="family-map-hub-note">
                {hayBusqueda
                  ? `${contarPartes(resultados.length)} en el mapa`
                  : `Familia completa · ${contarPartes(PARTES_BIBLIOTECA.length)}`}
              </span>
              <Speechmark size="md" />
            </div>

            <div className="family-map-groups">
              {gruposConResultados.map(({ grupo, partes }) => (
                <div className="family-map-group" key={grupo.id}>
                  <div className="family-map-group-head">
                    <span className="family-map-number">{grupo.numero}</span>
                    <h3>{grupo.nombre}</h3>
                  </div>
                  <p>{grupo.descripcion}</p>
                  <div className="family-map-nodes">
                    {partes.map((parte) => (
                      <Link
                        key={parte.codigo}
                        to={`/biblioteca/${parte.codigo}`}
                        className="family-map-node"
                        aria-label={`Abrir ${parte.codigo}: ${parte.titulo}`}
                      >
                        {parte.codigo}
                      </Link>
                    ))}
                  </div>
                </div>
              ))}
            </div>
          </div>
        </section>
      )}

      <section
        id="catalogo"
        className="content-band library-catalog"
        aria-labelledby="catalogo-title"
      >
        <div className="section-head">
          <div>
            <p className="eyebrow">
              {hayBusqueda ? 'Resultados de búsqueda' : 'Índice general'}
            </p>
            <h2 id="catalogo-title" className="display-lg">
              Capítulos y partes
            </h2>
          </div>
          <p className="section-note">
            {hayBusqueda
              ? `Mostrando ${contarPartes(resultados.length)} para “${termino}”.`
              : 'Navega por grupo o utiliza el buscador. Las fichas enlazan al documento oficial cuando está disponible.'}
          </p>
        </div>

        {hayBusqueda && resultados.length === 0 && (
          <div className="empty-state library-empty">
            <Speechmark size="md" />
            <div className="empty-state-copy">
              <p className="eyebrow">Sin resultados</p>
              <h3 className="display-sm">
                No encontramos partes para “{termino}”
              </h3>
              <p>
                Prueba con un código como 29110-5-1-2 o con términos más generales como
                perfil, evaluación, software o servicios.
              </p>
              <button
                type="button"
                className="button button-outline-dark button-sm"
                onClick={() => setConsulta('')}
              >
                Limpiar búsqueda
              </button>
            </div>
          </div>
        )}

        {gruposConResultados.map(({ grupo, partes }) => (
          <article className="library-group" key={grupo.id}>
            <div className="library-group-head">
              <div className="library-group-title">
                <span className="library-group-number" aria-hidden="true">
                  {grupo.numero}
                </span>
                <div>
                  <p className="eyebrow">{contarPartes(partes.length)}</p>
                  <h3 className="display-sm">{grupo.nombre}</h3>
                  <p>{grupo.descripcion}</p>
                </div>
              </div>
              <span className="badge-chip">{grupo.nombre}</span>
            </div>

            <div className="library-grid">
              {partes.map((parte) => (
                <Link
                  key={parte.codigo}
                  to={`/biblioteca/${parte.codigo}`}
                  className="library-card"
                >
                  <div className="library-card-top">
                    <span className="library-code">{parte.codigo}</span>
                    <span className={`access-pill access-${parte.acceso.toLowerCase()}`}>
                      {etiquetaAcceso(parte.acceso)}
                    </span>
                  </div>
                  <h4>{parte.titulo}</h4>
                  <p>{parte.resumen}</p>
                  <span className="library-card-link">
                    Abrir ficha <span aria-hidden="true">→</span>
                  </span>
                </Link>
              ))}
            </div>
          </article>
        ))}
      </section>
    </div>
  )
}
