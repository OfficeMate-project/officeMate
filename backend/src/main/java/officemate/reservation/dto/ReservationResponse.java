package officemate.reservation.dto;

import officemate.reservation.entity.MeetingRoom;
import officemate.reservation.entity.Reservation;
import officemate.reservation.entity.ReservationStatus;
import officemate.user.entity.User;

import java.time.LocalDate;
import java.time.LocalTime;

// 예약 응답. user 는 LAZY 라서 userName 을 쓰려면 fetch join 으로 조회한 Reservation 을 넘긴다.
public record ReservationResponse(
        Long id,
        MeetingRoom meetingRoom,
        String meetingRoomName,
        LocalDate date,
        LocalTime startTime,
        LocalTime endTime,
        int attendees,
        String reason,
        ReservationStatus status,
        Long userId,
        String userName
) {

    public static ReservationResponse from(Reservation reservation) {
        User user = reservation.getUser();
        return new ReservationResponse(
                reservation.getId(),
                reservation.getMeetingRoom(),
                reservation.getMeetingRoom().getDisplayName(),
                reservation.getReservationDate(),
                reservation.getStartTime(),
                reservation.getEndTime(),
                reservation.getAttendees(),
                reservation.getReason(),
                reservation.getStatus(),
                user.getId(),
                user.getName()
        );
    }
}
