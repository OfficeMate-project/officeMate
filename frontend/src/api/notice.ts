import { http } from './http-client'

// 2번 조직·직원: 공지 API. 날짜는 yyyy-MM-dd 문자열로 주고받는다.
export interface Notice {
  id: number
  noticeDate: string
  title: string
  content: string | null
  // true면 그날 휴가 신청(3번)이나 회의실 예약(4번)이 막힌다.
  blockLeave: boolean
  blockReservation: boolean
}

export interface NoticeRequest {
  noticeDate: string
  title: string
  content: string | null
  blockLeave: boolean
  blockReservation: boolean
}

// date가 있으면 그날 공지만, 없으면 전체(날짜순)
export async function fetchNotices(date?: string) {
  const { data } = await http.get<Notice[]>('/notices', { params: date ? { date } : undefined })
  return data
}

// 지난 날짜면 400 PAST_NOTICE_DATE
export async function createNotice(request: NoticeRequest) {
  const { data } = await http.post<Notice>('/notices', request)
  return data
}

export async function deleteNotice(id: number) {
  await http.delete(`/notices/${id}`)
}
