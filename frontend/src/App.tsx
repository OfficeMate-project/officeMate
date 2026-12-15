import { BrowserRouter, Route, Routes } from 'react-router'
import AppLayout from './components/AppLayout'
import { PrivateRoute, PublicRoute } from './components/AuthRoute'
import { NAV_ITEMS } from './navigation'
import ComingSoonPage from './pages/ComingSoonPage'
import HomePage from './pages/HomePage'
import LoginPage from './pages/LoginPage'
import NotFoundPage from './pages/NotFoundPage'

export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route element={<PublicRoute />}>
          <Route path="/login" element={<LoginPage />} />
        </Route>

        <Route element={<PrivateRoute />}>
          <Route element={<AppLayout />}>
            <Route path="/" element={<HomePage />} />
            {/* 화면을 만들면 해당 줄을 <Route path="/leaves" element={<LeavePage />} /> 처럼 바꾼다. */}
            {NAV_ITEMS.filter((item) => item.path !== '/').map((item) => (
              <Route key={item.path} path={item.path} element={<ComingSoonPage item={item} />} />
            ))}
          </Route>
        </Route>

        <Route path="*" element={<NotFoundPage />} />
      </Routes>
    </BrowserRouter>
  )
}
