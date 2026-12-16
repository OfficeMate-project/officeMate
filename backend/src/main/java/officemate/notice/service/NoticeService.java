package officemate.notice.service;

import lombok.RequiredArgsConstructor;
import officemate.global.exception.BusinessException;
import officemate.notice.dto.NoticeRequest;
import officemate.notice.dto.NoticeResponse;
import officemate.notice.entity.Notice;
import officemate.notice.exception.NoticeErrorCode;
import officemate.notice.repository.NoticeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * 2번 공지 영역.
 *
 * 다른 영역에서 쓰는 메서드
 *   - 3번 휴가:   isLeaveBlocked(start, end)
 *   - 4번 회의실: isReservationBlocked(date)
 *   - 6번 챗봇:   getNotices(date)
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NoticeService {

    private final NoticeRepository noticeRepository;

    // 공지 등록 (관리자). 지난 날짜에는 등록할 수 없다. 오늘은 등록할 수 있다.
    @Transactional
    public NoticeResponse create(NoticeRequest request) {
        if (request.noticeDate().isBefore(LocalDate.now())) {
            throw new BusinessException(NoticeErrorCode.PAST_NOTICE_DATE);
        }
        Notice notice = Notice.builder()
                .noticeDate(request.noticeDate())
                .title(request.title())
                .content(request.content())
                // 보내지 않은 값(null)은 false 로 처리한다.
                .blockLeave(Boolean.TRUE.equals(request.blockLeave()))
                .blockReservation(Boolean.TRUE.equals(request.blockReservation()))
                .build();
        return NoticeResponse.from(noticeRepository.save(notice));
    }

    // 전체 공지 (날짜순)
    public List<NoticeResponse> findAll() {
        return noticeRepository.findAllByOrderByNoticeDateAsc().stream()
                .map(NoticeResponse::from)
                .toList();
    }

    // 공지 삭제 (관리자)
    @Transactional
    public void delete(Long id) {
        Notice notice = noticeRepository.findById(id)
                .orElseThrow(() -> new BusinessException(NoticeErrorCode.NOTICE_NOT_FOUND));
        noticeRepository.delete(notice);
    }

    // 그날 공지 목록. 없으면 빈 목록. (6번 챗봇: "12/19에 무슨 일정 있어?")
    public List<NoticeResponse> getNotices(LocalDate date) {
        return noticeRepository.findAllByNoticeDate(date).stream()
                .map(NoticeResponse::from)
                .toList();
    }

    // 신청 기간(start ~ end, 양 끝 포함)에 휴가 불가 공지가 하루라도 있으면 true (3번 휴가)
    public boolean isLeaveBlocked(LocalDate start, LocalDate end) {
        return noticeRepository.existsByNoticeDateBetweenAndBlockLeaveTrue(start, end);
    }

    // 그날 회의실 불가 공지가 있으면 true (4번 회의실)
    public boolean isReservationBlocked(LocalDate date) {
        return noticeRepository.existsByNoticeDateAndBlockReservationTrue(date);
    }
}
