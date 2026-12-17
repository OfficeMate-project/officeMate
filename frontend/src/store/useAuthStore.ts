import { create } from 'zustand'
import { persist } from 'zustand/middleware'
import type { MyInfo } from '../api/auth'

interface AuthState {
  accessToken: string | null
  myInfo: MyInfo | null
  login: (accessToken: string) => void
  setMyInfo: (myInfo: MyInfo) => void
  logout: () => void
}

export const useAuthStore = create<AuthState>()(
  persist(
    (set) => ({
      accessToken: null,
      myInfo: null,
      // 다른 계정으로 로그인할 때 앞 계정의 내 정보가 남지 않게 함께 비운다.
      login: (accessToken) => set({ accessToken, myInfo: null }),
      setMyInfo: (myInfo) => set({ myInfo }),
      logout: () => set({ accessToken: null, myInfo: null }),
    }),
    // 내 정보는 로그인할 때마다 서버에서 새로 받으므로 토큰만 저장한다.
    { name: 'officemate-auth', partialize: (state) => ({ accessToken: state.accessToken }) },
  ),
)

export const useIsLoggedIn = () => useAuthStore((state) => state.accessToken !== null)

// 관리자 화면과 관리자 메뉴는 GET /api/users/me 의 role 로 판단한다.
// 내 정보를 받기 전에는 false 다. 서버도 관리자 API를 403으로 막으므로 화면 판단은 보조 수단이다.
export const useIsAdmin = () => useAuthStore((state) => state.myInfo?.role === 'ADMIN')
