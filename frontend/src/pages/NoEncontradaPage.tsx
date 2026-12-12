import { Link } from 'react-router-dom'

export function NoEncontradaPage() {
  return (
    <div className="page status-page">
      <section className="status-card">
        <p className="eyebrow">Error 404</p>
        <p className="status-code" aria-hidden="true">
          404
        </p>
        <h1 className="display-md">Página no encontrada (404)</h1>
        <p role="alert" className="lead">
          La dirección que buscas no existe.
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
