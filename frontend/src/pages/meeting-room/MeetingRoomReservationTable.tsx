import type { Reservation } from '../../api/meetingRoom'
import Button from '../../components/Button'
import { canModify, trimSeconds } from './time'

const STATUS_LABEL = { RESERVED: '예약됨', CANCELED: '취소됨' } as const

interface MeetingRoomReservationTableProps {
  reservations: Reservation[]
  emptyText: string
  showUser?: boolean
  onEdit?: (reservation: Reservation) => void
  onCancel: (reservation: Reservation) => void
}

// 내 예약 목록과 관리자 전체 목록이 함께 쓴다.
export default function MeetingRoomReservationTable({
  reservations,
  emptyText,
  showUser = false,
  onEdit,
  onCancel,
}: MeetingRoomReservationTableProps) {
  if (reservations.length === 0) {
    return <p className="meeting-room-page__empty">{emptyText}</p>
  }

  return (
    <div className="meeting-room-page__table-wrap">
      <table className="meeting-room-page__table">
        <thead>
          <tr>
            <th>회의실</th>
            <th>날짜</th>
            <th>시간</th>
            {showUser && <th>예약자</th>}
            <th>인원</th>
            <th>사유</th>
            <th>상태</th>
            <th>관리</th>
          </tr>
        </thead>
        <tbody>
          {reservations.map((reservation) => (
            <tr
              key={reservation.id}
              className={
                reservation.status === 'CANCELED' ? 'meeting-room-page__row--canceled' : undefined
              }
            >
              <td>{reservation.meetingRoomName}</td>
              <td>{reservation.date}</td>
              <td>
                {trimSeconds(reservation.startTime)}~{trimSeconds(reservation.endTime)}
              </td>
              {showUser && <td>{reservation.userName}</td>}
              <td>{reservation.attendees}명</td>
              <td>{reservation.reason}</td>
              <td>{STATUS_LABEL[reservation.status]}</td>
              <td>
                {canModify(reservation) && (
                  <div className="meeting-room-page__actions">
                    {onEdit && (
                      <Button variant="secondary" onClick={() => onEdit(reservation)}>
                        변경
                      </Button>
                    )}
                    <Button variant="secondary" onClick={() => onCancel(reservation)}>
                      취소
                    </Button>
                  </div>
                )}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
