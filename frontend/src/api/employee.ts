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
