import { Link } from 'react-router-dom'

export function NoAutorizadoPage() {
  return (
    <section>
      <h1>Acceso denegado (403)</h1>
      <p role="alert">Tu rol no tiene permiso para ver esta sección.</p>
      <Link to="/">Volver al inicio</Link>
    </section>
  )
}
