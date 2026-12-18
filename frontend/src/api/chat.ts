import { http } from './http-client'

export interface ChatHistoryMessage {
  role: 'user' | 'assistant'
  content: string
}

// 백엔드는 답변을 JSON이 아닌 문자열 본문으로 돌려준다. 답변이 JSON처럼 보여도 파싱되지 않게 text로 받는다.
// 실패 응답은 ErrorResponse JSON이므로 객체로 바꿔야 getErrorMessage가 서버 메시지를 읽는다.
export async function askChat(question: string): Promise<string> {
  const { data } = await http.get<string>('/chat/ask', {
    params: { question },
    responseType: 'text',
    transformResponse: (body: string, _headers, status) =>
      status !== undefined && status >= 400 ? parseErrorBody(body) : body,
  })
  return data
}

function parseErrorBody(body: string): unknown {
  try {
    return JSON.parse(body)
  } catch {
    return body
  }
}

// 서버가 저장한 최근 메시지를 오래된 순서로 돌려준다. 대화 키는 서버가 로그인 정보로 정한다.
export async function getChatHistory(): Promise<ChatHistoryMessage[]> {
  const { data } = await http.get<ChatHistoryMessage[]>('/chat/history')
  return data
}
