import type { Employee } from './employee'
import { http } from './http-client'

// 2번 조직·직원: 부서 API. 목록·상세·부서원 조회는 로그인 사용자, 나머지는 관리자 전용이다.
export interface Department {
  id: number
  name: string
  phone: string | null
  managerId: number | null
  managerName: string | null
}

export interface DepartmentRequest {
  name: string
  phone: string | null
}

// 이름순으로 온다.
export async function fetchDepartments() {
  const { data } = await http.get<Department[]>('/departments')
  return data
}

export async function createDepartment(request: DepartmentRequest) {
  const { data } = await http.post<Department>('/departments', request)
  return data
}

export async function updateDepartment(id: number, request: DepartmentRequest) {
  const { data } = await http.put<Department>(`/departments/${id}`, request)
  return data
}

// 직원이 있으면 409 DEPARTMENT_HAS_USERS
export async function deleteDepartment(id: number) {
  await http.delete(`/departments/${id}`)
}

export async function fetchDepartmentUsers(id: number) {
  const { data } = await http.get<Employee[]>(`/departments/${id}/users`)
  return data
}

// 부서 없는 직원만 배정할 수 있다. 한 명이라도 안 되면 전원 취소된다(409 USER_ALREADY_IN_DEPARTMENT).
export async function assignDepartmentUsers(id: number, userIds: number[]) {
  const { data } = await http.post<Employee[]>(`/departments/${id}/users`, { userIds })
  return data
}

// 그 부서 소속만 지정할 수 있다(아니면 400 MANAGER_NOT_IN_DEPARTMENT). 기존 부서장은 교체된다.
export async function assignManager(id: number, userId: number) {
  const { data } = await http.put<Department>(`/departments/${id}/manager`, { userId })
  return data
}

export async function removeManager(id: number) {
  await http.delete(`/departments/${id}/manager`)
}
