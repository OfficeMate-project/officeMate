package officemate.global.exception;

import org.springframework.validation.BindingResult;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 모든 에러 응답의 공통 형식.
 *
 * {
 *   "status": 409,
 *   "code": "DEPARTMENT_HAS_USERS",
 *   "message": "직원이 있는 부서는 삭제할 수 없습니다.",
 *   "errors": [],
 *   "timestamp": "2026-12-15T17:30:00"
 * }
 *
 * errors 는 @Valid 검증 실패 시 필드별 오류를 담는다.
 */
public record ErrorResponse(
        int status,
        String code,
        String message,
        List<FieldError> errors,
        LocalDateTime timestamp
) {

    public record FieldError(String field, Object rejectedValue, String reason) {
    }

    public static ErrorResponse of(ErrorCode errorCode) {
        return of(errorCode, errorCode.getMessage());
    }

    public static ErrorResponse of(ErrorCode errorCode, String message) {
        return new ErrorResponse(
                errorCode.getStatus().value(),
                errorCode.name(),
                message,
                List.of(),
                LocalDateTime.now()
        );
    }

    public static ErrorResponse of(ErrorCode errorCode, BindingResult bindingResult) {
        List<FieldError> fieldErrors = bindingResult.getFieldErrors().stream()
                .map(e -> new FieldError(e.getField(), e.getRejectedValue(), e.getDefaultMessage()))
                .toList();
        return new ErrorResponse(
                errorCode.getStatus().value(),
                errorCode.name(),
                errorCode.getMessage(),
                fieldErrors,
                LocalDateTime.now()
        );
    }
}
