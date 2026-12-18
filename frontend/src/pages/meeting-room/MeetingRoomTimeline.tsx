import type { RoomStatus } from '../../api/meetingRoom'
import { CLOSE_MINUTES, OPEN_MINUTES, STEP, toMinutes, toTimeText, trimSeconds } from './time'

const COLUMNS = (CLOSE_MINUTES - OPEN_MINUTES) / STEP
const HOURS = Array.from({ length: COLUMNS / 2 }, (_, i) => toTimeText(OPEN_MINUTES + i * 60))

interface MeetingRoomTimelineProps {
  status: RoomStatus
}

export default function MeetingRoomTimeline({ status }: MeetingRoomTimelineProps) {
  return (
    <div className="meeting-room-page__timeline">
      {status.blockedByNotice && (
        <p className="meeting-room-page__notice" role="status">
          회의실 예약이 불가한 날입니다.
        </p>
      )}
      <div className="meeting-room-page__timeline-row meeting-room-page__timeline-row--head">
        <span />
        <div className="meeting-room-page__timeline-track">
          {HOURS.map((hour) => (
            <span key={hour} className="meeting-room-page__timeline-hour">
              {hour}
            </span>
          ))}
        </div>
      </div>
      {status.rooms.map((room) => (
        <div key={room.code} className="meeting-room-page__timeline-row">
          <span className="meeting-room-page__timeline-name">
            {room.name}
            <small> ({room.capacity}명)</small>
          </span>
          <div className="meeting-room-page__timeline-track">
            {room.reservations.map((slot) => {
              const start = (toMinutes(slot.startTime) - OPEN_MINUTES) / STEP
              const end = (toMinutes(slot.endTime) - OPEN_MINUTES) / STEP
              return (
                <span
                  key={slot.reservationId}
                  className="meeting-room-page__slot"
                  style={{ gridColumn: `${start + 1} / ${end + 1}` }}
                  title={`${trimSeconds(slot.startTime)}~${trimSeconds(slot.endTime)} ${slot.userName}`}
                >
                  {slot.userName}
                </span>
              )
            })}
          </div>
        </div>
      ))}
    </div>
  )
}
