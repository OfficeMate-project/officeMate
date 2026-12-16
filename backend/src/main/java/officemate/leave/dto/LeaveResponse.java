package officemate.leave.dto;

import officemate.leave.entity.LeaveRequest;
import officemate.leave.entity.LeaveStatus;
import officemate.leave.entity.LeaveType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record LeaveResponse(

        Long id,
        Long userId,
        String userName,
        LeaveType leaveType,
        LocalDate startDate,
        LocalDate endDate,
        BigDecimal days,
        String reason,
        LeaveStatus status,
        LocalDateTime createdAt

) {

    public static LeaveResponse from(LeaveRequest leave) {

        return new LeaveResponse(
                leave.getId(),
                leave.getUser().getId(),
                leave.getUser().getName(),
                leave.getLeaveType(),
                leave.getStartDate(),
                leave.getEndDate(),
                leave.getDays(),
                leave.getReason(),
                leave.getStatus(),
                leave.getCreatedAt()
        );
    }
}