import { NavLink, Outlet } from 'react-router-dom'
import { useAuth } from '../auth/useAuth'
import { modulosPermitidos } from '../auth/permisos'

const estiloEnlace = ({ isActive }: { isActive: boolean }) => ({
  fontWeight: isActive ? 700 : 400,
  textDecoration: isActive ? 'underline' : 'none',
})

export function Layout() {
  const { sesion, logout } = useAuth()

  if (!sesion) {
    return null
  }

  const { usuario } = sesion
  const enlaces = modulosPermitidos(usuario.rol)

  return (
    <div style={{ minHeight: '100vh', display: 'flex', flexDirection: 'column' }}>
      <header
        style={{
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'space-between',
          flexWrap: 'wrap',
          gap: '1rem',
          padding: '0.75rem 1.5rem',
          borderBottom: '1px solid #ccc',
        }}
      >
        <strong>ISO-Guía 29110</strong>
        <div style={{ display: 'flex', alignItems: 'center', gap: '1rem' }}>
          <span>
            {usuario.nombre} ({usuario.rol})
          </span>
          <button type="button" onClick={() => void logout()}>
            Cerrar sesión
          </button>
        </div>
      </header>

      <div style={{ display: 'flex', flex: 1 }}>
        <nav
          aria-label="Navegación principal"
          style={{
            width: '220px',
            padding: '1rem',
            borderRight: '1px solid #ccc',
            display: 'flex',
            flexDirection: 'column',
            gap: '0.75rem',
          }}
        >
          <NavLink to="/" end style={estiloEnlace}>
            Inicio
          </NavLink>
          <NavLink to="/organizaciones" style={estiloEnlace}>
            Organizaciones
          </NavLink>
          {enlaces.map((modulo) => (
            <NavLink key={modulo.ruta} to={modulo.ruta} style={estiloEnlace}>
              {modulo.etiqueta}
            </NavLink>
          ))}
        </nav>

        <main style={{ flex: 1, padding: '1.5rem' }}>
          <Outlet />
        </main>
      </div>
    </div>
  )
}
