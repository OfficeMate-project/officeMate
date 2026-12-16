package officemate.leave.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import officemate.user.entity.User;
import officemate.leave.exception.LeaveErrorCode;
import officemate.global.exception.BusinessException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

// 휴가 신청 데이터 DB 저장 Entity

@Entity
@Table(name = "leave_request")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LeaveRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LeaveType leaveType;

    @Column(nullable = false)
    private LocalDate startDate;

    @Column(nullable = false)
    private LocalDate endDate;

    @Column(nullable = false, precision = 5, scale = 1)
    private BigDecimal days;

    @Column(nullable = false, length = 500)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LeaveStatus status;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Version
    private Long version;

    @Builder
    public LeaveRequest(
            User user,
            LeaveType leaveType,
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal days,
            String reason
    ) {
        this.user = user;
        this.leaveType = leaveType;
        this.startDate = startDate;
        this.endDate = endDate;
        this.days = days;
        this.reason = reason;

        // 처음 신청하면 승인 대기 상태
        this.status = LeaveStatus.PENDING;
        this.createdAt = LocalDateTime.now();
    }

    // 승인
    public void approve() {
        validatePending();
        this.status = LeaveStatus.APPROVED;
    }

    // 반려
    public void reject() {
        validatePending();
        this.status = LeaveStatus.REJECTED;
    }

    // 취소
    public void cancel() {
        validatePending();
        this.status = LeaveStatus.CANCELLED;
    }

    // 승인 대기 상태인지 확인
    private void validatePending() {
        if (this.status != LeaveStatus.PENDING) {
            throw new BusinessException(
                    LeaveErrorCode.INVALID_LEAVE_STATUS
            );
        }
    }
}