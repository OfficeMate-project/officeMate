import { useAuthStore } from '../store/useAuthStore'

export default function LoginPage() {
  const login = useAuthStore((state) => state.login)

  return (
    <main className="page-placeholder">
      <h1>로그인</h1>
      <p>Figma 디자인이 나오면 화면을 채웁니다.</p>
      {import.meta.env.DEV && (
        <button type="button" onClick={() => login('dev-token')}>
          개발용 임시 로그인
        </button>
      )}
    </main>
  )
}
