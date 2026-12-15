import axios from 'axios'

// 백엔드 ErrorResponse(status, code, message, errors, timestamp)에서 화면에 보여 줄 문장을 꺼낸다.
interface ErrorResponse {
  status: number
  code: string
  message: string
}

export function getErrorMessage(error: unknown, fallback = '잠시 후 다시 시도해 주세요.') {
  if (axios.isAxiosError<ErrorResponse>(error)) {
    const message = error.response?.data?.message
    if (message) return message
    // 백엔드가 꺼져 있으면 개발 서버 프록시가 응답 없이 5xx를 돌려준다.
    if (!error.response || error.response.status >= 500) return '서버에 연결할 수 없습니다.'
    return fallback
  }
  return fallback
}
