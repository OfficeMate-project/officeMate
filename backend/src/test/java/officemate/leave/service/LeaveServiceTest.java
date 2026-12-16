package officemate.leave.service;

import officemate.leave.dto.LeaveCreateRequest;
import officemate.leave.dto.LeaveResponse;
import officemate.leave.dto.LeaveBalanceResponse;
import officemate.leave.entity.LeaveRequest;
import officemate.leave.entity.LeaveStatus;
import officemate.leave.entity.LeaveType;
import officemate.leave.exception.LeaveErrorCode;
import officemate.leave.repository.LeaveRequestRepository;

import officemate.department.entity.Department;
import officemate.department.service.DepartmentService;
import officemate.notice.service.NoticeService;
import officemate.user.entity.User;
import officemate.user.repository.UserRepository;
// import officemate.user.service.UserService;
import officemate.global.exception.BusinessException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LeaveServiceTest {

    @Mock
    private LeaveRequestRepository leaveRequestRepository;

    @Mock
    // private UserService userService;
    private UserRepository userRepository;

    @Mock
    private DepartmentService departmentService;

    @Mock
    private NoticeService noticeService;

    @InjectMocks
    private LeaveService leaveService;

    private User employee;
    private User manager;
    private Department department;

    private LocalDate startDate;
    private LocalDate endDate;


    @BeforeEach
    void setUp() {

        employee = mock(User.class);
        manager = mock(User.class);
        department = mock(Department.class);

        // 문서에 정의된 초기 데이터 기준
        // 일반 직원: 정민재(8)
        // 개발팀 부서장: 홍길동(6)

        lenient().when(employee.getId()).thenReturn(8L);
        lenient().when(employee.getName()).thenReturn("정민재");

        lenient().when(employee.getAnnualLeave())
                .thenReturn(new BigDecimal("15.0"));

        lenient().when(employee.getDepartment())
                .thenReturn(department);

        lenient().when(department.getManager())
                .thenReturn(manager);

        lenient().when(manager.getId()).thenReturn(6L);

        // 테스트를 언제 실행하더라도 미래 날짜 사용
        startDate = LocalDate.now().plusDays(3);
        endDate = startDate.plusDays(1);
    }


    // =========================================
    // 1. 정상적인 연차 신청
    // =========================================

    @Test
    @DisplayName("연차를 정상적으로 신청하면 PENDING 상태로 저장된다")
    void createAnnualLeaveSuccess() {

        LeaveCreateRequest request = new LeaveCreateRequest(
                LeaveType.ANNUAL,
                startDate,
                endDate,
                "가족 여행"
        );

        when(userRepository.findById(8L))
                .thenReturn(Optional.of(employee));

        when(leaveRequestRepository.sumDaysByUserIdAndStatus(
                8L, LeaveStatus.APPROVED))
                .thenReturn(BigDecimal.ZERO);

        when(leaveRequestRepository.save(any(LeaveRequest.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        LeaveResponse response =
                leaveService.createLeave(8L, request);

        assertEquals(LeaveStatus.PENDING, response.status());

        assertEquals(
                0,
                new BigDecimal("2.0").compareTo(response.days())
        );

        assertEquals("가족 여행", response.reason());

        verify(leaveRequestRepository)
                .save(any(LeaveRequest.class));
    }


    // =========================================
    // 2. 정상적인 반차 신청
    // =========================================

    @Test
    @DisplayName("반차는 0.5일로 계산된다")
    void createHalfDayLeaveSuccess() {

        LeaveCreateRequest request = new LeaveCreateRequest(
                LeaveType.HALF_DAY,
                startDate,
                startDate,
                "개인 일정"
        );

        when(userRepository.findById(8L))
                .thenReturn(Optional.of(employee));

        when(leaveRequestRepository.sumDaysByUserIdAndStatus(
                8L, LeaveStatus.APPROVED))
                .thenReturn(BigDecimal.ZERO);

        when(leaveRequestRepository.save(any(LeaveRequest.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        LeaveResponse response =
                leaveService.createLeave(8L, request);

        assertEquals(
                0,
                new BigDecimal("0.5").compareTo(response.days())
        );

        assertEquals(LeaveStatus.PENDING, response.status());
    }


    // =========================================
    // 3. 잘못된 휴가 신청 기간
    // =========================================

    @Test
    @DisplayName("종료일이 시작일보다 빠르면 신청에 실패한다")
    void createLeaveWithInvalidDate() {

        LeaveCreateRequest request = new LeaveCreateRequest(
                LeaveType.ANNUAL,
                endDate,
                startDate,
                "개인 일정"
        );

        when(userRepository.findById(8L))
                .thenReturn(Optional.of(employee));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> leaveService.createLeave(8L, request)
        );

        assertEquals(
                LeaveErrorCode.INVALID_LEAVE_DATE.getMessage(),
                exception.getMessage()
        );

        verify(leaveRequestRepository, never())
                .save(any(LeaveRequest.class));
    }


    // =========================================
    // 4. 여러 날짜의 반차 신청
    // =========================================

    @Test
    @DisplayName("반차를 이틀 이상 신청하면 실패한다")
    void createInvalidHalfDayLeave() {

        LeaveCreateRequest request = new LeaveCreateRequest(
                LeaveType.HALF_DAY,
                startDate,
                endDate,
                "개인 일정"
        );

        when(userRepository.findById(8L))
                .thenReturn(Optional.of(employee));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> leaveService.createLeave(8L, request)
        );

        assertEquals(
                LeaveErrorCode.INVALID_HALF_DAY.getMessage(),
                exception.getMessage()
        );
    }


    // =========================================
    // 5. 잔여 연차 부족
    // =========================================

    @Test
    @DisplayName("잔여 연차보다 많은 일수를 신청하면 실패한다")
    void createLeaveWithInsufficientBalance() {

        LeaveCreateRequest request = new LeaveCreateRequest(
                LeaveType.ANNUAL,
                startDate,
                endDate,
                "가족 여행"
        );

        when(userRepository.findById(8L))
                .thenReturn(Optional.of(employee));

        // 15일 중 14.5일 사용 → 잔여 0.5일
        when(leaveRequestRepository.sumDaysByUserIdAndStatus(
                8L, LeaveStatus.APPROVED))
                .thenReturn(new BigDecimal("14.5"));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> leaveService.createLeave(8L, request)
        );

        assertEquals(
                LeaveErrorCode.INSUFFICIENT_LEAVE.getMessage(),
                exception.getMessage()
        );

        verify(leaveRequestRepository, never())
                .save(any(LeaveRequest.class));
    }


    // =========================================
    // 6. 휴가 기간 중복
    // =========================================

    @Test
    @DisplayName("기존 휴가와 기간이 겹치면 신청에 실패한다")
    void createOverlappingLeave() {

        LeaveCreateRequest request = new LeaveCreateRequest(
                LeaveType.ANNUAL,
                startDate,
                endDate,
                "개인 일정"
        );

        when(userRepository.findById(8L))
                .thenReturn(Optional.of(employee));
        when(leaveRequestRepository
                .existsByUser_IdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                        8L,
                        List.of(
                                LeaveStatus.PENDING,
                                LeaveStatus.APPROVED
                        ),
                        endDate,
                        startDate
                ))
                .thenReturn(true);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> leaveService.createLeave(8L, request)
        );

        assertEquals(
                LeaveErrorCode.LEAVE_OVERLAP.getMessage(),
                exception.getMessage()
        );
    }


    // =========================================
    // 7. 휴가 불가 공지가 있는 경우
    // =========================================

    @Test
    @DisplayName("휴가 불가 공지가 포함된 날짜는 신청할 수 없다")
    void createBlockedLeave() {

        LeaveCreateRequest request = new LeaveCreateRequest(
                LeaveType.ANNUAL,
                startDate,
                endDate,
                "개인 일정"
        );

        when(userRepository.findById(8L))
                .thenReturn(Optional.of(employee));

        when(noticeService.isLeaveBlocked(startDate, endDate))
                .thenReturn(true);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> leaveService.createLeave(8L, request)
        );

        assertEquals(
                LeaveErrorCode.LEAVE_BLOCKED.getMessage(),
                exception.getMessage()
        );
    }


    // =========================================
    // 8. 소속 부서가 없는 경우
    // =========================================

    @Test
    @DisplayName("소속 부서가 없는 직원은 휴가를 신청할 수 없다")
    void createLeaveWithoutDepartment() {

        LeaveCreateRequest request = new LeaveCreateRequest(
                LeaveType.ANNUAL,
                startDate,
                endDate,
                "개인 일정"
        );

        when(userRepository.findById(8L))
                .thenReturn(Optional.of(employee));

        when(employee.getDepartment()).thenReturn(null);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> leaveService.createLeave(8L, request)
        );

        assertEquals(
                LeaveErrorCode.NO_APPROVER.getMessage(),
                exception.getMessage()
        );
    }


    // =========================================
    // 9. 부서장이 없는 경우
    // =========================================

    @Test
    @DisplayName("부서장이 없는 부서의 직원은 휴가를 신청할 수 없다")
    void createLeaveWithoutManager() {

        LeaveCreateRequest request = new LeaveCreateRequest(
                LeaveType.ANNUAL,
                startDate,
                endDate,
                "개인 일정"
        );

        when(userRepository.findById(8L))
                .thenReturn(Optional.of(employee));

        when(department.getManager()).thenReturn(null);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> leaveService.createLeave(8L, request)
        );

        assertEquals(
                LeaveErrorCode.NO_APPROVER.getMessage(),
                exception.getMessage()
        );
    }


    // =========================================
    // 10. 같은 부서 부서장의 휴가 승인
    // =========================================

    @Test
    @DisplayName("같은 부서의 부서장은 휴가를 승인할 수 있다")
    void approveLeaveSuccess() {

        LeaveRequest leave = createPendingLeave();

        when(leaveRequestRepository.findById(1L))
                .thenReturn(Optional.of(leave));

        when(leaveRequestRepository.sumDaysByUserIdAndStatus(
                8L, LeaveStatus.APPROVED))
                .thenReturn(BigDecimal.ZERO);

        LeaveResponse response =
                leaveService.approveLeave(6L, 1L);

        assertEquals(
                LeaveStatus.APPROVED,
                response.status()
        );

        assertEquals(
                LeaveStatus.APPROVED,
                leave.getStatus()
        );
    }


    // =========================================
    // 11. 다른 직원의 승인 시도
    // =========================================

    @Test
    @DisplayName("해당 부서장이 아닌 직원은 휴가를 승인할 수 없다")
    void approveLeaveWithoutPermission() {

        LeaveRequest leave = createPendingLeave();

        when(leaveRequestRepository.findById(1L))
                .thenReturn(Optional.of(leave));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> leaveService.approveLeave(4L, 1L)
        );

        assertEquals(
                LeaveErrorCode.NOT_MANAGER.getMessage(),
                exception.getMessage()
        );

        assertEquals(
                LeaveStatus.PENDING,
                leave.getStatus()
        );
    }


    // =========================================
    // 12. 승인 시점에 잔여 연차 부족
    // =========================================

    @Test
    @DisplayName("승인 시점에도 잔여 연차가 부족하면 승인할 수 없다")
    void approveLeaveWithInsufficientBalance() {

        LeaveRequest leave = createPendingLeave();

        when(leaveRequestRepository.findById(1L))
                .thenReturn(Optional.of(leave));

        when(leaveRequestRepository.sumDaysByUserIdAndStatus(
                8L, LeaveStatus.APPROVED))
                .thenReturn(new BigDecimal("14.5"));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> leaveService.approveLeave(6L, 1L)
        );

        assertEquals(
                LeaveErrorCode.INSUFFICIENT_LEAVE.getMessage(),
                exception.getMessage()
        );

        assertEquals(
                LeaveStatus.PENDING,
                leave.getStatus()
        );
    }


    // =========================================
    // 13. 휴가 반려
    // =========================================

    @Test
    @DisplayName("같은 부서의 부서장은 휴가를 반려할 수 있다")
    void rejectLeaveSuccess() {

        LeaveRequest leave = createPendingLeave();

        when(leaveRequestRepository.findById(1L))
                .thenReturn(Optional.of(leave));

        LeaveResponse response =
                leaveService.rejectLeave(6L, 1L);

        assertEquals(
                LeaveStatus.REJECTED,
                response.status()
        );
    }


    // =========================================
    // 14. 본인의 휴가 신청 취소
    // =========================================

    @Test
    @DisplayName("본인의 승인 대기 중인 휴가는 취소할 수 있다")
    void cancelLeaveSuccess() {

        LeaveRequest leave = createPendingLeave();

        when(leaveRequestRepository.findById(1L))
                .thenReturn(Optional.of(leave));

        LeaveResponse response =
                leaveService.cancelLeave(8L, 1L);

        assertEquals(
                LeaveStatus.CANCELLED,
                response.status()
        );
    }


    // =========================================
    // 15. 이미 승인된 휴가 취소 불가
    // =========================================

    @Test
    @DisplayName("이미 승인된 휴가는 취소할 수 없다")
    void cancelApprovedLeave() {

        LeaveRequest leave = createPendingLeave();
        leave.approve();

        when(leaveRequestRepository.findById(1L))
                .thenReturn(Optional.of(leave));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> leaveService.cancelLeave(8L, 1L)
        );

        assertEquals(
                LeaveErrorCode.INVALID_LEAVE_STATUS.getMessage(),
                exception.getMessage()
        );

        assertEquals(
                LeaveStatus.APPROVED,
                leave.getStatus()
        );
    }


    // =========================================
    // 16. 다른 직원의 휴가 취소 시도
    // =========================================

    @Test
    @DisplayName("다른 직원의 휴가는 취소할 수 없다")
    void cancelOtherUserLeave() {

        LeaveRequest leave = createPendingLeave();

        when(leaveRequestRepository.findById(1L))
                .thenReturn(Optional.of(leave));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> leaveService.cancelLeave(7L, 1L)
        );

        assertEquals(
                LeaveErrorCode.LEAVE_ACCESS_DENIED.getMessage(),
                exception.getMessage()
        );
    }


    // =========================================
    // 17. 잔여 연차 조회
    // =========================================

    @Test
    @DisplayName("전체 연차에서 승인된 사용 일수를 빼서 잔여 연차를 계산한다")
    void getLeaveBalanceSuccess() {

        when(userRepository.findById(8L))
                .thenReturn(Optional.of(employee));;

        when(leaveRequestRepository.sumDaysByUserIdAndStatus(
                8L, LeaveStatus.APPROVED))
                .thenReturn(new BigDecimal("3.5"));

        LeaveBalanceResponse response =
                leaveService.getLeaveBalance(8L);

        assertEquals(
                0,
                new BigDecimal("15.0").compareTo(response.totalDays())
        );

        assertEquals(
                0,
                new BigDecimal("3.5").compareTo(response.usedDays())
        );

        assertEquals(
                0,
                new BigDecimal("11.5").compareTo(response.remainingDays())
        );
    }


    // =========================================
    // 18. 일반 직원의 승인 목록 조회 실패
    // =========================================

    @Test
    @DisplayName("일반 직원은 부서장 승인 대기 목록을 조회할 수 없다")
    void getPendingLeavesWithoutPermission() {

        when(departmentService.isManager(8L))
                .thenReturn(false);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> leaveService.getPendingLeaves(
                        8L,
                        PageRequest.of(0, 10)
                )
        );

        assertEquals(
                LeaveErrorCode.NOT_MANAGER.getMessage(),
                exception.getMessage()
        );

        verify(leaveRequestRepository, never())
                .findPendingByManagerId(
                        anyLong(),
                        any(LeaveStatus.class),
                        any(PageRequest.class)
                );
    }


    // =========================================
    // 19. 내 휴가 신청 목록 조회
    // =========================================

    @Test
    @DisplayName("내 휴가 목록을 페이징하여 조회할 수 있다")
    void getMyLeavesSuccess() {

        PageRequest pageable = PageRequest.of(0, 10);

        when(leaveRequestRepository.findByUser_Id(
                8L, pageable))
                .thenReturn(Page.empty(pageable));

        Page<LeaveResponse> response =
                leaveService.getMyLeaves(8L, pageable);

        assertTrue(response.isEmpty());

        verify(leaveRequestRepository)
                .findByUser_Id(8L, pageable);
    }


    // =========================================
    // 20. 부서장 승인 대기 목록 조회
    // =========================================

    @Test
    @DisplayName("부서장은 자신의 부서 승인 대기 목록을 조회할 수 있다")
    void getPendingLeavesSuccess() {

        PageRequest pageable = PageRequest.of(0, 10);

        when(departmentService.isManager(6L))
                .thenReturn(true);

        when(leaveRequestRepository.findPendingByManagerId(
                6L,
                LeaveStatus.PENDING,
                pageable
        )).thenReturn(Page.empty(pageable));

        Page<LeaveResponse> response =
                leaveService.getPendingLeaves(6L, pageable);

        assertTrue(response.isEmpty());

        verify(leaveRequestRepository)
                .findPendingByManagerId(
                        6L,
                        LeaveStatus.PENDING,
                        pageable
                );
    }


    // =========================================
    // 테스트용 휴가 엔티티 생성
    // =========================================

    private LeaveRequest createPendingLeave() {

        return LeaveRequest.builder()
                .user(employee)
                .leaveType(LeaveType.ANNUAL)
                .startDate(startDate)
                .endDate(endDate)
                .days(new BigDecimal("2.0"))
                .reason("개인 일정")
                .build();
    }
}