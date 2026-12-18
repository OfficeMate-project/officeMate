import { useCallback, useEffect, useRef, useState, type FormEvent, type ReactNode } from 'react'
import {
  cancelReservation,
  cancelReservationByAdmin,
  createReservation,
  fetchAllReservations,
  fetchAvailableRooms,
  fetchMeetingRooms,
  fetchMyReservations,
  fetchRoomStatus,
  updateReservation,
  type MeetingRoom,
  type MeetingRoomCode,
  type Reservation,
  type RoomStatus,
} from '../api/meetingRoom'
import { getErrorMessage } from '../api/error'
import Button from '../components/Button'
import Card from '../components/Card'
import PageHeader from '../components/PageHeader'
import TextField from '../components/TextField'
import { useIsAdmin } from '../store/useAuthStore'
import MeetingRoomReservationTable from './meeting-room/MeetingRoomReservationTable'
import MeetingRoomTimeline from './meeting-room/MeetingRoomTimeline'
import {
  defaultSlot,
  END_OPTIONS,
  START_OPTIONS,
  todayText,
  trimSeconds,
} from './meeting-room/time'
import './MeetingRoomPage.css'

const REASON_MAX = 200

interface FormValues {
  meetingRoom: MeetingRoomCode | ''
  date: string
  startTime: string
  endTime: string
  attendees: string
  reason: string
}

interface SelectFieldProps {
  label: string
  value: string
  onChange: (value: string) => void
  children: ReactNode
}

function SelectField({ label, value, onChange, children }: SelectFieldProps) {
  return (
    <label className="meeting-room-page__select">
      <span className="meeting-room-page__select-label">{label}</span>
      <select value={value} onChange={(event) => onChange(event.target.value)}>
        {children}
      </select>
    </label>
  )
}

