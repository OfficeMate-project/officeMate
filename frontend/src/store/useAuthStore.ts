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
      login: (accessToken) => set({ accessToken }),
      setMyInfo: (myInfo) => set({ myInfo }),
      logout: () => set({ accessToken: null, myInfo: null }),
    }),
    // 내 정보는 로그인할 때마다 서버에서 새로 받으므로 토큰만 저장한다.
    { name: 'officemate-auth', partialize: (state) => ({ accessToken: state.accessToken }) },
  ),
)

export const useIsLoggedIn = () => useAuthStore((state) => state.accessToken !== null)
