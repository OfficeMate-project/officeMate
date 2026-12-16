package officemate.reservation.dto;

import officemate.reservation.entity.MeetingRoom;
import officemate.reservation.entity.Reservation;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

// 날짜별 회의실 현황. 회의실마다 그날 확정 예약을 시간순으로 보여 준다.
// blockedByNotice 가 true 면 회의실 불가 공지가 있는 날이라 새 예약을 할 수 없다.
public record MeetingRoomStatusResponse(
        LocalDate date,
        boolean blockedByNotice,
        List<RoomSchedule> rooms
) {

    public record RoomSchedule(
            MeetingRoom code,
            String name,
            int capacity,
            List<TimeSlot> reservations
    ) {
    }

    // 다른 직원 예약도 보이므로 사유와 인원은 빼고 시간과 예약자만 보여 준다.
    public record TimeSlot(
            Long reservationId,
            LocalTime startTime,
            LocalTime endTime,
            String userName
    ) {

        public static TimeSlot from(Reservation reservation) {
            return new TimeSlot(reservation.getId(), reservation.getStartTime(),
                    reservation.getEndTime(), reservation.getUser().getName());
        }
    }
}
