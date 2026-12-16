package officemate.reservation.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import officemate.reservation.dto.ReservationCreateRequest;
import officemate.reservation.dto.ReservationResponse;
import officemate.reservation.dto.ReservationUpdateRequest;
import officemate.reservation.service.ReservationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/**
 * 4번 회의실 영역: 회의실 예약 API (로그인 사용자)
 *
 * [Spring Security 담당자(1번 최인하) 확인 요청]
 * 아직 Security 와 @CurrentUser 가 없어서, 로그인 사용자 id 를 임시로 X-User-Id 헤더로 받습니다.
 * TODO(Security): @CurrentUser 가 생기면 @RequestHeader("X-User-Id") 를 @CurrentUser 로 바꾼다.
 */
@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService reservationService;

    // 예약 (사유 포함, 바로 확정) → 201 Created + Location
    @PostMapping
    public ResponseEntity<ReservationResponse> reserve(@RequestHeader("X-User-Id") Long userId,
                                                       @Valid @RequestBody ReservationCreateRequest request) {
        ReservationResponse response = reservationService.reserve(userId, request);
        return ResponseEntity.created(URI.create("/api/reservations/" + response.id()))
                .body(response);
    }

    // 내 예약 목록
    @GetMapping("/me")
    public ResponseEntity<List<ReservationResponse>> getMyReservations(@RequestHeader("X-User-Id") Long userId) {
        return ResponseEntity.ok(reservationService.getMyReservations(userId));
    }

    // 내 예약 변경 → 200 OK (바꾼 예약)
    @PutMapping("/{id}")
    public ResponseEntity<ReservationResponse> update(@RequestHeader("X-User-Id") Long userId,
                                                      @PathVariable Long id,
                                                      @Valid @RequestBody ReservationUpdateRequest request) {
        return ResponseEntity.ok(reservationService.update(userId, id, request));
    }

    // 내 예약 취소 → 204 No Content (기록은 CANCELED 상태로 남는다)
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancel(@RequestHeader("X-User-Id") Long userId,
                                       @PathVariable Long id) {
        reservationService.cancel(userId, id);
        return ResponseEntity.noContent().build();
    }
}
