import { Navigate, Outlet } from 'react-router'
import { useIsLoggedIn } from '../store/useAuthStore'

export function PrivateRoute() {
  return useIsLoggedIn() ? <Outlet /> : <Navigate to="/login" replace />
}

export function PublicRoute() {
  return useIsLoggedIn() ? <Navigate to="/" replace /> : <Outlet />
}
