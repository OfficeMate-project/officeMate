import { http } from './http-client'

// 1번 인증 API 요청·응답 형식. 백엔드 DTO가 바뀌면 여기만 맞춘다.
export interface LoginRequest {
  email: string
  password: string
}

export interface LoginResponse {
  accessToken: string
}

export type Role = 'USER' | 'ADMIN'

export interface MyInfo {
  id: number
  email: string
  name: string
  phone: string | null
  role: Role
  annualLeave: number
  departmentName: string | null
}

export async function login(request: LoginRequest) {
  const { data } = await http.post<LoginResponse>('/auth/login', request)
  return data
}

export async function fetchMyInfo() {
  const { data } = await http.get<MyInfo>('/users/me')
  return data
}
