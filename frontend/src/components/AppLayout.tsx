import { useEffect } from 'react'
import { NavLink, Outlet } from 'react-router'
import { fetchMyInfo } from '../api/auth'
import { visibleNavItems } from '../navigation'
import { useAuthStore, useIsAdmin } from '../store/useAuthStore'
import Button from './Button'
import './AppLayout.css'

export default function AppLayout() {
  const myInfo = useAuthStore((state) => state.myInfo)
  const setMyInfo = useAuthStore((state) => state.setMyInfo)
  const logout = useAuthStore((state) => state.logout)
  const accessToken = useAuthStore((state) => state.accessToken)
  const isAdmin = useIsAdmin()

  useEffect(() => {
    // 401이면 http-client가 로그아웃시킨다. 그 밖의 실패는 이름만 비워 둔다.
    fetchMyInfo()
      .then(setMyInfo)
      .catch(() => {})
  }, [accessToken, setMyInfo])

  return (
    <div className="app-layout">
      <header className="app-layout__header">
        <span className="app-layout__logo">OfficeMate</span>
        <div className="app-layout__user">
          {myInfo && <span>{myInfo.name} 님</span>}
          <Button variant="secondary" onClick={logout}>
            로그아웃
          </Button>
        </div>
      </header>

      <div className="app-layout__body">
        <nav className="app-layout__sidebar" aria-label="주 메뉴">
          {visibleNavItems(isAdmin).map((item) => (
            <NavLink
              key={item.path}
              to={item.path}
              end={item.path === '/'}
              className={({ isActive }) =>
                isActive
                  ? 'app-layout__nav-item app-layout__nav-item--active'
                  : 'app-layout__nav-item'
              }
            >
              {item.label}
            </NavLink>
          ))}
        </nav>

        <main className="app-layout__content">
          <Outlet />
        </main>
      </div>
    </div>
  )
}
