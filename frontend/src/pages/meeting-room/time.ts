import type { Reservation } from '../../api/meetingRoom'

// 운영 시간 09:00~18:00. 선택 상자는 30분 단위로 만든다.
export const OPEN_MINUTES = 9 * 60
export const CLOSE_MINUTES = 18 * 60
export const STEP = 30

export function toMinutes(time: string) {
  const [hour, minute] = time.split(':').map(Number)
  return hour * 60 + minute
}

export function toTimeText(minutes: number) {
  const hour = String(Math.floor(minutes / 60)).padStart(2, '0')
  const minute = String(minutes % 60).padStart(2, '0')
  return `${hour}:${minute}`
}

// 응답은 14:00:00처럼 초까지 올 수 있어 HH:mm만 쓴다.
export function trimSeconds(time: string) {
  return time.slice(0, 5)
}

function range(from: number, to: number) {
  const times: string[] = []
  for (let m = from; m <= to; m += STEP) times.push(toTimeText(m))
  return times
}

export const START_OPTIONS = range(OPEN_MINUTES, CLOSE_MINUTES - STEP)
export const END_OPTIONS = range(OPEN_MINUTES + STEP, CLOSE_MINUTES)

// 날짜 입력칸에 쓰는 로컬 기준 yyyy-MM-dd (toISOString은 UTC라 하루 어긋날 수 있다).
export function todayText() {
  const now = new Date()
  const month = String(now.getMonth() + 1).padStart(2, '0')
  const day = String(now.getDate()).padStart(2, '0')
  return `${now.getFullYear()}-${month}-${day}`
}

// 변경·취소는 RESERVED이면서 아직 시작 전인 예약만 가능하다(백엔드 hasStarted와 같은 기준).
export function canModify(reservation: Reservation) {
  if (reservation.status !== 'RESERVED') return false
  const start = new Date(`${reservation.date}T${trimSeconds(reservation.startTime)}:00`)
  return start.getTime() > Date.now()
}
