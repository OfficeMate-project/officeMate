import axios from 'axios'
import { useCallback, useEffect, useState, type FormEvent, type ReactNode } from 'react'
import { getErrorMessage } from '../api/error'
import {
  approveLeave,
  cancelLeave,
  createLeave,
  fetchLeaveBalance,
  fetchMyLeaves,
  fetchPendingLeaves,
  rejectLeave,
  type LeaveBalanceResponse,
  type LeaveResponse,
  type LeaveStatus,
  type LeaveType,
  type Page,
} from '../api/leave'
import Button from '../components/Button'
import Card from '../components/Card'
import PageHeader from '../components/PageHeader'
import TextField from '../components/TextField'
import './LeavePage.css'

const REASON_MAX = 500

const TYPE_LABEL: Record<LeaveType, string> = { ANNUAL: '연차', HALF_DAY: '반차' }
const STATUS_LABEL: Record<LeaveStatus, string> = {
  PENDING: '승인 대기',
  APPROVED: '승인',
  REJECTED: '반려',
  CANCELLED: '취소',
}

type Tab = 'mine' | 'approval'

interface Notice {
  type: 'success' | 'error'
  text: string
}

// 날짜는 모두 로컬 기준 YYYY-MM-DD 문자열로 다룬다. toISOString()은 UTC라 하루가 밀릴 수 있어 쓰지 않는다.
function todayString() {
  const now = new Date()
  const month = String(now.getMonth() + 1).padStart(2, '0')
  const day = String(now.getDate()).padStart(2, '0')
  return `${now.getFullYear()}-${month}-${day}`
}

// 백엔드 LeaveService.calculateDays와 같은 규칙: 반차 0.5일, 연차는 시작일~종료일 포함(주말 제외 안 함).
function estimateDays(type: LeaveType, start: string, end: string): number | null {
  if (!start || !end) return null
  if (type === 'HALF_DAY') return start === end ? 0.5 : null
  const [sy, sm, sd] = start.split('-').map(Number)
  const [ey, em, ed] = end.split('-').map(Number)
  // UTC 자정끼리 빼면 서머타임 영향 없이 정확한 일수가 나온다.
  const diff = Math.round((Date.UTC(ey, em - 1, ed) - Date.UTC(sy, sm - 1, sd)) / 86_400_000)
  return diff < 0 ? null : diff + 1
}

function formatPeriod(leave: LeaveResponse) {
  return leave.startDate === leave.endDate
    ? leave.startDate
    : `${leave.startDate} ~ ${leave.endDate}`
}

// LocalDateTime(시간대 없음)이라 문자열 그대로 잘라 보여 준다.
function formatCreatedAt(createdAt: string) {
  return createdAt.replace('T', ' ').slice(0, 16)
}

function StatusBadge({ status }: { status: LeaveStatus }) {
  return (
    <span className={`leave-page__badge leave-page__badge--${status.toLowerCase()}`}>
      {STATUS_LABEL[status]}
    </span>
  )
}

function Pagination({
  page,
  onChange,
}: {
  page: Page<LeaveResponse>
  onChange: (n: number) => void
}) {
  if (page.totalPages <= 1) return null
  return (
    <nav className="leave-page__pagination" aria-label="페이지 이동">
      <Button variant="secondary" disabled={page.first} onClick={() => onChange(page.number - 1)}>
        이전
      </Button>
      <span className="leave-page__page-info">
        {page.number + 1} / {page.totalPages}
      </span>
      <Button variant="secondary" disabled={page.last} onClick={() => onChange(page.number + 1)}>
        다음
      </Button>
    </nav>
  )
}

interface LeaveTableProps {
  leaves: LeaveResponse[]
  showApplicant?: boolean
  renderAction: (leave: LeaveResponse) => ReactNode
  actionHeader: string
}

