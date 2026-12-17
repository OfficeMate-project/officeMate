package officemate.reservation.tool;

import lombok.RequiredArgsConstructor;
import officemate.global.exception.BusinessException;
import officemate.global.exception.CommonErrorCode;
import officemate.global.security.AuthUser;
import officemate.global.security.SecurityErrorCode;
import officemate.reservation.dto.MeetingRoomResponse;
import officemate.reservation.dto.MeetingRoomStatusResponse;
import officemate.reservation.dto.ReservationResponse;
import officemate.reservation.service.ReservationService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * 4번 회의실 영역의 챗봇 Tool. (6번 ChatService 에서 defaultTools(...) 로 등록한다)
 *
 * 조회만 한다. 예약·취소는 화면에서 하도록 Tool 로 열지 않는다.
 * 로직은 ReservationService 에 그대로 두고, 여기서는 AI 가 넘긴 문자열을 바꿔 전달만 한다.
 * 예외를 던지면 Spring AI 가 예외 메시지를 AI 에게 돌려주고, AI 가 그 내용으로 답한다.
 *
 * "내 예약"은 AI 가 넘긴 값이 아니라 JWT 필터가 넣어 둔 로그인 사용자로 정한다.
 * AI 에게 직원 id 를 받으면 질문만으로 남의 예약을 볼 수 있기 때문이다.
 * ChatClient.call() 은 Tool 을 요청과 같은 스레드에서 실행하므로 SecurityContext 를 읽을 수 있다.
 */
@Component
@RequiredArgsConstructor
public class MeetingRoomTools {

    private final ReservationService reservationService;

    @Tool(description = "조건에 맞는 빈 회의실을 찾는다. 그 시간에 예약이 없고 정원이 참석 인원 이상인 회의실 목록을 돌려준다. "
            + "회의실 예약 불가 공지가 있는 날이면 빈 목록을 돌려준다. "
            + "회의실은 09:00~18:00 사이, 한 번에 최대 2시간까지 예약할 수 있다.")
    public List<MeetingRoomResponse> findAvailableRooms(
            @ToolParam(description = "날짜. yyyy-MM-dd 형식 (예: 2026-12-22)") String date,
            @ToolParam(description = "시작 시간. HH:mm 형식 (예: 14:00)") String startTime,
            @ToolParam(description = "종료 시간. HH:mm 형식 (예: 15:00)") String endTime,
            @ToolParam(description = "참석 인원. 모르면 1", required = false) Integer attendees) {
        int people = (attendees == null || attendees < 1) ? 1 : attendees;
        return reservationService.findAvailableRooms(
                parseDate(date), parseTime(startTime), parseTime(endTime), people);
    }

    @Tool(description = "특정 날짜의 회의실 현황을 조회한다. 회의실(A실 4명, B실 8명, C실 12명)마다 예약된 시간과 예약자 이름이 들어 있다. "
            + "blockedByNotice 가 true 면 회의실 예약 불가 공지가 있는 날이다.")
    public MeetingRoomStatusResponse getRoomStatus(
            @ToolParam(description = "조회할 날짜. yyyy-MM-dd 형식 (예: 2026-12-22)") String date) {
        return reservationService.getRoomStatus(parseDate(date));
    }

    @Tool(description = "지금 질문한 직원 본인의 회의실 예약 목록을 최근 날짜부터 돌려준다. "
            + "status 가 RESERVED 면 확정, CANCELED 면 취소된 예약이다.")
    public List<ReservationResponse> getMyReservations() {
        return reservationService.getMyReservations(currentUserId());
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AuthUser user) {
            return user.id();
        }
        throw new BusinessException(SecurityErrorCode.UNAUTHORIZED);
    }

    private LocalDate parseDate(String date) {
        try {
            return LocalDate.parse(date);
        } catch (DateTimeParseException | NullPointerException e) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT,
                    "날짜는 yyyy-MM-dd 형식이어야 합니다: " + date);
        }
    }

    private LocalTime parseTime(String time) {
        try {
            return LocalTime.parse(time);
        } catch (DateTimeParseException | NullPointerException e) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT,
                    "시간은 HH:mm 형식이어야 합니다: " + time);
        }
    }
}
