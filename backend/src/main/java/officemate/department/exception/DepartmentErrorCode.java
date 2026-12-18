package officemate.department.exception;

import officemate.global.exception.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

// 2번 조직·직원 영역 에러
@Getter
@RequiredArgsConstructor
public enum DepartmentErrorCode implements ErrorCode {

    DEPARTMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "부서를 찾을 수 없습니다."),
    DUPLICATE_DEPARTMENT_NAME(HttpStatus.CONFLICT, "이미 존재하는 부서 이름입니다."),
    DEPARTMENT_HAS_USERS(HttpStatus.CONFLICT, "직원이 있는 부서는 삭제할 수 없습니다."),
    MANAGER_NOT_IN_DEPARTMENT(HttpStatus.BAD_REQUEST, "부서장은 해당 부서 소속 직원이어야 합니다."),
    USER_ALREADY_IN_DEPARTMENT(HttpStatus.CONFLICT, "이미 부서가 있는 직원이 포함되어 있습니다. 먼저 부서를 해제해 주세요."),
    MANAGER_CANNOT_LEAVE_DEPARTMENT(HttpStatus.CONFLICT, "부서장은 부서를 해제할 수 없습니다. 부서장을 먼저 해제해 주세요.");

    private final HttpStatus status;
    private final String message;
}
