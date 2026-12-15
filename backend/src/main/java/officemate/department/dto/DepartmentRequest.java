package officemate.department.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// 부서 생성·수정 요청 (필드가 같아서 하나로 함께 쓴다)
public record DepartmentRequest(

        @NotBlank(message = "부서 이름은 필수입니다.")
        @Size(max = 50, message = "부서 이름은 50자 이하여야 합니다.")
        String name,

        @Size(max = 20, message = "연락처는 20자 이하여야 합니다.")
        String phone
) {
}
