package officemate.notice.service;

import officemate.global.exception.BusinessException;
import officemate.notice.dto.NoticeRequest;
import officemate.notice.dto.NoticeResponse;
import officemate.notice.entity.Notice;
import officemate.notice.exception.NoticeErrorCode;
import officemate.notice.repository.NoticeRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class NoticeServiceTest {

    private static final LocalDate TODAY = LocalDate.now();
    private static final LocalDate DEC_23 = LocalDate.of(2026, 12, 23);

    @Mock
    private NoticeRepository noticeRepository;

    @InjectMocks
    private NoticeService noticeService;

    @Nested
    @DisplayName("공지 등록 (지난 날짜 등록 불가)")
    class Create {

        @Test
        @DisplayName("오늘 이후 날짜의 공지는 등록된다")
        void createFutureNotice() {
            // given
            NoticeRequest request = new NoticeRequest(TODAY.plusDays(7), "전사 야유회", "전 직원 참석", true, true);
            given(noticeRepository.save(any(Notice.class))).will(returnsFirstArg());

            // when
            NoticeResponse response = noticeService.create(request);

            // then
            assertThat(response.noticeDate()).isEqualTo(TODAY.plusDays(7));
            assertThat(response.title()).isEqualTo("전사 야유회");
            assertThat(response.blockLeave()).isTrue();
            assertThat(response.blockReservation()).isTrue();
        }

        @Test
        @DisplayName("오늘 날짜의 공지도 등록된다")
        void createTodayNotice() {
            // given
            NoticeRequest request = new NoticeRequest(TODAY, "회장님과의 미팅", null, false, false);
            given(noticeRepository.save(any(Notice.class))).will(returnsFirstArg());

            // when
            NoticeResponse response = noticeService.create(request);

            // then
            assertThat(response.noticeDate()).isEqualTo(TODAY);
            verify(noticeRepository).save(any(Notice.class));
        }

        @Test
        @DisplayName("휴가 불가·회의실 불가 값을 보내지 않으면 false 로 등록된다")
        void createWithoutBlockFlags() {
            // given
            NoticeRequest request = new NoticeRequest(TODAY.plusDays(3), "회장님과의 미팅", "오후 2시", null, null);
            given(noticeRepository.save(any(Notice.class))).will(returnsFirstArg());

            // when
            NoticeResponse response = noticeService.create(request);

            // then
            assertThat(response.blockLeave()).isFalse();
            assertThat(response.blockReservation()).isFalse();
        }

        @Test
        @DisplayName("지난 날짜의 공지는 PAST_NOTICE_DATE 로 등록할 수 없다")
        void createPastNotice() {
            // given
            NoticeRequest request = new NoticeRequest(TODAY.minusDays(1), "지난 행사", null, true, false);

            // when & then
            assertThatThrownBy(() -> noticeService.create(request))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(NoticeErrorCode.PAST_NOTICE_DATE);
            verify(noticeRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("공지 삭제")
    class Delete {

        @Test
        @DisplayName("있는 공지는 삭제된다")
        void deleteNotice() {
            // given
            Notice notice = createNotice(1L, DEC_23, "전사 야유회", true, true);
            given(noticeRepository.findById(1L)).willReturn(Optional.of(notice));

            // when
            noticeService.delete(1L);

            // then
            verify(noticeRepository).delete(notice);
        }

        @Test
        @DisplayName("없는 공지를 삭제하면 NOTICE_NOT_FOUND")
        void deleteNotFound() {
            // given
            given(noticeRepository.findById(99L)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> noticeService.delete(99L))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(NoticeErrorCode.NOTICE_NOT_FOUND);
            verify(noticeRepository, never()).delete(any());
        }
    }

    @Nested
    @DisplayName("날짜별 공지 조회 (6번 챗봇)")
    class GetNotices {

        @Test
        @DisplayName("그날 공지 목록을 반환한다")
        void getNoticesByDate() {
            // given
            given(noticeRepository.findAllByNoticeDate(DEC_23))
                    .willReturn(List.of(createNotice(1L, DEC_23, "전사 야유회", true, true)));

            // when
            List<NoticeResponse> result = noticeService.getNotices(DEC_23);

            // then
            assertThat(result).hasSize(1);
            assertThat(result.get(0).title()).isEqualTo("전사 야유회");
        }
    }

    @Nested
    @DisplayName("휴가 불가 확인 (3번 휴가)")
    class IsLeaveBlocked {

        @Test
        @DisplayName("기간 안에 휴가 불가 공지가 있으면 true")
        void blocked() {
            // given
            LocalDate start = LocalDate.of(2026, 12, 22);
            LocalDate end = LocalDate.of(2026, 12, 24);
            given(noticeRepository.existsByNoticeDateBetweenAndBlockLeaveTrue(start, end)).willReturn(true);

            // when & then
            assertThat(noticeService.isLeaveBlocked(start, end)).isTrue();
        }

        @Test
        @DisplayName("기간 안에 휴가 불가 공지가 없으면 false")
        void notBlocked() {
            // given
            LocalDate start = LocalDate.of(2026, 12, 29);
            LocalDate end = LocalDate.of(2026, 12, 30);
            given(noticeRepository.existsByNoticeDateBetweenAndBlockLeaveTrue(start, end)).willReturn(false);

            // when & then
            assertThat(noticeService.isLeaveBlocked(start, end)).isFalse();
        }
    }

    @Nested
    @DisplayName("회의실 불가 확인 (4번 회의실)")
    class IsReservationBlocked {

        @Test
        @DisplayName("그날 회의실 불가 공지가 있으면 true")
        void blocked() {
            // given
            given(noticeRepository.existsByNoticeDateAndBlockReservationTrue(DEC_23)).willReturn(true);

            // when & then
            assertThat(noticeService.isReservationBlocked(DEC_23)).isTrue();
        }

        @Test
        @DisplayName("그날 회의실 불가 공지가 없으면 false")
        void notBlocked() {
            // given
            LocalDate dec19 = LocalDate.of(2026, 12, 19);
            given(noticeRepository.existsByNoticeDateAndBlockReservationTrue(dec19)).willReturn(false);

            // when & then
            assertThat(noticeService.isReservationBlocked(dec19)).isFalse();
        }
    }

    // ---- 픽스처 ----
    // 엔티티 id 는 DB 가 만들기 때문에 mock 테스트에서는 직접 넣어 준다.

    private Notice createNotice(Long id, LocalDate date, String title,
                                boolean blockLeave, boolean blockReservation) {
        Notice notice = Notice.builder()
                .noticeDate(date)
                .title(title)
                .blockLeave(blockLeave)
                .blockReservation(blockReservation)
                .build();
        ReflectionTestUtils.setField(notice, "id", id);
        return notice;
    }
}
