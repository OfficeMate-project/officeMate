package officemate.notice.repository;

import officemate.notice.entity.Notice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

// 메서드 이름으로 쿼리를 자동 생성한다. (JPQL 을 직접 쓰지 않음)
public interface NoticeRepository extends JpaRepository<Notice, Long> {

    // 전체 목록 (날짜순)
    List<Notice> findAllByOrderByNoticeDateAsc();

    // 그날 공지 목록 (6번 챗봇, 화면)
    List<Notice> findAllByNoticeDate(LocalDate noticeDate);

    // start ~ end 사이에 휴가 불가 공지가 있는지 (3번 휴가)
    // between 은 양 끝 날짜를 포함한다.
    boolean existsByNoticeDateBetweenAndBlockLeaveTrue(LocalDate start, LocalDate end);

    // 그날 회의실 불가 공지가 있는지 (4번 회의실)
    boolean existsByNoticeDateAndBlockReservationTrue(LocalDate noticeDate);
}
