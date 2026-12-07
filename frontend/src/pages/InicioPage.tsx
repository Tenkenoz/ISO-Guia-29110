import { Link } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import { modulosPermitidos } from '../auth/permisos'

export function InicioPage() {
  const { sesion } = useAuth()

  if (!sesion) {
    return null
  }

  const { usuario } = sesion
  const disponibles = modulosPermitidos(usuario.rol)

  return (
    <section>
      <h1>Inicio</h1>
      <p>
        Bienvenido, {usuario.nombre}. Tu rol es {usuario.rol}.
      </p>
      <h2>Módulos disponibles</h2>
      <ul>
        {disponibles.map((modulo) => (
          <li key={modulo.ruta}>
            <Link to={modulo.ruta}>{modulo.etiqueta}</Link> ({modulo.modulos})
          </li>
        ))}
      </ul>
    </section>
  )
}
