package officemate.leave.dto;

import java.math.BigDecimal;

// 직원 전체 연차, 사용 연차, 잔여 연차 반환 DTO
public record LeaveBalanceResponse(
        BigDecimal totalDays,
        BigDecimal usedDays,
        BigDecimal remainingDays
) {}