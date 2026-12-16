package officemate.notice.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import officemate.notice.dto.NoticeRequest;
import officemate.notice.dto.NoticeResponse;
import officemate.notice.service.NoticeService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

/**
 * 2번 공지 API
 *
 * ============================================================
 * [Spring Security 담당자(1번 최인하) 확인 요청]
 * Security 가 추가되면 아래 "TODO(Security)" 표시된 메서드에
 * @PreAuthorize("hasRole('ADMIN')") 주석을 해제해 주세요.
 *   - 관리자 전용: 공지 등록·삭제
 *   - 로그인 사용자: 공지 목록·날짜별 조회
 * ============================================================
 */
@RestController
@RequestMapping("/api/notices")
@RequiredArgsConstructor
public class NoticeController {

    private final NoticeService noticeService;

    // 공지 등록 → 201 Created + Location 헤더 (지난 날짜면 400 PAST_NOTICE_DATE)
    // TODO(Security): @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<NoticeResponse> create(@Valid @RequestBody NoticeRequest request) {
        NoticeResponse response = noticeService.create(request);
        return ResponseEntity.created(URI.create("/api/notices/" + response.id()))
                .body(response);
    }

    // 공지 목록. date 가 있으면 그날 공지만, 없으면 전체 (날짜순)
    // 예) GET /api/notices?date=2026-12-23
    @GetMapping
    public ResponseEntity<List<NoticeResponse>> find(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        if (date != null) {
            return ResponseEntity.ok(noticeService.getNotices(date));
        }
        return ResponseEntity.ok(noticeService.findAll());
    }

    // 공지 삭제 → 204 No Content
    // TODO(Security): @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        noticeService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
