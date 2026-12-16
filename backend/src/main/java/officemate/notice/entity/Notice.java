package officemate.notice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * 날짜별 회사 공지 (예: 전사 야유회, 회장님과의 미팅)
 *
 * 회사 전체에 적용되므로 부서·직원과 연관관계가 없다.
 * 하루 단위이며, 같은 날짜에 공지가 여러 개 있을 수 있다. (날짜 unique 없음)
 * blockLeave, blockReservation 으로 그날 휴가 신청·회의실 예약을 막을지 표시한다.
 */
@Entity
@Table(name = "notice")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Notice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate noticeDate;

    // 챗봇이 "그날 무슨 일정이야?"에 답할 때 쓰는 한 줄 요약
    @Column(nullable = false, length = 100)
    private String title;

    // 시간, 장소 같은 세부 내용 (선택)
    @Column(length = 1000)
    private String content;

    // true 면 그날 휴가 신청 불가 (3번 휴가가 확인)
    @Column(nullable = false)
    private boolean blockLeave;

    // true 면 그날 회의실 예약 불가 (4번 회의실이 확인)
    @Column(nullable = false)
    private boolean blockReservation;

    @Builder
    public Notice(LocalDate noticeDate, String title, String content,
                  boolean blockLeave, boolean blockReservation) {
        this.noticeDate = noticeDate;
        this.title = title;
        this.content = content;
        this.blockLeave = blockLeave;
        this.blockReservation = blockReservation;
    }
}