function LeaveTable({
  leaves,
  showApplicant = false,
  renderAction,
  actionHeader,
}: LeaveTableProps) {
  return (
    <div className="leave-page__table-wrap">
      <table className="leave-page__table">
        <thead>
          <tr>
            {showApplicant && <th>신청자</th>}
            <th>종류</th>
            <th>기간</th>
            <th>일수</th>
            <th>사유</th>
            <th>상태</th>
            <th>신청일</th>
            <th>{actionHeader}</th>
          </tr>
        </thead>
        <tbody>
          {leaves.map((leave) => (
            <tr key={leave.id}>
              {showApplicant && <td>{leave.userName}</td>}
              <td>{TYPE_LABEL[leave.leaveType]}</td>
              <td>{formatPeriod(leave)}</td>
              <td>{leave.days}일</td>
              <td className="leave-page__reason">{leave.reason}</td>
              <td>
                <StatusBadge status={leave.status} />
              </td>
              <td>{formatCreatedAt(leave.createdAt)}</td>
              <td>{renderAction(leave)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}

// ---- 신청·내역 탭 ----

function MyLeavesPanel({ onNotice }: { onNotice: (notice: Notice) => void }) {
  const [balance, setBalance] = useState<LeaveBalanceResponse | null>(null)
  const [leaves, setLeaves] = useState<Page<LeaveResponse> | null>(null)
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState('')
  const [busyId, setBusyId] = useState<number | null>(null)

  const [leaveType, setLeaveType] = useState<LeaveType>('ANNUAL')
  const [startDate, setStartDate] = useState('')
  const [endDate, setEndDate] = useState('')
  const [reason, setReason] = useState('')
  const [submitting, setSubmitting] = useState(false)

  const today = todayString()
  const isHalfDay = leaveType === 'HALF_DAY'
  // 반차는 종료일을 시작일로 고정해서 보낸다.
  const effectiveEnd = isHalfDay ? startDate : endDate
  const estimated = estimateDays(leaveType, startDate, effectiveEnd)
  const reasonTrimmed = reason.trim()
  const canSubmit =
    !submitting &&
    estimated !== null &&
    startDate >= today &&
    effectiveEnd >= startDate &&
    reasonTrimmed.length > 0 &&
    reason.length <= REASON_MAX

  const loadBalance = useCallback(async () => {
    try {
      setBalance(await fetchLeaveBalance())
    } catch (error) {
      onNotice({ type: 'error', text: getErrorMessage(error) })
    }
  }, [onNotice])

  const loadLeaves = useCallback(async (page: number) => {
    try {
      setLeaves(await fetchMyLeaves(page))
      setLoadError('')
    } catch (error) {
      setLoadError(getErrorMessage(error))
    } finally {
      setLoading(false)
    }
  }, [])

  // 화면에 들어올 때마다 잔여 연차와 첫 페이지를 새로 받는다.
  useEffect(() => {
    // eslint-disable-next-line react-hooks/set-state-in-effect
    void loadBalance()
    void loadLeaves(0)
  }, [loadBalance, loadLeaves])

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!canSubmit) return
    setSubmitting(true)
    try {
      await createLeave({ leaveType, startDate, endDate: effectiveEnd, reason: reasonTrimmed })
      setLeaveType('ANNUAL')
      setStartDate('')
      setEndDate('')
      setReason('')
      onNotice({ type: 'success', text: '휴가를 신청했습니다. 승인 대기 중입니다.' })
      await Promise.all([loadBalance(), loadLeaves(0)])
    } catch (error) {
      // 실패하면 입력값은 그대로 둔다.
      onNotice({ type: 'error', text: getErrorMessage(error) })
    } finally {
      setSubmitting(false)
    }
  }

  const handleCancel = async (leave: LeaveResponse) => {
    if (!window.confirm('휴가 신청을 취소하시겠습니까?')) return
    setBusyId(leave.id)
    try {
      await cancelLeave(leave.id)
      onNotice({ type: 'success', text: '휴가 신청을 취소했습니다.' })
      await Promise.all([loadBalance(), loadLeaves(leaves?.number ?? 0)])
    } catch (error) {
      onNotice({ type: 'error', text: getErrorMessage(error) })
      // 이미 처리된 신청일 수 있으니 서버 상태로 다시 맞춘다.
      await Promise.all([loadBalance(), loadLeaves(leaves?.number ?? 0)])
    } finally {
      setBusyId(null)
    }
  }

  const summary = [
    { label: '전체 연차', value: balance?.totalDays },
    { label: '사용 연차', value: balance?.usedDays },
    { label: '잔여 연차', value: balance?.remainingDays },
  ]

  return (
    <>
      <div className="leave-page__balance">
        {summary.map((item) => (
          <Card key={item.label}>
            <p className="leave-page__balance-label">{item.label}</p>
            <p className="leave-page__balance-value">
              {item.value === undefined ? '-' : `${item.value}일`}
            </p>
          </Card>
        ))}
      </div>

      <h2 className="leave-page__section-title">휴가 신청</h2>
      <Card>
        <form className="leave-page__form" onSubmit={handleSubmit} noValidate>
          <div className="text-field">
            <label className="text-field__label" htmlFor="leave-type">
              종류
            </label>
            <select
              id="leave-type"
              className="text-field__input"
              value={leaveType}
              onChange={(event) => setLeaveType(event.target.value as LeaveType)}
            >
              <option value="ANNUAL">연차</option>
              <option value="HALF_DAY">반차</option>
            </select>
          </div>
          <TextField
            label="시작일"
            type="date"
            min={today}
            value={startDate}
            onChange={(event) => setStartDate(event.target.value)}
          />
          <TextField
            label="종료일"
            type="date"
            min={startDate > today ? startDate : today}
            value={effectiveEnd}
            disabled={isHalfDay}
            onChange={(event) => setEndDate(event.target.value)}
          />
          <div className="text-field leave-page__form-reason">
            <label className="text-field__label" htmlFor="leave-reason">
              사유
            </label>
            <textarea
              id="leave-reason"
              className="text-field__input leave-page__textarea"
              maxLength={REASON_MAX}
              rows={3}
              value={reason}
              onChange={(event) => setReason(event.target.value)}
            />
            <span className="leave-page__counter">
              {reason.length}/{REASON_MAX}
            </span>
          </div>
          <div className="leave-page__form-footer">
            <p className="leave-page__estimate">
              예상 신청 일수: <strong>{estimated === null ? '-' : `${estimated}일`}</strong>
            </p>
            <Button type="submit" disabled={!canSubmit}>
              {submitting ? '신청 중...' : '신청하기'}
            </Button>
          </div>
        </form>
      </Card>

      <h2 className="leave-page__section-title">내 신청 내역</h2>
      {loading ? (
        <p className="leave-page__empty">불러오는 중입니다.</p>
      ) : loadError ? (
        <p className="leave-page__empty">{loadError}</p>
      ) : !leaves || leaves.content.length === 0 ? (
        <p className="leave-page__empty">아직 신청한 휴가 내역이 없습니다.</p>
      ) : (
        <>
          <LeaveTable
            leaves={leaves.content}
            actionHeader="취소"
            renderAction={(leave) =>
              leave.status === 'PENDING' ? (
                <Button
                  variant="secondary"
                  disabled={busyId === leave.id}
                  onClick={() => handleCancel(leave)}
                >
                  취소
                </Button>
              ) : null
            }
          />
          <Pagination page={leaves} onChange={(n) => void loadLeaves(n)} />
        </>
      )}
    </>
  )
}

// ---- 승인 관리 탭 ----

function ApprovalPanel({ onNotice }: { onNotice: (notice: Notice) => void }) {
  const [pending, setPending] = useState<Page<LeaveResponse> | null>(null)
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState('')
  const [busyId, setBusyId] = useState<number | null>(null)

  const load = useCallback(async (page: number) => {
    try {
      let result = await fetchPendingLeaves(page)
      // 마지막 신청을 처리해 현재 페이지가 비었으면 이전 페이지를 보여 준다.
      if (result.content.length === 0 && page > 0) {
        result = await fetchPendingLeaves(Math.min(page - 1, Math.max(result.totalPages - 1, 0)))
      }
      setPending(result)
      setLoadError('')
    } catch (error) {
      setLoadError(getErrorMessage(error))
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    // eslint-disable-next-line react-hooks/set-state-in-effect
    void load(0)
  }, [load])

  const handleDecision = async (leave: LeaveResponse, decision: 'approve' | 'reject') => {
    const approve = decision === 'approve'
    const question = approve
      ? '해당 휴가 신청을 승인하시겠습니까?'
      : '해당 휴가 신청을 반려하시겠습니까?'
    if (!window.confirm(question)) return
    setBusyId(leave.id)
    try {
      await (approve ? approveLeave(leave.id) : rejectLeave(leave.id))
      onNotice({
        type: 'success',
        text: approve ? '휴가 신청을 승인했습니다.' : '휴가 신청을 반려했습니다.',
      })
      await load(pending?.number ?? 0)
    } catch (error) {
      onNotice({ type: 'error', text: getErrorMessage(error) })
      // 다른 사람이 먼저 처리했을 수 있으니 목록을 다시 불러온다.
      await load(pending?.number ?? 0)
    } finally {
      setBusyId(null)
    }
  }

  if (loading) return <p className="leave-page__empty">불러오는 중입니다.</p>
  if (loadError) return <p className="leave-page__empty">{loadError}</p>
  if (!pending || pending.content.length === 0) {
    return <p className="leave-page__empty">승인 대기 중인 휴가 신청이 없습니다.</p>
  }

  return (
    <>
      <LeaveTable
        leaves={pending.content}
        showApplicant
        actionHeader="처리"
        renderAction={(leave) => (
          <div className="leave-page__actions">
            <Button
              className="leave-page__approve"
              disabled={busyId === leave.id}
              onClick={() => handleDecision(leave, 'approve')}
            >
              승인
            </Button>
            <Button
              className="leave-page__reject"
              disabled={busyId === leave.id}
              onClick={() => handleDecision(leave, 'reject')}
            >
              반려
            </Button>
          </div>
        )}
      />
      <Pagination page={pending} onChange={(n) => void load(n)} />
    </>
  )
}

export default function LeavePage() {
  const [tab, setTab] = useState<Tab>('mine')
  // 승인 탭은 GET /leaves/pending이 200일 때만 보인다. 403이면 부서장이 아니므로 조용히 숨긴다.
  const [isManager, setIsManager] = useState(false)
  const [notice, setNotice] = useState<Notice | null>(null)

  useEffect(() => {
    let cancelled = false
    fetchPendingLeaves(0)
      .then(() => {
        if (!cancelled) setIsManager(true)
      })
      .catch((error: unknown) => {
        if (cancelled) return
        // 부서장이 아니면 403 NOT_MANAGER가 오는 것이 정상이라 알리지 않는다. 그 외 오류만 알린다.
        if (
          axios.isAxiosError<{ code?: string }>(error) &&
          error.response?.data?.code === 'NOT_MANAGER'
        )
          return
        setNotice({ type: 'error', text: getErrorMessage(error) })
      })
    return () => {
      cancelled = true
    }
  }, [])

  const showNotice = useCallback((next: Notice) => setNotice(next), [])

  const tabs: { id: Tab; label: string }[] = [{ id: 'mine', label: '신청·내역' }]
  if (isManager) tabs.push({ id: 'approval', label: '승인 관리' })
  const activeTab = isManager ? tab : 'mine'

  return (
    <>
      <PageHeader
        title="휴가"
        description="잔여 연차를 확인하고 휴가를 신청하세요. 부서장은 팀원의 신청을 승인할 수 있습니다."
      />

      {notice && (
        <p
          className={`leave-page__notice leave-page__notice--${notice.type}`}
          role={notice.type === 'error' ? 'alert' : 'status'}
        >
          {notice.text}
        </p>
      )}

      {tabs.length > 1 && (
        <div className="leave-page__tabs" role="tablist">
          {tabs.map((item) => (
            <button
              key={item.id}
              type="button"
              role="tab"
              aria-selected={activeTab === item.id}
              className={
                activeTab === item.id
                  ? 'leave-page__tab leave-page__tab--active'
                  : 'leave-page__tab'
              }
              onClick={() => setTab(item.id)}
            >
              {item.label}
            </button>
          ))}
        </div>
      )}

      {activeTab === 'mine' ? (
        <MyLeavesPanel onNotice={showNotice} />
      ) : (
        <ApprovalPanel onNotice={showNotice} />
      )}
    </>
  )
}
