import { useEffect, useState, type FormEvent } from 'react'
import { getErrorMessage } from '../api/error'
import { deleteNotice, fetchNotices, type Notice } from '../api/notice'
import Button from '../components/Button'
import Card from '../components/Card'
import PageHeader from '../components/PageHeader'
import { useIsAdmin } from '../store/useAuthStore'
import './NoticePage.css'

interface Feedback {
  type: 'success' | 'error'
  text: string
}

// toISOString은 UTC라 한국 오전 9시 전에는 어제 날짜가 된다. 브라우저 현지 날짜로 만든다.
function todayString() {
  const now = new Date()
  const month = String(now.getMonth() + 1).padStart(2, '0')
  const day = String(now.getDate()).padStart(2, '0')
  return `${now.getFullYear()}-${month}-${day}`
}

// 모든 직원이 보는 공지 목록. 등록은 공지 관리(관리자)에서 하고, 삭제 버튼은 관리자에게만 보인다.
export default function NoticePage() {
  const isAdmin = useIsAdmin()
  const [notices, setNotices] = useState<Notice[]>([])
  const [loading, setLoading] = useState(true)
  const [feedback, setFeedback] = useState<Feedback | null>(null)
  const [busy, setBusy] = useState(false)

  // appliedDate가 실제로 조회한 날짜이고, 비어 있으면 전체 공지다.
  const [filterDate, setFilterDate] = useState('')
  const [appliedDate, setAppliedDate] = useState('')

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
        title="공지사항"
        description="회사 공지를 날짜순으로 봅니다. 휴가 불가·회의실 불가 표시가 있는 날은 신청과 예약이 막힙니다."
      />

      {feedback && (
        <p className={`notice-page__feedback notice-page__feedback--${feedback.type}`}>
          {feedback.text}
        </p>
      )}

      <Card>
        <div className="notice-page__list-header">
          <h2 className="notice-page__title">
            {appliedDate ? `${appliedDate} 공지` : '전체 공지'}
          </h2>
          <form className="notice-page__filter" onSubmit={handleFilter}>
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
          <p className="notice-page__empty">불러오는 중…</p>
        ) : notices.length === 0 ? (
          <p className="notice-page__empty">
            {appliedDate ? `${appliedDate}에 등록된 공지가 없습니다.` : '등록된 공지가 없습니다.'}
          </p>
        ) : (
          <div className="notice-page__table-wrap">
            <table className="notice-page__table">
              <thead>
                <tr>
                  <th>날짜</th>
                  <th>제목</th>
                  <th>내용</th>
                  <th>제한</th>
                  {isAdmin && <th aria-label="삭제" />}
                </tr>
              </thead>
              <tbody>
                {notices.map((notice) => (
                  <tr
                    key={notice.id}
                    className={notice.noticeDate < today ? 'notice-page__row--past' : undefined}
                  >
                    <td className="notice-page__nowrap">{notice.noticeDate}</td>
                    <td>{notice.title}</td>
                    <td className="notice-page__content">{notice.content || '-'}</td>
                    <td className="notice-page__nowrap">
                      {notice.blockLeave && <span className="notice-page__badge">휴가 불가</span>}
                      {notice.blockReservation && (
                        <span className="notice-page__badge">회의실 불가</span>
                      )}
                      {!notice.blockLeave && !notice.blockReservation && '-'}
                    </td>
                    {isAdmin && (
                      <td className="notice-page__actions">
                        <Button
                          variant="secondary"
                          className="notice-page__danger"
                          onClick={() => handleDelete(notice)}
                          disabled={busy}
                        >
                          삭제
                        </Button>
                      </td>
                    )}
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
