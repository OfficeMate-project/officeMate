package officemate.leave.repository;

import officemate.leave.entity.LeaveRequest;
import officemate.leave.entity.LeaveStatus;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;

public interface LeaveRequestRepository
        extends JpaRepository<LeaveRequest, Long> {

    // 1. 본인의 휴가 신청 목록 조회
    @EntityGraph(attributePaths = "user")
    Page<LeaveRequest> findByUser_Id(
            Long userId,
            Pageable pageable
    );

    // 2. 부서장의 휴가 승인 대기 목록 조회
    @EntityGraph(attributePaths = "user")
    @Query("""
            SELECT lr
            FROM LeaveRequest lr
            WHERE lr.user.department.manager.id = :managerId
            AND lr.status = :status
            """)
    Page<LeaveRequest> findPendingByManagerId(
            @Param("managerId") Long managerId,
            @Param("status") LeaveStatus status,
            Pageable pageable
    );

    // 3. 직원의 승인된 휴가 사용 일수 합계
    @Query("""
            SELECT COALESCE(SUM(lr.days), 0)
            FROM LeaveRequest lr
            WHERE lr.user.id = :userId
            AND lr.status = :status
            """)
    BigDecimal sumDaysByUserIdAndStatus(
            @Param("userId") Long userId,
            @Param("status") LeaveStatus status
    );

    // 4. 기존 휴가와 신청 기간이 겹치는지 확인
    boolean existsByUser_IdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
            Long userId,
            Collection<LeaveStatus> statuses,
            LocalDate endDate,
            LocalDate startDate
    );
}