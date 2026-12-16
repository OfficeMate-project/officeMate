package officemate.leave.dto;

import officemate.leave.entity.LeaveType;
import jakarta.validation.constraints.*;

import java.time.LocalDate;

// 휴가 신청 시 전달하는 데이터
public record LeaveCreateRequest(

        @NotNull
        LeaveType leaveType,

        @NotNull
        @FutureOrPresent
        LocalDate startDate,

        @NotNull
        @FutureOrPresent
        LocalDate endDate,

        @NotBlank
        @Size(max = 500)
        String reason

) {}