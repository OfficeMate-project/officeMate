package officemate.leave.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import officemate.global.exception.ErrorCode;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum LeaveErrorCode implements ErrorCode {

    LEAVE_NOT_FOUND(
            HttpStatus.NOT_FOUND,
            "휴가 신청 내역을 찾을 수 없습니다."
    ),

    INVALID_LEAVE_DATE(
            HttpStatus.BAD_REQUEST,
            "올바르지 않은 휴가 신청 기간입니다."
    ),

    INVALID_HALF_DAY(
            HttpStatus.BAD_REQUEST,
            "반차는 하루만 신청할 수 있습니다."
    ),

    INSUFFICIENT_LEAVE(
            HttpStatus.BAD_REQUEST,
            "잔여 연차가 부족합니다."
    ),

    LEAVE_OVERLAP(
            HttpStatus.CONFLICT,
            "기간이 겹치는 휴가가 있습니다."
    ),

    LEAVE_BLOCKED(
            HttpStatus.BAD_REQUEST,
            "휴가를 신청할 수 없는 날짜가 포함되어 있습니다."
    ),

    NO_APPROVER(
            HttpStatus.BAD_REQUEST,
            "부서장이 지정되지 않아 휴가를 신청할 수 없습니다."
    ),

    NOT_MANAGER(
            HttpStatus.FORBIDDEN,
            "휴가 승인 또는 반려 권한이 없습니다."
    ),

    LEAVE_ACCESS_DENIED(
            HttpStatus.FORBIDDEN,
            "본인의 휴가 신청 내역만 변경할 수 있습니다."
    ),

    INVALID_LEAVE_STATUS(
            HttpStatus.CONFLICT,
            "현재 상태에서는 휴가를 변경할 수 없습니다."
    );

    private final HttpStatus status;
    private final String message;
}