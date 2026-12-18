import { http } from './http-client'

// 2번 조직·직원: 직원 검색 API. 백엔드 EmployeeResponse와 같은 모양이다.
export interface Employee {
  id: number
  name: string
  email: string
  phone: string | null
  departmentId: number | null
  departmentName: string | null
}

export interface EmployeeSearchParams {
  name?: string
  departmentId?: number
}

// 둘 다 비우면 전체 직원(부서 없는 직원 포함)이 온다.
export async function searchEmployees(params: EmployeeSearchParams) {
  const { data } = await http.get<Employee[]>('/employees', { params })
  return data
}

// 관리자 전용. 부서 없는 직원만 이름순으로 온다(관리자 계정 제외).
export async function fetchUnassignedEmployees() {
  const { data } = await http.get<Employee[]>('/employees/unassigned')
  return data
}

// 관리자 전용. 부서장이면 409 MANAGER_CANNOT_LEAVE_DEPARTMENT
export async function removeEmployeeFromDepartment(id: number) {
  await http.delete(`/employees/${id}/department`)
}
