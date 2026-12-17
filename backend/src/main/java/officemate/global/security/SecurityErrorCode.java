package officemate.global.security;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import officemate.global.exception.ErrorCode;
import org.springframework.http.HttpStatus;

// 인증·권한 에러. 프론트는 401 이면 로그인 화면으로, 403 이면 "권한 없음"을 보여 준다.
@Getter
@RequiredArgsConstructor
public enum SecurityErrorCode implements ErrorCode {

    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다."),
    INVALID_TOKEN(HttpStatus.UNAUTHORIZED, "토큰이 유효하지 않거나 만료되었습니다. 다시 로그인하세요."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "권한이 없습니다.");

    private final HttpStatus status;
    private final String message;
}
