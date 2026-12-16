package officemate.leave.service;

import lombok.RequiredArgsConstructor;

import officemate.leave.dto.LeaveCreateRequest;
import officemate.leave.dto.LeaveResponse;
import officemate.leave.dto.LeaveBalanceResponse;
import officemate.leave.entity.LeaveRequest;
import officemate.leave.entity.LeaveStatus;
import officemate.leave.entity.LeaveType;
import officemate.leave.exception.LeaveErrorCode;
import officemate.leave.repository.LeaveRequestRepository;

import officemate.user.entity.User;
import officemate.user.exception.UserErrorCode;
import officemate.user.repository.UserRepository;
// import officemate.user.service.UserService;
import officemate.department.entity.Department;
import officemate.department.service.DepartmentService;
import officemate.notice.service.NoticeService;
import officemate.global.exception.BusinessException;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LeaveService {

    private final LeaveRequestRepository leaveRequestRepository;

    // 인증 담당자의 service 구현 후 변경
    private final UserRepository userRepository;

    private final DepartmentService departmentService;
    private final NoticeService noticeService;

    // TODO(UserService): 인증 담당자의 UserService로 변경
    private User findUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(
                        UserErrorCode.USER_NOT_FOUND
                ));
    }

    // =========================================
    // 1. 휴가 신청
    // =========================================

    @Transactional
    public LeaveResponse createLeave(
            Long userId,
            LeaveCreateRequest request
    ) {

        // User user = userService.getUserById(userId);
        User user = findUser(userId);

        // 휴가 일수 계산 및 날짜 검증
        BigDecimal days = calculateDays(request);

        // 소속 부서 및 부서장 존재 확인
        validateApprover(user);

        // 휴가 불가 공지 확인
        validateNotice(request.startDate(), request.endDate());

        // 기존 휴가와 기간 중복 확인
        validateOverlap(
                userId,
                request.startDate(),
                request.endDate()
        );

        // 잔여 연차 확인
        validateBalance(user, days);

        // 휴가 신청 엔티티 생성
        LeaveRequest leave = LeaveRequest.builder()
                .user(user)
                .leaveType(request.leaveType())
                .startDate(request.startDate())
                .endDate(request.endDate())
                .days(days)
                .reason(request.reason().trim())
                .build();

        // DB 저장
        LeaveRequest savedLeave =
                leaveRequestRepository.save(leave);

        return LeaveResponse.from(savedLeave);
    }


    // =========================================
    // 2. 내 휴가 신청 목록 조회
    // =========================================

    public Page<LeaveResponse> getMyLeaves(
            Long userId,
            Pageable pageable
    ) {

        return leaveRequestRepository
                .findByUser_Id(userId, pageable)
                .map(LeaveResponse::from);
    }


    // =========================================
    // 3. 휴가 신청 취소
    // =========================================

    @Transactional
    public LeaveResponse cancelLeave(
            Long userId,
            Long leaveId
    ) {

        LeaveRequest leave = findLeave(leaveId);

        // 본인의 휴가 신청인지 확인
        if (!leave.getUser().getId().equals(userId)) {
            throw new BusinessException(
                    LeaveErrorCode.LEAVE_ACCESS_DENIED
            );
        }

        // PENDING 상태에서만 취소 가능
        leave.cancel();

        return LeaveResponse.from(leave);
    }


    // =========================================
    // 4. 부서장 승인 대기 목록 조회
    // =========================================

    public Page<LeaveResponse> getPendingLeaves(
            Long managerId,
            Pageable pageable
    ) {

        // 부서장인지 확인
        if (!departmentService.isManager(managerId)) {
            throw new BusinessException(
                    LeaveErrorCode.NOT_MANAGER
            );
        }

        // 해당 부서장이 처리할 대기 목록만 조회
        return leaveRequestRepository
                .findPendingByManagerId(
                        managerId,
                        LeaveStatus.PENDING,
                        pageable
                )
                .map(LeaveResponse::from);
    }


    // =========================================
    // 5. 휴가 승인
    // =========================================

    @Transactional
    public LeaveResponse approveLeave(
            Long managerId,
            Long leaveId
    ) {

        LeaveRequest leave = findLeave(leaveId);

        // 같은 부서의 부서장인지 확인
        validateManager(leave, managerId);

        // 승인 대기 상태인지 확인
        if (leave.getStatus() != LeaveStatus.PENDING) {
            throw new BusinessException(
                    LeaveErrorCode.INVALID_LEAVE_STATUS
            );
        }

        // 승인 시점에도 잔여 연차를 다시 확인
        validateBalance(
                leave.getUser(),
                leave.getDays()
        );

        // 승인 처리
        leave.approve();

        return LeaveResponse.from(leave);
    }


    // =========================================
    // 6. 휴가 반려
    // =========================================

    @Transactional
    public LeaveResponse rejectLeave(
            Long managerId,
            Long leaveId
    ) {

        LeaveRequest leave = findLeave(leaveId);

        // 같은 부서의 부서장인지 확인
        validateManager(leave, managerId);

        // 반려 처리
        leave.reject();

        return LeaveResponse.from(leave);
    }


    // =========================================
    // 7. 내 잔여 연차 조회
    // =========================================

    public LeaveBalanceResponse getLeaveBalance(Long userId) {

        //User user = userService.getUserById(userId);
        User user = findUser(userId);

        BigDecimal totalDays = user.getAnnualLeave();

        BigDecimal usedDays =
                leaveRequestRepository.sumDaysByUserIdAndStatus(
                        userId,
                        LeaveStatus.APPROVED
                );

        BigDecimal remainingDays = totalDays.subtract(usedDays);

        return new LeaveBalanceResponse(
                totalDays,
                usedDays,
                remainingDays
        );
    }


    // =========================================
    // 8. 챗봇에게 제공할 잔여 연차 조회 메서드
    // =========================================

    public BigDecimal getRemainingLeave(Long userId) {

        return getLeaveBalance(userId).remainingDays();
    }


    // =========================================
    // 내부 공통 메서드
    // =========================================

    // 휴가 엔티티 조회
    private LeaveRequest findLeave(Long leaveId) {

        return leaveRequestRepository.findById(leaveId)
                .orElseThrow(() -> new BusinessException(
                        LeaveErrorCode.LEAVE_NOT_FOUND
                ));
    }


    // 휴가 일수 계산
    private BigDecimal calculateDays(
            LeaveCreateRequest request
    ) {

        LocalDate startDate = request.startDate();
        LocalDate endDate = request.endDate();

        // 종료일이 시작일보다 빠르거나
        // 시작일이 과거 날짜일 경우
        if (endDate.isBefore(startDate)
                || startDate.isBefore(LocalDate.now())) {

            throw new BusinessException(
                    LeaveErrorCode.INVALID_LEAVE_DATE
            );
        }

        // 반차인 경우
        if (request.leaveType() == LeaveType.HALF_DAY) {

            // 반차는 하루만 신청 가능
            if (!startDate.equals(endDate)) {
                throw new BusinessException(
                        LeaveErrorCode.INVALID_HALF_DAY
                );
            }

            return new BigDecimal("0.5");
        }

        // 연차인 경우 시작일과 종료일을 포함하여 계산
        long days =
                ChronoUnit.DAYS.between(startDate, endDate) + 1;

        return BigDecimal.valueOf(days);
    }


    // 소속 부서 및 부서장 존재 여부 확인
    private void validateApprover(User user) {

        Department department = user.getDepartment();

        if (department == null
                || department.getManager() == null) {

            throw new BusinessException(
                    LeaveErrorCode.NO_APPROVER
            );
        }
    }


    // 휴가 불가 공지 확인
    private void validateNotice(
            LocalDate startDate,
            LocalDate endDate
    ) {

        if (noticeService.isLeaveBlocked(startDate, endDate)) {

            throw new BusinessException(
                    LeaveErrorCode.LEAVE_BLOCKED
            );
        }
    }


    // 휴가 기간 중복 검사
    private void validateOverlap(
            Long userId,
            LocalDate startDate,
            LocalDate endDate
    ) {

        List<LeaveStatus> activeStatuses = List.of(
                LeaveStatus.PENDING,
                LeaveStatus.APPROVED
        );

        boolean duplicated = leaveRequestRepository
                .existsByUser_IdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                        userId,
                        activeStatuses,
                        endDate,
                        startDate
                );

        if (duplicated) {
            throw new BusinessException(
                    LeaveErrorCode.LEAVE_OVERLAP
            );
        }
    }


    // 잔여 연차 검증
    private void validateBalance(
            User user,
            BigDecimal requestedDays
    ) {

        BigDecimal usedDays =
                leaveRequestRepository.sumDaysByUserIdAndStatus(
                        user.getId(),
                        LeaveStatus.APPROVED
                );

        BigDecimal remainingDays =
                user.getAnnualLeave().subtract(usedDays);

        // 신청 일수가 잔여 연차보다 많으면 예외
        if (requestedDays.compareTo(remainingDays) > 0) {

            throw new BusinessException(
                    LeaveErrorCode.INSUFFICIENT_LEAVE
            );
        }
    }


    // 같은 부서의 부서장이 맞는지 확인
    private void validateManager(
            LeaveRequest leave,
            Long managerId
    ) {

        Department department =
                leave.getUser().getDepartment();

        if (department == null
                || department.getManager() == null
                || !department.getManager().getId().equals(managerId)) {

            throw new BusinessException(
                    LeaveErrorCode.NOT_MANAGER
            );
        }
    }
}