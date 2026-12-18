import { useEffect, useState } from 'react'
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
  const isAdmin = useIsAdmin()
  const [myInfoFailed, setMyInfoFailed] = useState(false)
  const [retryCount, setRetryCount] = useState(0)

  useEffect(() => {
    // 401이면 http-client가 로그아웃시킨다. 그 밖의 실패는 헤더에 다시 시도 버튼을 띄운다.
    let ignore = false
    fetchMyInfo()
      .then((info) => {
        if (ignore) return
        setMyInfo(info)
        setMyInfoFailed(false)
      })
      .catch(() => {
        if (!ignore) setMyInfoFailed(true)
      })
    return () => {
      ignore = true
    }
  }, [retryCount, setMyInfo])

  return (
    <div className="app-layout">
      <header className="app-layout__header">
        <img className="app-layout__logo" src="/officemate-logo.svg" alt="OfficeMate" />
        <div className="app-layout__user">
          {myInfo && <span>{myInfo.name} 님</span>}
          {!myInfo && myInfoFailed && (
            <>
              <span className="app-layout__error">내 정보를 불러오지 못했습니다.</span>
              <Button variant="secondary" onClick={() => setRetryCount((count) => count + 1)}>
                다시 시도
              </Button>
            </>
          )}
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
