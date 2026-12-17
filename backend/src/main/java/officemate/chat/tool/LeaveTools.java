package officemate.chat.tool;

import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;
import officemate.leave.service.LeaveService;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LeaveTools {
    public static final String USER_ID = "authenticatedUserId";
    private final LeaveService leaveService;

    @Tool(description = "로그인한 본인의 현재 잔여 연차를 일 단위로 조회한다. 다른 직원의 연차는 조회할 수 없다.")
    public BigDecimal getMyRemainingLeave(ToolContext context) {
        // ToolContext는 모델이 생성하는 인자와 분리된 서버 측 요청 정보다.
        if (context == null || !(context.getContext().get(USER_ID) instanceof Long userId)) {
            throw new AccessDeniedException("로그인 정보가 필요합니다.");
        }
        return leaveService.getRemainingLeave(userId);
    }
}
