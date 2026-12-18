import { BrowserRouter, Route, Routes } from 'react-router'
import AppLayout from './components/AppLayout'
import { AdminRoute, PrivateRoute, PublicRoute } from './components/AuthRoute'
import ChatPage from './pages/ChatPage'
import DepartmentAdminPage from './pages/DepartmentAdminPage'
import EmployeePage from './pages/EmployeePage'
import HomePage from './pages/HomePage'
import LeavePage from './pages/LeavePage'
import LoginPage from './pages/LoginPage'
import MeetingRoomPage from './pages/MeetingRoomPage'
import NotFoundPage from './pages/NotFoundPage'
import NoticeAdminPage from './pages/NoticeAdminPage'
import NoticePage from './pages/NoticePage'
import RegulationPage from './pages/RegulationPage'
import SignupPage from './pages/SignupPage'

// 메뉴 목록은 navigation.ts, 화면 연결은 여기서 한다. 화면마다 pages/ 아래 파일 하나를 쓴다.
export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route element={<PublicRoute />}>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/signup" element={<SignupPage />} />
        </Route>

        <Route element={<PrivateRoute />}>
          <Route element={<AppLayout />}>
            <Route path="/" element={<HomePage />} />
            <Route path="/notices" element={<NoticePage />} />
            <Route path="/leaves" element={<LeavePage />} />
            <Route path="/meeting-rooms" element={<MeetingRoomPage />} />
            <Route path="/employees" element={<EmployeePage />} />
            <Route path="/regulations" element={<RegulationPage />} />
            <Route path="/chat" element={<ChatPage />} />

            <Route element={<AdminRoute />}>
              <Route path="/admin/departments" element={<DepartmentAdminPage />} />
              <Route path="/admin/notices" element={<NoticeAdminPage />} />
            </Route>
          </Route>
        </Route>

        <Route path="*" element={<NotFoundPage />} />
      </Routes>
    </BrowserRouter>
  )
}
