package officemate.global.exception;

import org.springframework.http.HttpStatus;

/**
 * 모든 에러 코드가 구현하는 공통 인터페이스.
 *
 * 영역마다 자기 enum 을 만들어 이 인터페이스를 구현한다.
 *   예) CommonErrorCode, DepartmentErrorCode, LeaveErrorCode ...
 * 새 에러는 자기 영역 enum 에 한 줄만 추가하면 된다.
 * 한 파일을 여러 사람이 고치지 않으므로 merge 충돌이 줄어든다.
 *
 * 응답의 code 값은 enum 상수 이름(name())을 그대로 쓴다.
 */
public interface ErrorCode {

    HttpStatus getStatus();

    String getMessage();

    // enum 이 자동으로 구현한다. (예: "DEPARTMENT_NOT_FOUND")
    String name();
}
