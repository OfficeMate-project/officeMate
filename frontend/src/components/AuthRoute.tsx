import { Navigate, Outlet, useLocation } from 'react-router'
import { useAuthStore, useIsLoggedIn } from '../store/useAuthStore'

interface FromState {
  from?: string
}

// 로그인이 풀리면 보던 주소를 기억해 두었다가, 다시 로그인하면 그 화면으로 돌려보낸다.
export function PrivateRoute() {
  const location = useLocation()
  if (useIsLoggedIn()) return <Outlet />
  return <Navigate to="/login" replace state={{ from: location.pathname + location.search }} />
}

export function PublicRoute() {
  const location = useLocation()
  const from = (location.state as FromState | null)?.from
  if (!useIsLoggedIn()) return <Outlet />
  return <Navigate to={from && from !== '/login' ? from : '/'} replace />
}

// 관리자 전용 화면. 내 정보를 받기 전에는 아무것도 그리지 않고, 관리자가 아니면 홈으로 보낸다.
export function AdminRoute() {
  const myInfo = useAuthStore((state) => state.myInfo)
  if (!myInfo) return null
  return myInfo.role === 'ADMIN' ? <Outlet /> : <Navigate to="/" replace />
}
