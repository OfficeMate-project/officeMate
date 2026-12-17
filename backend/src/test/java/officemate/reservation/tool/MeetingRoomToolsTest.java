package officemate.reservation.tool;

import officemate.global.exception.BusinessException;
import officemate.global.exception.CommonErrorCode;
import officemate.global.security.AuthUser;
import officemate.global.security.SecurityErrorCode;
import officemate.reservation.dto.MeetingRoomResponse;
import officemate.reservation.dto.MeetingRoomStatusResponse;
import officemate.reservation.dto.ReservationResponse;
import officemate.reservation.entity.MeetingRoom;
import officemate.reservation.service.ReservationService;
import officemate.user.entity.Role;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class MeetingRoomToolsTest {

    private static final LocalDate DEC_22 = LocalDate.of(2026, 12, 22);
    private static final LocalTime TWO_PM = LocalTime.of(14, 0);
    private static final LocalTime THREE_PM = LocalTime.of(15, 0);

    @Mock
    private ReservationService reservationService;

    @InjectMocks
    private MeetingRoomTools meetingRoomTools;

    @AfterEach
    void clearLogin() {
        SecurityContextHolder.clearContext();
    }

    private void loginAs(Long userId) {
        AuthUser user = new AuthUser(userId, Role.USER);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, List.of()));
    }

    @Nested
    @DisplayName("빈 회의실 검색 Tool")
    class FindAvailableRooms {

        @Test
        @DisplayName("문자열 날짜·시간을 바꿔 빈 회의실을 돌려준다")
        void success() {
            // given
            List<MeetingRoomResponse> rooms = List.of(MeetingRoomResponse.from(MeetingRoom.B));
            given(reservationService.findAvailableRooms(DEC_22, TWO_PM, THREE_PM, 5)).willReturn(rooms);

            // when
            List<MeetingRoomResponse> result = meetingRoomTools.findAvailableRooms("2026-12-22", "14:00", "15:00", 5);

            // then
            assertThat(result).isEqualTo(rooms);
        }

        @Test
        @DisplayName("참석 인원을 안 주면 1명으로 찾는다")
        void defaultAttendees() {
            // given
            given(reservationService.findAvailableRooms(DEC_22, TWO_PM, THREE_PM, 1)).willReturn(List.of());

            // when
            meetingRoomTools.findAvailableRooms("2026-12-22", "14:00", "15:00", null);

            // then
            verify(reservationService).findAvailableRooms(DEC_22, TWO_PM, THREE_PM, 1);
        }

        @Test
        @DisplayName("시간 형식이 틀리면 INVALID_INPUT 이고 Service 를 부르지 않는다")
        void invalidTime() {
            assertThatThrownBy(() -> meetingRoomTools.findAvailableRooms("2026-12-22", "오후 2시", "15:00", 2))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode").isEqualTo(CommonErrorCode.INVALID_INPUT);

            verify(reservationService, never()).findAvailableRooms(any(), any(), any(), anyInt());
        }
    }

    @Nested
    @DisplayName("날짜별 회의실 현황 Tool")
    class GetRoomStatus {

        @Test
        @DisplayName("그날 현황을 돌려준다")
        void success() {
            // given
            MeetingRoomStatusResponse status = new MeetingRoomStatusResponse(DEC_22, false, List.of());
            given(reservationService.getRoomStatus(DEC_22)).willReturn(status);

            // when
            MeetingRoomStatusResponse result = meetingRoomTools.getRoomStatus("2026-12-22");

            // then
            assertThat(result).isEqualTo(status);
        }

        @Test
        @DisplayName("날짜 형식이 틀리면 INVALID_INPUT")
        void invalidDate() {
            assertThatThrownBy(() -> meetingRoomTools.getRoomStatus("12월 22일"))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode").isEqualTo(CommonErrorCode.INVALID_INPUT);
        }
    }

    @Nested
    @DisplayName("내 예약 Tool")
    class GetMyReservations {

        @Test
        @DisplayName("로그인한 직원의 예약을 돌려준다")
        void success() {
            // given
            loginAs(8L);
            List<ReservationResponse> mine = List.of(mock(ReservationResponse.class));
            given(reservationService.getMyReservations(8L)).willReturn(mine);

            // when
            List<ReservationResponse> result = meetingRoomTools.getMyReservations();

            // then
            assertThat(result).isEqualTo(mine);
        }

        @Test
        @DisplayName("로그인 정보가 없으면 UNAUTHORIZED 이고 Service 를 부르지 않는다")
        void notLoggedIn() {
            assertThatThrownBy(() -> meetingRoomTools.getMyReservations())
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode").isEqualTo(SecurityErrorCode.UNAUTHORIZED);

            verify(reservationService, never()).getMyReservations(anyLong());
        }
    }
}
