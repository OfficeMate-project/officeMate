package officemate.dto.department;

import jakarta.validation.constraints.NotNull;

// 부서장 지정 요청
public record ManagerAssignRequest(

        @NotNull(message = "부서장으로 지정할 직원 id 는 필수입니다.")
        Long userId
) {
}
