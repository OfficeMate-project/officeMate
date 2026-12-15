package officemate.global.exception;

import lombok.Getter;

/**
 * 비즈니스 규칙 위반 시 던지는 예외.
 *
 * 사용 예)
 *   throw new BusinessException(DepartmentErrorCode.DEPARTMENT_HAS_USERS);
 *   throw new BusinessException(DepartmentErrorCode.DEPARTMENT_NOT_FOUND, "부서를 찾을 수 없습니다. id=" + id);
 *
 * GlobalExceptionHandler 가 받아서 ErrorCode 의 HTTP 상태와 메시지로 응답한다.
 */
@Getter
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }

    // 기본 메시지 대신 상세 메시지를 쓰고 싶을 때
    public BusinessException(ErrorCode errorCode, String detailMessage) {
        super(detailMessage);
        this.errorCode = errorCode;
    }
}
