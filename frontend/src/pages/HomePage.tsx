import { useAuthStore } from '../store/useAuthStore'

export default function HomePage() {
  const logout = useAuthStore((state) => state.logout)

  return (
    <main className="page-placeholder">
      <h1>OfficeMate</h1>
      <p>로그인한 사용자만 보는 화면입니다.</p>
      <button type="button" onClick={logout}>
        로그아웃
      </button>
    </main>
  )
}
