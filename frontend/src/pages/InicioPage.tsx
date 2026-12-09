import { Link } from 'react-router-dom'
import { Speechmark } from '../components/Speechmark'
import { useAuth } from '../auth/useAuth'
import { modulosPermitidos } from '../auth/permisos'

export function InicioPage() {
  const { sesion } = useAuth()

  if (!sesion) {
    return null
  }

  const { usuario } = sesion
  const disponibles = modulosPermitidos(usuario.rol)
  const primerModulo = disponibles[0]

  return (
    <div className="page">
      <section className="page-hero">
        <div className="page-hero-inner">
          <div className="hero-copy">
            <p className="eyebrow eyebrow-light">ISO/IEC 29110</p>
            <h1 className="display-hero">Inicio</h1>
            <div className="hero-lead">
              <p className="lead lead-on-dark">
                Bienvenido, {usuario.nombre}. Tu rol es {usuario.rol}.
              </p>
              <p className="lead lead-on-dark">
                Consulta la norma, evalúa el cumplimiento y revisa los resultados desde un
                único lugar.
              </p>
            </div>
            <div className="hero-actions">
              <a className="button button-primary" href="#modulos">
                Explorar módulos
              </a>
              {primerModulo && (
                <Link className="button button-outline-light" to={primerModulo.ruta}>
                  Ir a {primerModulo.etiqueta}
                </Link>
              )}
            </div>
          </div>

          <div className="hero-visual" aria-hidden="true">
            <span className="hero-orb-ring" />
            <span className="hero-orb">
              <Speechmark size="lg" />
            </span>
          </div>
        </div>

        <div className="hero-stats">
          <div className="stat">
            <span className="stat-value">{String(disponibles.length).padStart(2, '0')}</span>
            <span className="stat-label">Módulos disponibles</span>
          </div>
          <div className="stat">
            <span className="stat-value">03</span>
            <span className="stat-label">Perfiles de acceso</span>
          </div>
          <div className="stat">
            <span className="stat-value">ISO</span>
            <span className="stat-label">29110 · Referencia</span>
          </div>
        </div>
      </section>

      <section id="modulos" className="content-band" aria-labelledby="modulos-titulo">
        <div className="section-head">
          <div>
            <p className="eyebrow">Tu espacio de trabajo</p>
            <h2 id="modulos-titulo" className="display-lg">
              Módulos disponibles
            </h2>
          </div>
          <p className="section-note">
            Las secciones visibles dependen de tu rol. La autorización definitiva se
            aplicará en el servidor.
          </p>
        </div>

        <div className="module-grid">
          {disponibles.map((modulo, indice) => (
            <Link key={modulo.ruta} to={modulo.ruta} className="module-card">
              <div className="module-card-top">
                <span className="badge-chip">{modulo.modulos}</span>
                <span className="module-index">{String(indice + 1).padStart(2, '0')}</span>
              </div>
              <div className="module-card-body">
                <h3>{modulo.etiqueta}</h3>
                <p>{modulo.descripcion}</p>
              </div>
              <span className="module-arrow" aria-hidden="true">
                →
              </span>
            </Link>
          ))}
        </div>
      </section>
    </div>
  )
}
