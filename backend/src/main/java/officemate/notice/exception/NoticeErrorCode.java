package officemate.notice.exception;

import officemate.global.exception.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

// 2번 공지 영역 에러
@Getter
@RequiredArgsConstructor
public enum NoticeErrorCode implements ErrorCode {

    NOTICE_NOT_FOUND(HttpStatus.NOT_FOUND, "공지를 찾을 수 없습니다."),
    PAST_NOTICE_DATE(HttpStatus.BAD_REQUEST, "지난 날짜에는 공지를 등록할 수 없습니다.");

    private final HttpStatus status;
    private final String message;
}
