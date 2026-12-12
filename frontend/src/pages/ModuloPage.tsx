import { Link } from 'react-router-dom'
import { Speechmark } from '../components/Speechmark'

interface ModuloPageProps {
  titulo: string
  modulos: string
  descripcion: string
}

export function ModuloPage({ titulo, modulos, descripcion }: ModuloPageProps) {
  const etiquetas = modulos
    .split(',')
    .map((etiqueta) => etiqueta.trim())
    .filter(Boolean)

  return (
    <div className="page">
      <section className="page-head">
        <div className="page-head-inner">
          <p className="eyebrow">Módulo de trabajo</p>
          <h1 className="display-lg">{titulo}</h1>
          <p className="lead">{descripcion}</p>
          <div className="tag-row">
            {etiquetas.map((etiqueta) => (
              <span key={etiqueta} className="badge-chip">
                {etiqueta}
              </span>
            ))}
          </div>
        </div>
      </section>

      <section className="content-band">
        <div className="empty-state">
          <Speechmark size="md" />
          <div className="empty-state-copy">
            <p className="eyebrow">En preparación</p>
            <h2 className="display-sm">Este módulo estará disponible pronto</h2>
            <p>
              La estructura funcional de {titulo} ya está reservada. Cuando se integre,
              encontrarás aquí sus herramientas, datos y acciones principales.
            </p>
            <p className="empty-state-note">
              <em>Pantalla pendiente de implementar.</em>
            </p>
          </div>
          <Link to="/" className="button button-outline-dark">
            Volver al inicio
          </Link>
        </div>
      </section>
    </div>
  )
}
