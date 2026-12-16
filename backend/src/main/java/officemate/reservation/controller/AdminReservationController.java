package officemate.reservation.controller;

import lombok.RequiredArgsConstructor;
import officemate.reservation.dto.ReservationResponse;
import officemate.reservation.service.ReservationService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * 4번 회의실 영역: 관리자 예약 관리 API
 *
 * [Spring Security 담당자(1번 최인하) 확인 요청]
 * Security 가 추가되면 아래 "TODO(Security)" 표시된 메서드에
 * @PreAuthorize("hasRole('ADMIN')") 주석을 해제해 주세요.
 * 그 전까지는 X-User-Id 헤더의 사용자가 ADMIN 인지 Service 에서 확인합니다.
 */
@RestController
@RequestMapping("/api/admin/reservations")
@RequiredArgsConstructor
public class AdminReservationController {

    private final ReservationService reservationService;

    // 전체 예약 목록. date 를 주면 그날만. 예) GET /api/admin/reservations?date=2026-12-18
    // TODO(Security): @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<List<ReservationResponse>> getAll(
            @RequestHeader("X-User-Id") Long adminId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(reservationService.getAllReservations(adminId, date));
    }

    // 예약 취소 → 204 No Content
    // TODO(Security): @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancel(@RequestHeader("X-User-Id") Long adminId,
                                       @PathVariable Long id) {
        reservationService.cancelByAdmin(adminId, id);
        return ResponseEntity.noContent().build();
    }
}
