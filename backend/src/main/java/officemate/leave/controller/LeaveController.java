package officemate.leave.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import officemate.leave.dto.LeaveCreateRequest;
import officemate.leave.dto.LeaveResponse;
import officemate.leave.dto.LeaveBalanceResponse;
import officemate.leave.service.LeaveService;

import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/leaves")
@RequiredArgsConstructor
@Profile("local-leave-test")
public class LeaveController {

    private final LeaveService leaveService;

    // TODO(Security): 인증 구현 후 @CurrentUser로 변경
    // TODO(Security): 인증 연동 후 로컬 전용 Profile 제거

    // 1. 휴가 신청
    @PostMapping
    public ResponseEntity<LeaveResponse> createLeave(
            @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody LeaveCreateRequest request
    ) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(leaveService.createLeave(userId, request));
    }

    // 2. 내 휴가 신청 목록 조회
    @GetMapping("/me")
    public ResponseEntity<Page<LeaveResponse>> getMyLeaves(
            @RequestHeader("X-User-Id") Long userId,
            @PageableDefault(
                    size = 10,
                    sort = {"createdAt", "id"},
                    direction = Sort.Direction.DESC
            )
            Pageable pageable
    ) {

        return ResponseEntity.ok(
                leaveService.getMyLeaves(userId, pageable)
        );
    }

    // 3. 휴가 신청 취소
    @PatchMapping("/{leaveId}/cancel")
    public ResponseEntity<LeaveResponse> cancelLeave(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long leaveId
    ) {

        return ResponseEntity.ok(
                leaveService.cancelLeave(userId, leaveId)
        );
    }

    // 4. 부서장 승인 대기 목록
    @GetMapping("/pending")
    public ResponseEntity<Page<LeaveResponse>> getPendingLeaves(
            @RequestHeader("X-User-Id") Long userId,
            @PageableDefault(
                    size = 10,
                    sort = {"createdAt", "id"},
                    direction = Sort.Direction.DESC
            )
            Pageable pageable
    ) {

        return ResponseEntity.ok(
                leaveService.getPendingLeaves(userId, pageable)
        );
    }

    // 5. 휴가 승인
    @PatchMapping("/{leaveId}/approve")
    public ResponseEntity<LeaveResponse> approveLeave(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long leaveId
    ) {

        return ResponseEntity.ok(
                leaveService.approveLeave(userId, leaveId)
        );
    }

    // 6. 휴가 반려
    @PatchMapping("/{leaveId}/reject")
    public ResponseEntity<LeaveResponse> rejectLeave(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long leaveId
    ) {

        return ResponseEntity.ok(
                leaveService.rejectLeave(userId, leaveId)
        );
    }

    // 7. 잔여 연차 조회
    @GetMapping("/balance")
    public ResponseEntity<LeaveBalanceResponse> getLeaveBalance(
            @RequestHeader("X-User-Id") Long userId
    ) {

        return ResponseEntity.ok(
                leaveService.getLeaveBalance(userId)
        );
    }
}