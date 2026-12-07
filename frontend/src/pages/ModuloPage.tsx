interface ModuloPageProps {
  titulo: string
  modulos: string
  descripcion: string
}

export function ModuloPage({ titulo, modulos, descripcion }: ModuloPageProps) {
  return (
    <section>
      <h1>{titulo}</h1>
      <p>Módulos: {modulos}</p>
      <p>{descripcion}</p>
      <p>
        <em>Pantalla pendiente de implementar.</em>
      </p>
    </section>
  )
}
