package officemate.reservation.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import officemate.global.exception.ErrorCode;
import org.springframework.http.HttpStatus;

// 4번 회의실 영역 에러
@Getter
@RequiredArgsConstructor
public enum ReservationErrorCode implements ErrorCode {

    RESERVATION_NOT_FOUND(HttpStatus.NOT_FOUND, "예약을 찾을 수 없습니다."),
    INVALID_TIME_RANGE(HttpStatus.BAD_REQUEST, "종료 시간은 시작 시간보다 늦어야 합니다."),
    OUTSIDE_OPERATING_HOURS(HttpStatus.BAD_REQUEST, "회의실은 09:00 ~ 18:00 사이에만 예약할 수 있습니다."),
    EXCEEDS_MAX_DURATION(HttpStatus.BAD_REQUEST, "회의실은 한 번에 최대 2시간까지 예약할 수 있습니다."),
    EXCEEDS_CAPACITY(HttpStatus.BAD_REQUEST, "참석 인원이 회의실 정원을 넘습니다."),
    PAST_RESERVATION_TIME(HttpStatus.BAD_REQUEST, "지난 시간은 예약할 수 없습니다."),
    RESERVATION_BLOCKED_BY_NOTICE(HttpStatus.CONFLICT, "회의실 예약이 불가한 날입니다."),
    RESERVATION_TIME_CONFLICT(HttpStatus.CONFLICT, "같은 시간에 이미 예약된 회의실입니다."),
    ALREADY_CANCELED(HttpStatus.CONFLICT, "이미 취소된 예약입니다."),
    PAST_RESERVATION_CANCEL(HttpStatus.BAD_REQUEST, "이미 시작했거나 지난 예약은 취소할 수 없습니다."),
    PAST_RESERVATION_CHANGE(HttpStatus.BAD_REQUEST, "이미 시작했거나 지난 예약은 변경할 수 없습니다."),
    NOT_RESERVATION_OWNER(HttpStatus.FORBIDDEN, "본인의 예약만 변경하거나 취소할 수 있습니다."),
    ADMIN_ONLY(HttpStatus.FORBIDDEN, "관리자만 사용할 수 있는 기능입니다.");

    private final HttpStatus status;
    private final String message;
}
