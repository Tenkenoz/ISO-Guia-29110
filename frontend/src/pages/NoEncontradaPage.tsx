import { Link } from 'react-router-dom'

export function NoEncontradaPage() {
  return (
    <section>
      <h1>Página no encontrada (404)</h1>
      <p role="alert">La dirección que buscas no existe.</p>
      <Link to="/">Volver al inicio</Link>
    </section>
  )
}
