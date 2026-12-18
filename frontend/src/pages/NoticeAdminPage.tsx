import { useEffect, useState, type FormEvent } from 'react'
import { getErrorMessage } from '../api/error'
import { createNotice, deleteNotice, fetchNotices, type Notice } from '../api/notice'
import Button from '../components/Button'
import Card from '../components/Card'
import PageHeader from '../components/PageHeader'
import TextField from '../components/TextField'
import './NoticeAdminPage.css'

interface Feedback {
  type: 'success' | 'error'
  text: string
}

interface FieldErrors {
  noticeDate?: string
  title?: string
  content?: string
}

// toISOString은 UTC라 한국 오전 9시 전에는 어제 날짜가 된다. 브라우저 현지 날짜로 만든다.
function todayString() {
  const now = new Date()
  const month = String(now.getMonth() + 1).padStart(2, '0')
  const day = String(now.getDate()).padStart(2, '0')
  return `${now.getFullYear()}-${month}-${day}`
}

// 백엔드 NoticeRequest 검증과 같은 기준. yyyy-MM-dd 문자열은 그대로 비교해도 날짜 순서와 같다.
function validate(noticeDate: string, title: string, content: string): FieldErrors {
  const errors: FieldErrors = {}
  if (!noticeDate) errors.noticeDate = '공지 날짜를 골라 주세요.'
  else if (noticeDate < todayString())
    errors.noticeDate = '지난 날짜에는 공지를 등록할 수 없습니다.'
  if (!title.trim()) errors.title = '제목을 입력해 주세요.'
  else if (title.trim().length > 100) errors.title = '제목은 100자 이하여야 합니다.'
  if (content.length > 1000) errors.content = '내용은 1000자 이하여야 합니다.'
  return errors
}

