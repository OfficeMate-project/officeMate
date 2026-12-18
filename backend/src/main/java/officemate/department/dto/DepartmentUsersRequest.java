package officemate.department.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.Set;

// 부서 배정 요청. 같은 직원을 두 번 보내도 한 번만 처리하도록 Set 으로 받는다.
public record DepartmentUsersRequest(

        @NotEmpty(message = "부서에 배정할 직원을 한 명 이상 선택해 주세요.")
        Set<@NotNull(message = "직원 id 는 비어 있을 수 없습니다.") Long> userIds
) {
}
