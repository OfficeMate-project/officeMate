import { useCallback, useEffect, useRef, useState, type KeyboardEvent } from 'react'
import { askChat, getChatHistory } from '../api/chat'
import { getErrorMessage } from '../api/error'
import Button from '../components/Button'
import PageHeader from '../components/PageHeader'
import { useAuthStore } from '../store/useAuthStore'
import './ChatPage.css'

const MAX_LENGTH = 300
const GREETING =
  '안녕하세요! OfficeMate AI입니다. 사내 규정이나 내 연차, 회사 일정에 대해 물어보세요.'
const EXAMPLES = [
  '내 연차 며칠 남았어?',
  '12/23은 왜 연차가 안 돼?',
  '12/19에 무슨 일정 있어?',
  '회의실은 몇 시까지 예약할 수 있어?',
]

interface Message {
  id: number
  role: 'user' | 'assistant'
  content: string
  pending?: boolean
}

type HistoryState = 'loading' | 'ready' | 'error'

export default function ChatPage() {
  const accessToken = useAuthStore((state) => state.accessToken)
  const myId = useAuthStore((state) => state.myInfo?.id)
  const accountKey = `${accessToken ?? ''}:${myId ?? ''}`

  const [messages, setMessages] = useState<Message[]>([])
  const [historyState, setHistoryState] = useState<HistoryState>('loading')
  const [historyError, setHistoryError] = useState('')
  const [input, setInput] = useState('')
  const [sending, setSending] = useState(false)
  const [sendError, setSendError] = useState('')
  const [showExamples, setShowExamples] = useState(false)
  const [copiedId, setCopiedId] = useState<number | null>(null)

  const listRef = useRef<HTMLDivElement>(null)
  const nextId = useRef(1)
  // 계정이 바뀔 때마다 올려서, 이전 계정이 보낸 요청의 늦은 응답을 걸러 낸다.
  const generation = useRef(0)
  // state 는 다음 렌더에야 반영되므로, 빠른 연타를 막으려면 ref 로 먼저 잠근다.
  const sendingRef = useRef(false)
  const copyTimer = useRef<number | undefined>(undefined)

  const loadHistory = useCallback(() => {
    const current = generation.current
    setHistoryState('loading')
    setHistoryError('')
    getChatHistory()
      .then((history) => {
        if (current !== generation.current) return
        setMessages(
          history.map((item) => ({
            id: nextId.current++,
            role: item.role === 'user' ? 'user' : 'assistant',
            content: item.content,
          })),
        )
        setHistoryState('ready')
      })
      .catch((error: unknown) => {
        if (current !== generation.current) return
        setHistoryError(getErrorMessage(error, '대화를 불러오지 못했습니다.'))
        setHistoryState('error')
      })
  }, [])

  // 처음 들어올 때와 계정이 바뀔 때: 이전 대화를 비우고 이력을 새로 불러온다.
  useEffect(() => {
    generation.current += 1
    // 계정 전환 시 이전 계정의 대화와 입력을 바로 지워야 해서 effect 안에서 초기화한다.
    /* oxlint-disable react/set-state-in-effect */
    // 계정 전환 시 이전 계정의 대화와 입력을 바로 지운다.
    setMessages([])
    setInput('')
    setSending(false)
    setSendError('')
    setShowExamples(false)
    /* oxlint-enable react/set-state-in-effect */
    loadHistory()
  }, [accountKey, loadHistory])

  useEffect(() => () => window.clearTimeout(copyTimer.current), [])

  // 이력 로딩이 끝났거나 말풍선이 늘면 마지막 메시지가 보이게 맨 아래로 내린다.
  useEffect(() => {
    const list = listRef.current
    if (list) list.scrollTop = list.scrollHeight
  }, [messages, historyState])

  const send = async (raw: string) => {
    const question = raw.trim()
    if (!question || question.length > MAX_LENGTH) return
    if (sendingRef.current || historyState !== 'ready') return

    sendingRef.current = true
    const current = generation.current
    const userId = nextId.current++
    const pendingId = nextId.current++
    setSending(true)
    setSendError('')
    setShowExamples(false)
    setInput('')
    setMessages((prev) => [
      ...prev,
      { id: userId, role: 'user', content: question },
      { id: pendingId, role: 'assistant', content: '', pending: true },
    ])

    try {
      const answer = await askChat(question)
      if (current !== generation.current) return
      setMessages((prev) =>
        prev.map((m) => (m.id === pendingId ? { ...m, content: answer, pending: false } : m)),
      )
    } catch (error) {
      if (current !== generation.current) return
      // 실패하면 이 질문의 말풍선을 걷어 내고 입력칸을 되돌려 다시 보낼 수 있게 한다.
      setMessages((prev) => prev.filter((m) => m.id !== userId && m.id !== pendingId))
      setInput(raw)
      setSendError(getErrorMessage(error, '질문을 보내지 못했습니다.'))
    } finally {
      if (current === generation.current) {
        sendingRef.current = false
        setSending(false)
      }
    }
  }

  const handleKeyDown = (event: KeyboardEvent<HTMLTextAreaElement>) => {
    if (event.key !== 'Enter' || event.shiftKey) return
    // 한글 조합 중 Enter 는 글자 확정용이므로 전송하지 않는다.
    if (event.nativeEvent.isComposing || event.keyCode === 229) return
    event.preventDefault()
    void send(input)
  }

  const handleCopy = async (message: Message) => {
    try {
      await navigator.clipboard.writeText(message.content)
      setCopiedId(message.id)
      window.clearTimeout(copyTimer.current)
      copyTimer.current = window.setTimeout(() => setCopiedId(null), 1500)
    } catch {
      setSendError('복사하지 못했습니다. 브라우저 권한을 확인해 주세요.')
    }
  }

  const remaining = MAX_LENGTH - input.length
  const blocked = sending || historyState !== 'ready'
  const canSubmit = !blocked && input.trim().length > 0
  const isEmpty = historyState === 'ready' && messages.length === 0

  const examples = (
    <div className="chat-page__examples">
      {EXAMPLES.map((example) => (
        <button
          key={example}
          type="button"
          className="chat-page__example"
          disabled={blocked}
          onClick={() => void send(example)}
        >
          {example}
        </button>
      ))}
    </div>
  )

  return (
    <div className="chat-page">
      <PageHeader title="AI 챗봇" description="규정, 내 연차, 회사 일정을 물어보세요." />

      <div className="chat-page__list" ref={listRef}>
        {historyState === 'loading' && (
          <p className="chat-page__status" role="status">
            대화를 불러오고 있어요…
          </p>
        )}

        {historyState === 'error' && (
          <div className="chat-page__error chat-page__error--center" role="alert">
            <p>{historyError}</p>
            <Button variant="secondary" onClick={loadHistory}>
              다시 불러오기
            </Button>
          </div>
        )}

        {isEmpty && (
          <div className="chat-page__row">
            <div className="chat-page__bubble chat-page__bubble--assistant">{GREETING}</div>
          </div>
        )}
        {isEmpty && examples}

        {messages.map((message) => (
          <div
            key={message.id}
            className={`chat-page__row${message.role === 'user' ? ' chat-page__row--user' : ''}`}
          >
            <div className={`chat-page__bubble chat-page__bubble--${message.role}`}>
              {message.pending ? (
                <span className="chat-page__pending" role="status">
                  답변을 작성하고 있어요…
                </span>
              ) : (
                message.content
              )}
            </div>
            {message.role === 'assistant' && !message.pending && (
              <button
                type="button"
                className="chat-page__copy"
                onClick={() => void handleCopy(message)}
              >
                {copiedId === message.id ? '복사됨' : '복사'}
              </button>
            )}
          </div>
        ))}
      </div>

      <div className="chat-page__composer">
        {sendError && (
          <p className="chat-page__error" role="alert">
            {sendError}
          </p>
        )}

        {messages.length > 0 && (
          <div className="chat-page__examples-area">
            <button
              type="button"
              className="chat-page__toggle"
              aria-expanded={showExamples}
              onClick={() => setShowExamples((prev) => !prev)}
            >
              예시 질문
            </button>
            {showExamples && examples}
          </div>
        )}

        <div className="chat-page__input-row">
          <textarea
            className="chat-page__input"
            rows={2}
            maxLength={MAX_LENGTH}
            placeholder="질문을 입력하세요. Enter로 전송, Shift+Enter로 줄바꿈"
            aria-label="질문"
            value={input}
            onChange={(event) => setInput(event.target.value)}
            onKeyDown={handleKeyDown}
          />
          <Button disabled={!canSubmit} onClick={() => void send(input)}>
            보내기
          </Button>
        </div>
        <p className="chat-page__count">{remaining}자 남음</p>
      </div>
    </div>
  )
}
