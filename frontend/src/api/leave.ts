import { http } from './http-client'

// 3번 휴가 API 요청·응답 형식. 백엔드 officemate.leave.dto와 맞춘다.
export type LeaveType = 'ANNUAL' | 'HALF_DAY'
export type LeaveStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'CANCELLED'

export interface LeaveCreateRequest {
  leaveType: LeaveType
  startDate: string // YYYY-MM-DD
  endDate: string // YYYY-MM-DD
  reason: string
}

// days는 BigDecimal이라 0.5 같은 소수가 올 수 있다.
export interface LeaveResponse {
  id: number
  userId: number
  userName: string
  leaveType: LeaveType
  startDate: string
  endDate: string
  days: number
  reason: string
  status: LeaveStatus
  createdAt: string // 시간대 없는 LocalDateTime
}

export interface LeaveBalanceResponse {
  totalDays: number
  usedDays: number
  remainingDays: number
}

// Spring Data Page 중 화면에서 쓰는 필드만 둔다. number는 0부터 시작한다.
export interface Page<T> {
  content: T[]
  totalElements: number
  totalPages: number
  number: number
  size: number
  first: boolean
  last: boolean
}

export const LEAVE_PAGE_SIZE = 10

export async function fetchLeaveBalance() {
  const { data } = await http.get<LeaveBalanceResponse>('/leaves/balance')
  return data
}

export async function createLeave(request: LeaveCreateRequest) {
  const { data } = await http.post<LeaveResponse>('/leaves', request)
  return data
}

export async function fetchMyLeaves(page: number) {
  const { data } = await http.get<Page<LeaveResponse>>('/leaves/me', {
    params: { page, size: LEAVE_PAGE_SIZE },
  })
  return data
}

export async function cancelLeave(id: number) {
  const { data } = await http.patch<LeaveResponse>(`/leaves/${id}/cancel`)
  return data
}

// 부서장이 아니면 403 NOT_MANAGER. 화면은 이 응답으로 승인 탭 표시 여부를 정한다.
export async function fetchPendingLeaves(page: number) {
  const { data } = await http.get<Page<LeaveResponse>>('/leaves/pending', {
    params: { page, size: LEAVE_PAGE_SIZE },
  })
  return data
}

export async function approveLeave(id: number) {
  const { data } = await http.patch<LeaveResponse>(`/leaves/${id}/approve`)
  return data
}

export async function rejectLeave(id: number) {
  const { data } = await http.patch<LeaveResponse>(`/leaves/${id}/reject`)
  return data
}
