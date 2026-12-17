package officemate.notice.tool;

import lombok.RequiredArgsConstructor;
import officemate.global.exception.BusinessException;
import officemate.global.exception.CommonErrorCode;
import officemate.notice.dto.NoticeResponse;
import officemate.notice.service.NoticeService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * 2번 공지 영역의 챗봇 Tool. (6번 ChatService 에서 defaultTools(...) 로 등록한다)
 *
 * AI 는 @Tool 의 description 을 보고 어떤 Tool 을 부를지 고른다.
 * 로직은 NoticeService 에 그대로 두고, 여기서는 AI 가 넘긴 값을 바꿔 전달만 한다.
 * 예외를 던지면 Spring AI 가 예외 메시지를 AI 에게 돌려주고, AI 가 그 내용으로 답한다.
 */
@Component
@RequiredArgsConstructor
public class NoticeTools {

    private final NoticeService noticeService;

    // 날짜를 LocalDate 가 아닌 String 으로 받는 이유: AI 는 JSON 문자열로 값을 넘기므로 형식을 직접 확인하는 편이 안전하다.
    @Tool(description = "특정 날짜의 회사 공지를 조회한다. 공지가 없으면 빈 목록을 돌려준다. "
            + "각 공지에는 그날 휴가 신청 불가(blockLeave), 회의실 예약 불가(blockReservation) 여부가 들어 있다.")
    public List<NoticeResponse> getNotices(
            @ToolParam(description = "조회할 날짜. yyyy-MM-dd 형식 (예: 2026-12-23)") String date) {
        return noticeService.getNotices(parseDate(date));
    }

    private LocalDate parseDate(String date) {
        try {
            return LocalDate.parse(date);
        } catch (DateTimeParseException | NullPointerException e) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT,
                    "날짜는 yyyy-MM-dd 형식이어야 합니다: " + date);
        }
    }
}
