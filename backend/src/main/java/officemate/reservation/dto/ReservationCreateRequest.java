package officemate.reservation.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import officemate.reservation.entity.MeetingRoom;

import java.time.LocalDate;
import java.time.LocalTime;

// 회의실 예약 요청. 예) { "meetingRoom": "A", "date": "2026-12-18", "startTime": "14:00",
//                       "endTime": "15:00", "attendees": 4, "reason": "주간 회의" }
public record ReservationCreateRequest(

        @NotNull(message = "회의실은 필수입니다.")
        MeetingRoom meetingRoom,

        @NotNull(message = "날짜는 필수입니다.")
        LocalDate date,

        @NotNull(message = "시작 시간은 필수입니다.")
        LocalTime startTime,

        @NotNull(message = "종료 시간은 필수입니다.")
        LocalTime endTime,

        @NotNull(message = "참석 인원은 필수입니다.")
        @Min(value = 1, message = "참석 인원은 1명 이상이어야 합니다.")
        Integer attendees,

        @NotBlank(message = "예약 사유는 필수입니다.")
        @Size(max = 200, message = "예약 사유는 200자 이하여야 합니다.")
        String reason
) {
}
