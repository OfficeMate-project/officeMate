package officemate.notice.tool;

import officemate.global.exception.BusinessException;
import officemate.global.exception.CommonErrorCode;
import officemate.notice.dto.NoticeResponse;
import officemate.notice.service.NoticeService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class NoticeToolsTest {

    private static final LocalDate DEC_23 = LocalDate.of(2026, 12, 23);

    @Mock
    private NoticeService noticeService;

    @InjectMocks
    private NoticeTools noticeTools;

    @Nested
    @DisplayName("날짜별 공지 조회 Tool")
    class GetNotices {

        @Test
        @DisplayName("yyyy-MM-dd 문자열을 날짜로 바꿔 그날 공지를 돌려준다")
        void success() {
            // given
            NoticeResponse notice = new NoticeResponse(1L, DEC_23, "전사 야유회", "전 직원 참석", true, true);
            given(noticeService.getNotices(DEC_23)).willReturn(List.of(notice));

            // when
            List<NoticeResponse> result = noticeTools.getNotices("2026-12-23");

            // then
            assertThat(result).containsExactly(notice);
            verify(noticeService).getNotices(DEC_23);
        }

        @Test
        @DisplayName("공지가 없는 날이면 빈 목록을 돌려준다")
        void empty() {
            // given
            given(noticeService.getNotices(DEC_23)).willReturn(List.of());

            // when
            List<NoticeResponse> result = noticeTools.getNotices("2026-12-23");

            // then
            assertThat(result).isEmpty();
        }

        @Test
        @DisplayName("날짜 형식이 틀리면 INVALID_INPUT 예외를 던지고 Service 를 부르지 않는다")
        void invalidFormat() {
            // when & then
            assertThatThrownBy(() -> noticeTools.getNotices("12월 23일"))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(CommonErrorCode.INVALID_INPUT);
            verify(noticeService, never()).getNotices(any());
        }

        @Test
        @DisplayName("날짜가 없으면 INVALID_INPUT 예외를 던진다")
        void nullDate() {
            // when & then
            assertThatThrownBy(() -> noticeTools.getNotices(null))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(CommonErrorCode.INVALID_INPUT);
            verify(noticeService, never()).getNotices(any());
        }
    }
}