export default function MeetingRoomPage() {
  const isAdmin = useIsAdmin()

  const [rooms, setRooms] = useState<MeetingRoom[]>([])
  const [myReservations, setMyReservations] = useState<Reservation[]>([])
  const [error, setError] = useState('')

  // 날짜별 현황
  const [statusDate, setStatusDate] = useState(todayText)
  const [status, setStatus] = useState<RoomStatus | null>(null)

  // 빈 회의실 검색
  const [search, setSearch] = useState(() => ({ ...defaultSlot(), attendees: '1' }))
  // 결과의 "예약" 버튼은 검색했던 조건으로 폼을 채운다(검색 뒤 바꾼 값이 아니라).
  const [searchedQuery, setSearchedQuery] = useState(search)
  const [available, setAvailable] = useState<MeetingRoom[] | null>(null)
  const [searchedBlocked, setSearchedBlocked] = useState(false)
  const [searchError, setSearchError] = useState('')

  // 예약 폼 (editingId가 있으면 변경)
  const [form, setForm] = useState<FormValues>(() => ({
    ...defaultSlot(),
    meetingRoom: '',
    attendees: '1',
    reason: '',
  }))
  const [editingId, setEditingId] = useState<number | null>(null)
  const [formError, setFormError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  // 관리자 전체 예약 목록
  const [adminDate, setAdminDate] = useState('')
  const [allReservations, setAllReservations] = useState<Reservation[]>([])
  const [adminError, setAdminError] = useState('')

  const loadMine = useCallback(async () => {
    try {
      setMyReservations(await fetchMyReservations())
    } catch (e) {
      setError(getErrorMessage(e))
    }
  }, [])

  // 날짜를 빠르게 바꾸면 늦게 온 이전 날짜 응답을 버린다.
  const latestStatusDate = useRef('')
  const loadStatus = useCallback(async (date: string) => {
    if (!date) return
    latestStatusDate.current = date
    try {
      const result = await fetchRoomStatus(date)
      if (latestStatusDate.current !== date) return
      setStatus(result)
      setError('')
    } catch (e) {
      if (latestStatusDate.current !== date) return
      setStatus(null)
      setError(getErrorMessage(e))
    }
  }, [])

  const loadAll = useCallback(async (date: string) => {
    try {
      setAllReservations(await fetchAllReservations(date || undefined))
      setAdminError('')
    } catch (e) {
      setAdminError(getErrorMessage(e))
    }
  }, [])

  useEffect(() => {
    fetchMeetingRooms()
      .then(setRooms)
      .catch((e) => setError(getErrorMessage(e)))
    // eslint-disable-next-line react-hooks/set-state-in-effect
    void loadMine()
  }, [loadMine])

  useEffect(() => {
    // eslint-disable-next-line react-hooks/set-state-in-effect
    void loadStatus(statusDate)
  }, [statusDate, loadStatus])

  useEffect(() => {
    // eslint-disable-next-line react-hooks/set-state-in-effect
    if (isAdmin) void loadAll(adminDate)
  }, [isAdmin, adminDate, loadAll])

  // 예약·변경·취소 뒤에 화면 전체를 최신으로 맞춘다.
  async function refreshAll() {
    await Promise.all([loadMine(), loadStatus(statusDate), isAdmin ? loadAll(adminDate) : null])
  }

  async function handleSearch(event: FormEvent) {
    event.preventDefault()
    setSearchError('')
    setAvailable(null)
    if (!search.date) {
      setSearchError('날짜를 선택해 주세요.')
      return
    }
    try {
      const [result, dayStatus] = await Promise.all([
        fetchAvailableRooms({ ...search, attendees: Number(search.attendees) || 1 }),
        fetchRoomStatus(search.date),
      ])
      setSearchedBlocked(dayStatus.blockedByNotice)
      setSearchedQuery(search)
      setAvailable(result)
    } catch (e) {
      setSearchError(getErrorMessage(e))
    }
  }

  function fillForm(room: MeetingRoom) {
    setEditingId(null)
    setFormError('')
    setForm({ ...searchedQuery, meetingRoom: room.code, reason: '' })
    document.getElementById('meeting-room-form')?.scrollIntoView({ behavior: 'smooth' })
  }

  function startEdit(reservation: Reservation) {
    setEditingId(reservation.id)
    setFormError('')
    setForm({
      meetingRoom: reservation.meetingRoom,
      date: reservation.date,
      startTime: trimSeconds(reservation.startTime),
      endTime: trimSeconds(reservation.endTime),
      attendees: String(reservation.attendees),
      reason: reservation.reason,
    })
    document.getElementById('meeting-room-form')?.scrollIntoView({ behavior: 'smooth' })
  }

  function resetForm() {
    setEditingId(null)
    setFormError('')
    setForm((prev) => ({ ...prev, meetingRoom: '', reason: '' }))
  }

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setFormError('')
    if (!form.meetingRoom || !form.date) {
      setFormError('회의실과 날짜를 선택해 주세요.')
      return
    }
    if (!form.reason.trim()) {
      setFormError('예약 사유를 입력해 주세요.')
      return
    }
    if (form.reason.length > REASON_MAX) {
      setFormError(`예약 사유는 ${REASON_MAX}자 이하여야 합니다.`)
      return
    }
    const request = {
      meetingRoom: form.meetingRoom,
      date: form.date,
      startTime: form.startTime,
      endTime: form.endTime,
      attendees: Number(form.attendees),
      reason: form.reason.trim(),
    }
    setSubmitting(true)
    try {
      if (editingId === null) await createReservation(request)
      else await updateReservation(editingId, request)
      resetForm()
      await refreshAll()
    } catch (e) {
      setFormError(getErrorMessage(e))
    } finally {
      setSubmitting(false)
    }
  }

  async function handleCancel(reservation: Reservation) {
    if (!window.confirm('이 예약을 취소할까요?')) return
    try {
      await cancelReservation(reservation.id)
      setError('')
      if (editingId === reservation.id) resetForm()
      await refreshAll()
    } catch (e) {
      setError(getErrorMessage(e))
    }
  }

  async function handleAdminCancel(reservation: Reservation) {
    if (!window.confirm('이 예약을 강제로 취소할까요?')) return
    try {
      await cancelReservationByAdmin(reservation.id)
      setAdminError('')
      await refreshAll()
    } catch (e) {
      setAdminError(getErrorMessage(e))
    }
  }

  const timeOptions = (options: string[]) =>
    options.map((time) => (
      <option key={time} value={time}>
        {time}
      </option>
    ))

  const roomOptions = rooms.map((room) => (
    <option key={room.code} value={room.code}>
      {room.name} ({room.capacity}명)
    </option>
  ))

  return (
    <>
      <PageHeader title="회의실" description="빈 회의실을 찾아 바로 예약하세요." />
      {error && (
        <p className="meeting-room-page__error" role="alert">
          {error}
        </p>
      )}

      <Card className="meeting-room-page__card">
        <h2 className="meeting-room-page__title">날짜별 현황</h2>
        <div className="meeting-room-page__fields">
          <TextField
            label="날짜"
            type="date"
            value={statusDate}
            onChange={(event) => setStatusDate(event.target.value)}
          />
        </div>
        {status && <MeetingRoomTimeline status={status} />}
      </Card>

      <Card className="meeting-room-page__card">
        <h2 className="meeting-room-page__title">빈 회의실 검색</h2>
        <form className="meeting-room-page__fields" onSubmit={handleSearch}>
          <TextField
            label="날짜"
            type="date"
            value={search.date}
            onChange={(event) => setSearch({ ...search, date: event.target.value })}
          />
          <SelectField
            label="시작 시간"
            value={search.startTime}
            onChange={(startTime) => setSearch({ ...search, startTime })}
          >
            {timeOptions(START_OPTIONS)}
          </SelectField>
          <SelectField
            label="종료 시간"
            value={search.endTime}
            onChange={(endTime) => setSearch({ ...search, endTime })}
          >
            {timeOptions(END_OPTIONS)}
          </SelectField>
          <TextField
            label="참석 인원"
            type="number"
            min={1}
            value={search.attendees}
            onChange={(event) => setSearch({ ...search, attendees: event.target.value })}
          />
          <Button type="submit">검색</Button>
        </form>
        {searchError && (
          <p className="meeting-room-page__error" role="alert">
            {searchError}
          </p>
        )}
        {available && available.length === 0 && (
          <p className="meeting-room-page__empty">
            {searchedBlocked
              ? '회의실 예약이 불가한 날입니다.'
              : '조건에 맞는 빈 회의실이 없습니다. 시간이나 인원을 바꿔 보세요.'}
          </p>
        )}
        {available && available.length > 0 && (
          <ul className="meeting-room-page__results">
            {available.map((room) => (
              <li key={room.code} className="meeting-room-page__result">
                <span>
                  {room.name} ({room.capacity}명)
                </span>
                <Button variant="secondary" onClick={() => fillForm(room)}>
                  예약
                </Button>
              </li>
            ))}
          </ul>
        )}
      </Card>

      <Card className="meeting-room-page__card" id="meeting-room-form">
        <h2 className="meeting-room-page__title">
          {editingId === null ? '예약하기' : '예약 변경'}
        </h2>
        <form className="meeting-room-page__form" onSubmit={handleSubmit}>
          <div className="meeting-room-page__fields">
            <SelectField
              label="회의실"
              value={form.meetingRoom}
              onChange={(meetingRoom) =>
                setForm({ ...form, meetingRoom: meetingRoom as MeetingRoomCode | '' })
              }
            >
              <option value="">선택</option>
              {roomOptions}
            </SelectField>
            <TextField
              label="날짜"
              type="date"
              value={form.date}
              onChange={(event) => setForm({ ...form, date: event.target.value })}
            />
            <SelectField
              label="시작 시간"
              value={form.startTime}
              onChange={(startTime) => setForm({ ...form, startTime })}
            >
              {timeOptions(START_OPTIONS)}
            </SelectField>
            <SelectField
              label="종료 시간"
              value={form.endTime}
              onChange={(endTime) => setForm({ ...form, endTime })}
            >
              {timeOptions(END_OPTIONS)}
            </SelectField>
            <TextField
              label="참석 인원"
              type="number"
              min={1}
              value={form.attendees}
              onChange={(event) => setForm({ ...form, attendees: event.target.value })}
            />
          </div>
          <TextField
            label={`사유 (${form.reason.length}/${REASON_MAX})`}
            value={form.reason}
            maxLength={REASON_MAX}
            placeholder="예: 주간 회의"
            onChange={(event) => setForm({ ...form, reason: event.target.value })}
          />
          {formError && (
            <p className="meeting-room-page__error" role="alert">
              {formError}
            </p>
          )}
          <div className="meeting-room-page__actions">
            <Button type="submit" disabled={submitting}>
              {editingId === null ? '예약' : '변경 저장'}
            </Button>
            {editingId !== null && (
              <Button variant="secondary" onClick={resetForm}>
                변경 취소
              </Button>
            )}
          </div>
        </form>
      </Card>

      <Card className="meeting-room-page__card">
        <h2 className="meeting-room-page__title">내 예약</h2>
        <MeetingRoomReservationTable
          reservations={[...myReservations].sort((a, b) =>
            `${b.date}${b.startTime}`.localeCompare(`${a.date}${a.startTime}`),
          )}
          emptyText="예약 내역이 없습니다."
          onEdit={startEdit}
          onCancel={handleCancel}
        />
      </Card>

      {isAdmin && (
        <Card className="meeting-room-page__card">
          <h2 className="meeting-room-page__title">전체 예약 (관리자)</h2>
          <div className="meeting-room-page__fields">
            <TextField
              label="날짜 (비우면 전체)"
              type="date"
              value={adminDate}
              onChange={(event) => setAdminDate(event.target.value)}
            />
          </div>
          {adminError && (
            <p className="meeting-room-page__error" role="alert">
              {adminError}
            </p>
          )}
          <MeetingRoomReservationTable
            reservations={allReservations}
            emptyText={adminDate ? '이 날짜의 예약이 없습니다.' : '예약 내역이 없습니다.'}
            showUser
            onCancel={handleAdminCancel}
          />
        </Card>
      )}
    </>
  )
}
