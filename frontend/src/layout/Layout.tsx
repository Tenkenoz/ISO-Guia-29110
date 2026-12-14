import { useEffect, useRef } from 'react'
import { NavLink, Outlet, useLocation } from 'react-router-dom'
import isoLogo from '../assets/iso-logo.svg'
import { UserIcon } from '../components/FieldIcons'
import { Speechmark } from '../components/Speechmark'
import { useAuth } from '../auth/useAuth'
import { modulosPermitidos } from '../auth/permisos'

const claseEnlace = ({ isActive }: { isActive: boolean }) =>
  `side-link${isActive ? ' is-active' : ''}`

const TITULOS: Record<string, string> = {
  '/': 'Inicio',
  '/organizaciones': 'Organizaciones',
  '/biblioteca': 'Biblioteca',
  '/evaluaciones': 'Listas de verificación',
  '/tablero': 'Tablero y reportes',
  '/historial': 'Historial',
  '/administracion': 'Administración',
  '/no-autorizado': 'Acceso denegado',
}

export function Layout() {
  const { sesion, logout } = useAuth()
  const ubicacion = useLocation()
  const contenido = useRef<HTMLElement>(null)

  useEffect(() => {
    const titulo = TITULOS[ubicacion.pathname]
      ?? (ubicacion.pathname.startsWith('/biblioteca/') ? 'Ficha de norma' : 'ISO-Guía 29110')
    document.title = `${titulo} · ISO-Guía 29110`
    // En una SPA el foco no cambia al navegar: se traslada al contenido para
    // que lectores de pantalla y teclado continúen desde la nueva página.
    const frame = window.requestAnimationFrame(() => contenido.current?.focus({ preventScroll: true }))
    return () => window.cancelAnimationFrame(frame)
  }, [ubicacion.pathname])

  if (!sesion) {
    return null
  }

  const { usuario } = sesion
  const enlaces = modulosPermitidos(usuario.rol)

  return (
    <div className="app-shell">
      <a className="skip-link" href="#contenido">
        Saltar al contenido principal
      </a>
      <header className="topbar">
        <div className="topbar-inner">
          <div className="brand">
            <img className="brand-logo" src={isoLogo} alt="Logo ISO" />
            <span className="brand-copy">
              <span className="brand-name">
                ISO-Guía <span>29110</span>
              </span>
              <span className="brand-sub">Gestión de cumplimiento</span>
            </span>
          </div>

          <div className="topbar-actions">
            <div className="user-chip">
              <span className="user-avatar" aria-hidden="true">
                <UserIcon className="user-avatar-icon" />
              </span>
              <span className="user-meta">
                <span className="user-name">{usuario.nombre}</span>
                <span className="user-role">{usuario.rol}</span>
              </span>
            </div>
            <button
              type="button"
              className="button button-primary button-sm"
              onClick={() => void logout()}
            >
              Cerrar sesión
            </button>
          </div>
        </div>
      </header>

      <div className="layout-body">
        <aside className="sidebar">
          <p className="sidebar-label">Navegación</p>
          <nav aria-label="Navegación principal" className="side-nav">
            <NavLink to="/" end className={claseEnlace}>
              Inicio
            </NavLink>
            <NavLink to="/organizaciones" className={claseEnlace}>
              Organizaciones
            </NavLink>
            {enlaces.map((modulo) => (
              <NavLink key={modulo.ruta} to={modulo.ruta} className={claseEnlace}>
                {modulo.etiqueta}
              </NavLink>
            ))}
          </nav>
        </aside>

        <main className="main-content" id="contenido" ref={contenido} tabIndex={-1}>
          <Outlet />
        </main>
      </div>

      <footer className="site-footer">
        <div className="footer-inner">
          <div className="footer-brand">
            <Speechmark size="sm" />
            <div>
              <p className="footer-brand-name">ISO-Guía 29110</p>
              <p className="footer-text">
                Guía de consulta, evaluación y seguimiento del cumplimiento de la norma
                ISO/IEC 29110.
              </p>
            </div>
          </div>
          <div>
            <p className="footer-heading">Plataforma</p>
            <p className="footer-text">
              Biblioteca técnica, listas de verificación y tablero de resultados en un mismo
              espacio de trabajo.
            </p>
          </div>
          <div>
            <p className="footer-heading">Sesión actual</p>
            <p className="footer-text">
              {usuario.nombre} · {usuario.rol}
            </p>
          </div>
        </div>
        <div className="footer-bottom">
          <span>ISO/IEC 29110</span>
          <span>Entorno de demostración · Datos simulados</span>
        </div>
      </footer>
    </div>
  )
}
