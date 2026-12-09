import { Link } from 'react-router-dom'

export function NoAutorizadoPage() {
  return (
    <div className="page status-page">
      <section className="status-card">
        <p className="eyebrow">Error 403</p>
        <p className="status-code" aria-hidden="true">
          403
        </p>
        <h1 className="display-md">Acceso denegado (403)</h1>
        <p role="alert" className="lead">
          Tu rol no tiene permiso para ver esta sección.
        </p>
        <div className="hero-actions">
          <Link to="/" className="button button-primary">
            Volver al inicio
          </Link>
        </div>
      </section>
    </div>
  )
}
