import { Navigate, Outlet } from 'react-router-dom'
import { useAuth } from './AuthContext'
import type { Rol } from './authService'

interface ProtectedRouteProps {
  roles?: Rol[]
}

export function ProtectedRoute({ roles }: ProtectedRouteProps) {
  const { sesion } = useAuth()

  if (!sesion) {
    return <Navigate to="/login" replace />
  }
  if (roles && !roles.includes(sesion.usuario.rol)) {
    return <Navigate to="/no-autorizado" replace />
  }
  return <Outlet />
}
