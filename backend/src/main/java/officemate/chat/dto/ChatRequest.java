package officemate.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChatRequest(
        @NotBlank(message = "질문을 입력해주세요.")
        @Size(max = 300, message = "질문은 {max}자 이하여야 합니다.")
        String question
) {
}