export default function NoticeAdminPage() {
  const [notices, setNotices] = useState<Notice[]>([])
  const [loading, setLoading] = useState(true)
  const [feedback, setFeedback] = useState<Feedback | null>(null)
  const [busy, setBusy] = useState(false)

  // 목록 거르기. appliedDate가 실제로 조회한 날짜이고, 비어 있으면 전체 공지다.
  const [filterDate, setFilterDate] = useState('')
  const [appliedDate, setAppliedDate] = useState('')

  const [noticeDate, setNoticeDate] = useState('')
  const [title, setTitle] = useState('')
  const [content, setContent] = useState('')
  const [blockLeave, setBlockLeave] = useState(false)
  const [blockReservation, setBlockReservation] = useState(false)
  const [fieldErrors, setFieldErrors] = useState<FieldErrors>({})

  const loadNotices = async (date: string) => {
    setLoading(true)
    try {
      setNotices(await fetchNotices(date || undefined))
      setAppliedDate(date)
    } catch (error) {
      setFeedback({ type: 'error', text: getErrorMessage(error) })
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    fetchNotices()
      .then(setNotices)
      .catch((error) => setFeedback({ type: 'error', text: getErrorMessage(error) }))
      .finally(() => setLoading(false))
  }, [])

  const resetForm = () => {
    setNoticeDate('')
    setTitle('')
    setContent('')
    setBlockLeave(false)
    setBlockReservation(false)
    setFieldErrors({})
  }

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const errors = validate(noticeDate, title, content)
    setFieldErrors(errors)
    if (errors.noticeDate || errors.title || errors.content) return

    setBusy(true)
    try {
      const created = await createNotice({
        noticeDate,
        title: title.trim(),
        content: content.trim() || null,
        blockLeave,
        blockReservation,
      })
      setFeedback({
        type: 'success',
        text: `${created.noticeDate} "${created.title}" 공지를 등록했습니다.`,
      })
      resetForm()
      await loadNotices(appliedDate)
    } catch (error) {
      // 실패하면 입력값을 그대로 둔다(예: 400 PAST_NOTICE_DATE).
      setFeedback({ type: 'error', text: getErrorMessage(error) })
    } finally {
      setBusy(false)
    }
  }

  const handleDelete = async (notice: Notice) => {
    if (!window.confirm(`${notice.noticeDate} "${notice.title}" 공지를 삭제할까요?`)) return
    setBusy(true)
    try {
      await deleteNotice(notice.id)
      setFeedback({ type: 'success', text: `"${notice.title}" 공지를 삭제했습니다.` })
      await loadNotices(appliedDate)
    } catch (error) {
      setFeedback({ type: 'error', text: getErrorMessage(error) })
    } finally {
      setBusy(false)
    }
  }

  const handleFilter = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    loadNotices(filterDate)
  }

  const handleShowAll = () => {
    setFilterDate('')
    loadNotices('')
  }

  const today = todayString()

  return (
    <>
      <PageHeader
        title="공지 관리"
        description="날짜별 공지를 등록합니다. 휴가 불가·회의실 불가를 고르면 그날 신청과 예약이 막힙니다."
      />

      <Card>
        <form className="notice-admin__form" onSubmit={handleSubmit} noValidate>
          <h2 className="notice-admin__title">공지 등록</h2>
          <div className="notice-admin__fields">
            <TextField
              label="날짜"
              type="date"
              min={today}
              value={noticeDate}
              onChange={(event) => setNoticeDate(event.target.value)}
              error={fieldErrors.noticeDate}
            />
            <TextField
              label="제목"
              placeholder="전사 야유회"
              maxLength={100}
              value={title}
              onChange={(event) => setTitle(event.target.value)}
              error={fieldErrors.title}
            />
          </div>
          <div className="text-field">
            <label className="text-field__label" htmlFor="notice-content">
              내용 <span className="notice-admin__counter">({content.length}/1000자)</span>
            </label>
            <textarea
              id="notice-content"
              className={
                fieldErrors.content
                  ? 'text-field__input text-field__input--error notice-admin__textarea'
                  : 'text-field__input notice-admin__textarea'
              }
              placeholder="전 직원 참석"
              maxLength={1000}
              rows={3}
              value={content}
              onChange={(event) => setContent(event.target.value)}
            />
            {fieldErrors.content && <p className="text-field__error">{fieldErrors.content}</p>}
          </div>
          <div className="notice-admin__checks">
            <label className="notice-admin__check">
              <input
                type="checkbox"
                checked={blockLeave}
                onChange={(event) => setBlockLeave(event.target.checked)}
              />
              휴가 불가 (그날이 들어간 휴가 신청을 막습니다)
            </label>
            <label className="notice-admin__check">
              <input
                type="checkbox"
                checked={blockReservation}
                onChange={(event) => setBlockReservation(event.target.checked)}
              />
              회의실 불가 (그날 회의실 예약을 막습니다)
            </label>
          </div>
          <div>
            <Button type="submit" disabled={busy}>
              등록
            </Button>
          </div>
        </form>
      </Card>

      {feedback && (
        <p className={`notice-admin__feedback notice-admin__feedback--${feedback.type}`}>
          {feedback.text}
        </p>
      )}

      <Card className="notice-admin__list">
        <div className="notice-admin__list-header">
          <h2 className="notice-admin__title">
            {appliedDate ? `${appliedDate} 공지` : '전체 공지'}
          </h2>
          <form className="notice-admin__filter" onSubmit={handleFilter}>
            <input
              type="date"
              aria-label="조회할 날짜"
              className="text-field__input"
              value={filterDate}
              onChange={(event) => setFilterDate(event.target.value)}
            />
            <Button type="submit" variant="secondary" disabled={loading || !filterDate}>
              날짜로 조회
            </Button>
            <Button variant="secondary" onClick={handleShowAll} disabled={loading}>
              전체 보기
            </Button>
          </form>
        </div>

        {loading ? (
          <p className="notice-admin__empty">불러오는 중…</p>
        ) : notices.length === 0 ? (
          <p className="notice-admin__empty">
            {appliedDate ? `${appliedDate}에 등록된 공지가 없습니다.` : '등록된 공지가 없습니다.'}
          </p>
        ) : (
          <div className="notice-admin__table-wrap">
            <table className="notice-admin__table">
              <thead>
                <tr>
                  <th>날짜</th>
                  <th>제목</th>
                  <th>내용</th>
                  <th>제한</th>
                  <th aria-label="삭제" />
                </tr>
              </thead>
              <tbody>
                {notices.map((notice) => (
                  <tr
                    key={notice.id}
                    className={notice.noticeDate < today ? 'notice-admin__row--past' : undefined}
                  >
                    <td className="notice-admin__nowrap">{notice.noticeDate}</td>
                    <td>{notice.title}</td>
                    <td className="notice-admin__content">{notice.content || '-'}</td>
                    <td className="notice-admin__nowrap">
                      {notice.blockLeave && <span className="notice-admin__badge">휴가 불가</span>}
                      {notice.blockReservation && (
                        <span className="notice-admin__badge">회의실 불가</span>
                      )}
                      {!notice.blockLeave && !notice.blockReservation && '-'}
                    </td>
                    <td className="notice-admin__actions">
                      <Button
                        variant="secondary"
                        className="notice-admin__danger"
                        onClick={() => handleDelete(notice)}
                        disabled={busy}
                      >
                        삭제
                      </Button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </Card>
    </>
  )
}
