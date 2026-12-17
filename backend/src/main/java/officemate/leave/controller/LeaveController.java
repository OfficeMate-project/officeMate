package officemate.leave.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import officemate.global.security.AuthUser;
import officemate.leave.dto.LeaveCreateRequest;
import officemate.leave.dto.LeaveResponse;
import officemate.leave.dto.LeaveBalanceResponse;
import officemate.leave.service.LeaveService;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/leaves")
@RequiredArgsConstructor
public class LeaveController {

    private final LeaveService leaveService;

    // 1. 휴가 신청
    @PostMapping
    public ResponseEntity<LeaveResponse> createLeave(
            @AuthenticationPrincipal AuthUser authUser,
            @Valid @RequestBody LeaveCreateRequest request
    ) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(leaveService.createLeave(authUser.id(), request));
    }

    // 2. 내 휴가 신청 목록 조회
    @GetMapping("/me")
    public ResponseEntity<Page<LeaveResponse>> getMyLeaves(
            @AuthenticationPrincipal AuthUser authUser,
            @PageableDefault(
                    size = 10,
                    sort = {"createdAt", "id"},
                    direction = Sort.Direction.DESC
            )
            Pageable pageable
    ) {

        return ResponseEntity.ok(
                leaveService.getMyLeaves(authUser.id(), pageable)
        );
    }

    // 3. 휴가 신청 취소
    @PatchMapping("/{leaveId}/cancel")
    public ResponseEntity<LeaveResponse> cancelLeave(
            @AuthenticationPrincipal AuthUser authUser,
            @PathVariable Long leaveId
    ) {

        return ResponseEntity.ok(
                leaveService.cancelLeave(authUser.id(), leaveId)
        );
    }

    // 4. 부서장 승인 대기 목록
    @GetMapping("/pending")
    public ResponseEntity<Page<LeaveResponse>> getPendingLeaves(
            @AuthenticationPrincipal AuthUser authUser,
            @PageableDefault(
                    size = 10,
                    sort = {"createdAt", "id"},
                    direction = Sort.Direction.DESC
            )
            Pageable pageable
    ) {

        return ResponseEntity.ok(
                leaveService.getPendingLeaves(authUser.id(), pageable)
        );
    }

    // 5. 휴가 승인
    @PatchMapping("/{leaveId}/approve")
    public ResponseEntity<LeaveResponse> approveLeave(
            @AuthenticationPrincipal AuthUser authUser,
            @PathVariable Long leaveId
    ) {

        return ResponseEntity.ok(
                leaveService.approveLeave(authUser.id(), leaveId)
        );
    }

    // 6. 휴가 반려
    @PatchMapping("/{leaveId}/reject")
    public ResponseEntity<LeaveResponse> rejectLeave(
            @AuthenticationPrincipal AuthUser authUser,
            @PathVariable Long leaveId
    ) {

        return ResponseEntity.ok(
                leaveService.rejectLeave(authUser.id(), leaveId)
        );
    }

    // 7. 잔여 연차 조회
    @GetMapping("/balance")
    public ResponseEntity<LeaveBalanceResponse> getLeaveBalance(
            @AuthenticationPrincipal AuthUser authUser
    ) {

        return ResponseEntity.ok(
                leaveService.getLeaveBalance(authUser.id())
        );
    }
}