package officemate.reservation.controller;

import lombok.RequiredArgsConstructor;
import officemate.reservation.dto.MeetingRoomResponse;
import officemate.reservation.service.ReservationService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * 4번 회의실 영역: 회의실 목록, 빈 회의실 검색 (로그인 사용자)
 */
@RestController
@RequestMapping("/api/meeting-rooms")
@RequiredArgsConstructor
public class MeetingRoomController {

    private final ReservationService reservationService;

    // 회의실 목록 (enum 값: 이름, 정원)
    @GetMapping
    public ResponseEntity<List<MeetingRoomResponse>> getMeetingRooms() {
        return ResponseEntity.ok(reservationService.getMeetingRooms());
    }

    // 빈 회의실 검색
    // 예) GET /api/meeting-rooms/available?date=2026-12-18&startTime=14:00&endTime=15:00&attendees=5
    @GetMapping("/available")
    public ResponseEntity<List<MeetingRoomResponse>> findAvailable(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime startTime,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime endTime,
            @RequestParam(defaultValue = "1") int attendees) {
        return ResponseEntity.ok(
                reservationService.findAvailableRooms(date, startTime, endTime, attendees));
    }
}
