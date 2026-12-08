import { Navigate, Outlet } from 'react-router-dom'
import { useAuth } from './useAuth'
import type { Rol } from './authService'

interface ProtectedRouteProps {
  roles?: Rol[]
}

export function ProtectedRoute({ roles }: ProtectedRouteProps) {
  const { sesion, cargando } = useAuth()

  if (cargando) {
    return <p role="status">Cargando sesión…</p>
  }
  if (!sesion) {
    return <Navigate to="/login" replace />
  }
  if (roles && !roles.includes(sesion.usuario.rol)) {
    return <Navigate to="/no-autorizado" replace />
  }
  return <Outlet />
}
