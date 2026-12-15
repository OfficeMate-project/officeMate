package officemate.user.exception;

import officemate.global.exception.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

// 직원(User) 관련 에러. 1번(인증) 담당과 함께 쓴다.
@Getter
@RequiredArgsConstructor
public enum UserErrorCode implements ErrorCode {

    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "직원을 찾을 수 없습니다.");

    private final HttpStatus status;
    private final String message;
}
