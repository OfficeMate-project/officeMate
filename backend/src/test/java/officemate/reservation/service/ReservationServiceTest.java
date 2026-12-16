package officemate.reservation.service;

import officemate.global.exception.BusinessException;
import officemate.notice.service.NoticeService;
import officemate.reservation.dto.MeetingRoomResponse;
import officemate.reservation.dto.MeetingRoomStatusResponse;
import officemate.reservation.dto.ReservationCreateRequest;
import officemate.reservation.dto.ReservationResponse;
import officemate.reservation.dto.ReservationUpdateRequest;
import officemate.reservation.entity.MeetingRoom;
import officemate.reservation.entity.Reservation;
import officemate.reservation.entity.ReservationStatus;
import officemate.reservation.exception.ReservationErrorCode;
import officemate.reservation.repository.ReservationRepository;
import officemate.user.entity.Role;
import officemate.user.entity.User;
import officemate.user.exception.UserErrorCode;
import officemate.user.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalTime;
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
class ReservationServiceTest {

    // 항상 미래인 날짜로 테스트한다. (지난 시간 예약 금지 규칙 때문에)
    private static final LocalDate FUTURE = LocalDate.now().plusDays(7);
    private static final LocalDate PAST = LocalDate.now().minusDays(1);

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private NoticeService noticeService;

    @InjectMocks
    private ReservationService reservationService;

    @Nested
    @DisplayName("예약")
    class Reserve {

        @Test
        @DisplayName("조건을 모두 지키면 바로 확정(RESERVED)된다")
        void reserveSuccess() {
            User user = createUser(8L, "정민재", Role.USER);
            given(userRepository.findById(8L)).willReturn(Optional.of(user));
            given(reservationRepository.existsOverlapping(MeetingRoom.A, FUTURE,
                    LocalTime.of(14, 0), LocalTime.of(15, 0), ReservationStatus.RESERVED)).willReturn(false);
            given(reservationRepository.save(any(Reservation.class))).will(returnsFirstArg());

            ReservationResponse response = reservationService.reserve(8L,
                    request(MeetingRoom.A, FUTURE, 14, 0, 15, 0, 4));

            assertThat(response.status()).isEqualTo(ReservationStatus.RESERVED);
            assertThat(response.meetingRoom()).isEqualTo(MeetingRoom.A);
            assertThat(response.userName()).isEqualTo("정민재");
            assertThat(response.reason()).isEqualTo("주간 회의");
        }

        @Test
        @DisplayName("같은 회의실에 시간이 겹치는 예약이 있으면 RESERVATION_TIME_CONFLICT")
        void reserveOverlap() {
            given(userRepository.findById(8L)).willReturn(Optional.of(createUser(8L, "정민재", Role.USER)));
            given(reservationRepository.existsOverlapping(MeetingRoom.A, FUTURE,
                    LocalTime.of(14, 0), LocalTime.of(15, 0), ReservationStatus.RESERVED)).willReturn(true);

            assertThatThrownBy(() -> reservationService.reserve(8L,
                    request(MeetingRoom.A, FUTURE, 14, 0, 15, 0, 4)))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ReservationErrorCode.RESERVATION_TIME_CONFLICT);
            verify(reservationRepository, never()).save(any());
        }

        @Test
        @DisplayName("09시 전에 시작하면 OUTSIDE_OPERATING_HOURS")
        void reserveBeforeOpen() {
            assertReserveFails(request(MeetingRoom.A, FUTURE, 8, 30, 9, 30, 2),
                    ReservationErrorCode.OUTSIDE_OPERATING_HOURS);
        }

        @Test
        @DisplayName("18시를 넘겨 끝나면 OUTSIDE_OPERATING_HOURS")
        void reserveAfterClose() {
            assertReserveFails(request(MeetingRoom.A, FUTURE, 17, 0, 18, 30, 2),
                    ReservationErrorCode.OUTSIDE_OPERATING_HOURS);
        }

        @Test
        @DisplayName("2시간을 넘으면 EXCEEDS_MAX_DURATION (딱 2시간은 허용)")
        void reserveTooLong() {
            assertReserveFails(request(MeetingRoom.A, FUTURE, 10, 0, 12, 30, 2),
                    ReservationErrorCode.EXCEEDS_MAX_DURATION);
        }

        @Test
        @DisplayName("종료가 시작보다 빠르거나 같으면 INVALID_TIME_RANGE")
        void reserveInvalidRange() {
            assertReserveFails(request(MeetingRoom.A, FUTURE, 15, 0, 15, 0, 2),
                    ReservationErrorCode.INVALID_TIME_RANGE);
        }

        @Test
        @DisplayName("정원을 넘으면 EXCEEDS_CAPACITY (A실 4명)")
        void reserveOverCapacity() {
            assertReserveFails(request(MeetingRoom.A, FUTURE, 14, 0, 15, 0, 5),
                    ReservationErrorCode.EXCEEDS_CAPACITY);
        }

        @Test
        @DisplayName("지난 날짜는 PAST_RESERVATION_TIME")
        void reservePast() {
            assertReserveFails(request(MeetingRoom.A, PAST, 14, 0, 15, 0, 2),
                    ReservationErrorCode.PAST_RESERVATION_TIME);
        }

        @Test
        @DisplayName("회의실 불가 공지가 있는 날은 RESERVATION_BLOCKED_BY_NOTICE (예: 12/23 전사 야유회)")
        void reserveBlockedByNotice() {
            given(userRepository.findById(8L)).willReturn(Optional.of(createUser(8L, "정민재", Role.USER)));
            given(noticeService.isReservationBlocked(FUTURE)).willReturn(true);

            assertThatThrownBy(() -> reservationService.reserve(8L,
                    request(MeetingRoom.A, FUTURE, 14, 0, 15, 0, 2)))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ReservationErrorCode.RESERVATION_BLOCKED_BY_NOTICE);
            verify(reservationRepository, never()).save(any());
        }

        @Test
        @DisplayName("없는 사용자면 USER_NOT_FOUND")
        void reserveUserNotFound() {
            given(userRepository.findById(99L)).willReturn(Optional.empty());

            assertThatThrownBy(() -> reservationService.reserve(99L,
                    request(MeetingRoom.A, FUTURE, 14, 0, 15, 0, 2)))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(UserErrorCode.USER_NOT_FOUND);
        }

        private void assertReserveFails(ReservationCreateRequest request, ReservationErrorCode expected) {
            given(userRepository.findById(8L)).willReturn(Optional.of(createUser(8L, "정민재", Role.USER)));

            assertThatThrownBy(() -> reservationService.reserve(8L, request))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(expected);
            verify(reservationRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("예약 변경")
    class Update {

        @Test
        @DisplayName("본인의 시작 전 예약은 회의실·시간·인원·사유를 바꿀 수 있다")
        void updateSuccess() {
            Reservation reservation = createReservation(1L, createUser(8L, "정민재", Role.USER), FUTURE);
            given(reservationRepository.findWithUserById(1L)).willReturn(Optional.of(reservation));
            given(reservationRepository.existsOverlappingExcept(MeetingRoom.B, FUTURE,
                    LocalTime.of(15, 0), LocalTime.of(16, 30), ReservationStatus.RESERVED, 1L)).willReturn(false);

            ReservationResponse response = reservationService.update(8L, 1L,
                    updateRequest(MeetingRoom.B, FUTURE, 15, 0, 16, 30, 6));

            assertThat(response.meetingRoom()).isEqualTo(MeetingRoom.B);
            assertThat(response.startTime()).isEqualTo(LocalTime.of(15, 0));
            assertThat(response.endTime()).isEqualTo(LocalTime.of(16, 30));
            assertThat(response.attendees()).isEqualTo(6);
            assertThat(response.reason()).isEqualTo("회의 변경");
            assertThat(response.status()).isEqualTo(ReservationStatus.RESERVED);
        }

        @Test
        @DisplayName("겹침 검사에서 자기 자신은 빼고, 다른 예약과 겹치면 RESERVATION_TIME_CONFLICT")
        void updateOverlap() {
            Reservation reservation = createReservation(1L, createUser(8L, "정민재", Role.USER), FUTURE);
            given(reservationRepository.findWithUserById(1L)).willReturn(Optional.of(reservation));
            given(reservationRepository.existsOverlappingExcept(MeetingRoom.A, FUTURE,
                    LocalTime.of(14, 0), LocalTime.of(16, 0), ReservationStatus.RESERVED, 1L)).willReturn(true);

            assertThatThrownBy(() -> reservationService.update(8L, 1L,
                    updateRequest(MeetingRoom.A, FUTURE, 14, 0, 16, 0, 2)))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ReservationErrorCode.RESERVATION_TIME_CONFLICT);
            assertThat(reservation.getEndTime()).isEqualTo(LocalTime.of(15, 0));
        }

        @Test
        @DisplayName("남의 예약은 NOT_RESERVATION_OWNER")
        void updateOthers() {
            Reservation reservation = createReservation(1L, createUser(8L, "정민재", Role.USER), FUTURE);
            given(reservationRepository.findWithUserById(1L)).willReturn(Optional.of(reservation));

            assertUpdateFails(7L, updateRequest(MeetingRoom.A, FUTURE, 10, 0, 11, 0, 2),
                    ReservationErrorCode.NOT_RESERVATION_OWNER);
        }

        @Test
        @DisplayName("이미 시작했거나 지난 예약은 PAST_RESERVATION_CHANGE")
        void updatePast() {
            Reservation reservation = createReservation(1L, createUser(8L, "정민재", Role.USER), PAST);
            given(reservationRepository.findWithUserById(1L)).willReturn(Optional.of(reservation));

            assertUpdateFails(8L, updateRequest(MeetingRoom.A, FUTURE, 10, 0, 11, 0, 2),
                    ReservationErrorCode.PAST_RESERVATION_CHANGE);
        }

        @Test
        @DisplayName("취소된 예약은 ALREADY_CANCELED")
        void updateCanceled() {
            Reservation reservation = createReservation(1L, createUser(8L, "정민재", Role.USER), FUTURE);
            reservation.cancel();
            given(reservationRepository.findWithUserById(1L)).willReturn(Optional.of(reservation));

            assertUpdateFails(8L, updateRequest(MeetingRoom.A, FUTURE, 10, 0, 11, 0, 2),
                    ReservationErrorCode.ALREADY_CANCELED);
        }

        @Test
        @DisplayName("바꾼 내용도 예약 규칙을 지켜야 한다 (정원 초과면 EXCEEDS_CAPACITY)")
        void updateOverCapacity() {
            Reservation reservation = createReservation(1L, createUser(8L, "정민재", Role.USER), FUTURE);
            given(reservationRepository.findWithUserById(1L)).willReturn(Optional.of(reservation));

            assertUpdateFails(8L, updateRequest(MeetingRoom.A, FUTURE, 14, 0, 15, 0, 5),
                    ReservationErrorCode.EXCEEDS_CAPACITY);
        }

        @Test
        @DisplayName("회의실 불가 공지가 있는 날로는 옮길 수 없다 (RESERVATION_BLOCKED_BY_NOTICE)")
        void updateToBlockedDay() {
            Reservation reservation = createReservation(1L, createUser(8L, "정민재", Role.USER), FUTURE);
            given(reservationRepository.findWithUserById(1L)).willReturn(Optional.of(reservation));
            LocalDate blocked = FUTURE.plusDays(1);
            given(noticeService.isReservationBlocked(blocked)).willReturn(true);

            assertUpdateFails(8L, updateRequest(MeetingRoom.A, blocked, 14, 0, 15, 0, 2),
                    ReservationErrorCode.RESERVATION_BLOCKED_BY_NOTICE);
        }

        private void assertUpdateFails(Long userId, ReservationUpdateRequest request,
                                       ReservationErrorCode expected) {
            assertThatThrownBy(() -> reservationService.update(userId, 1L, request))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(expected);
        }
    }

    @Nested
    @DisplayName("날짜별 회의실 현황")
    class RoomStatus {

        @Test
        @DisplayName("회의실 3개가 모두 나오고, 예약은 회의실별로 묶인다 (예약 없는 회의실은 빈 목록)")
        void statusGroupsByRoom() {
            User user = createUser(8L, "정민재", Role.USER);
            Reservation a1 = createReservation(1L, user, FUTURE);
            Reservation a2 = createReservation(2L, user, FUTURE);
            a2.change(MeetingRoom.A, FUTURE, LocalTime.of(16, 0), LocalTime.of(17, 0), 2, "회의");
            Reservation c1 = createReservation(3L, user, FUTURE);
            c1.change(MeetingRoom.C, FUTURE, LocalTime.of(10, 0), LocalTime.of(11, 0), 10, "회의");
            given(reservationRepository.findAllByDateWithUser(FUTURE, ReservationStatus.RESERVED))
                    .willReturn(List.of(a1, a2, c1));

            MeetingRoomStatusResponse response = reservationService.getRoomStatus(FUTURE);

            assertThat(response.blockedByNotice()).isFalse();
            assertThat(response.rooms()).extracting(MeetingRoomStatusResponse.RoomSchedule::code)
                    .containsExactly(MeetingRoom.A, MeetingRoom.B, MeetingRoom.C);
            assertThat(response.rooms().get(0).reservations())
                    .extracting(MeetingRoomStatusResponse.TimeSlot::reservationId).containsExactly(1L, 2L);
            assertThat(response.rooms().get(1).reservations()).isEmpty();
            assertThat(response.rooms().get(2).reservations()).hasSize(1);
            assertThat(response.rooms().get(2).reservations().get(0).userName()).isEqualTo("정민재");
        }

        @Test
        @DisplayName("회의실 불가 공지가 있는 날은 blockedByNotice 가 true")
        void statusBlockedByNotice() {
            given(reservationRepository.findAllByDateWithUser(FUTURE, ReservationStatus.RESERVED))
                    .willReturn(List.of());
            given(noticeService.isReservationBlocked(FUTURE)).willReturn(true);

            MeetingRoomStatusResponse response = reservationService.getRoomStatus(FUTURE);

            assertThat(response.blockedByNotice()).isTrue();
            assertThat(response.rooms()).hasSize(3);
        }
    }

    @Nested
    @DisplayName("내 예약 취소")
    class Cancel {

        @Test
        @DisplayName("본인의 앞으로 있을 예약은 취소된다")
        void cancelSuccess() {
            Reservation reservation = createReservation(1L, createUser(8L, "정민재", Role.USER), FUTURE);
            given(reservationRepository.findWithUserById(1L)).willReturn(Optional.of(reservation));

            reservationService.cancel(8L, 1L);

            assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.CANCELED);
        }

        @Test
        @DisplayName("남의 예약은 NOT_RESERVATION_OWNER")
        void cancelOthers() {
            Reservation reservation = createReservation(1L, createUser(8L, "정민재", Role.USER), FUTURE);
            given(reservationRepository.findWithUserById(1L)).willReturn(Optional.of(reservation));

            assertThatThrownBy(() -> reservationService.cancel(7L, 1L))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ReservationErrorCode.NOT_RESERVATION_OWNER);
            assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.RESERVED);
        }

        @Test
        @DisplayName("지난 예약은 PAST_RESERVATION_CANCEL")
        void cancelPast() {
            Reservation reservation = createReservation(1L, createUser(8L, "정민재", Role.USER), PAST);
            given(reservationRepository.findWithUserById(1L)).willReturn(Optional.of(reservation));

            assertThatThrownBy(() -> reservationService.cancel(8L, 1L))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ReservationErrorCode.PAST_RESERVATION_CANCEL);
        }

        @Test
        @DisplayName("이미 취소된 예약은 ALREADY_CANCELED")
        void cancelTwice() {
            Reservation reservation = createReservation(1L, createUser(8L, "정민재", Role.USER), FUTURE);
            reservation.cancel();
            given(reservationRepository.findWithUserById(1L)).willReturn(Optional.of(reservation));

            assertThatThrownBy(() -> reservationService.cancel(8L, 1L))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ReservationErrorCode.ALREADY_CANCELED);
        }

        @Test
        @DisplayName("없는 예약은 RESERVATION_NOT_FOUND")
        void cancelNotFound() {
            given(reservationRepository.findWithUserById(99L)).willReturn(Optional.empty());

            assertThatThrownBy(() -> reservationService.cancel(8L, 99L))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ReservationErrorCode.RESERVATION_NOT_FOUND);
        }
    }

    @Nested
    @DisplayName("관리자")
    class Admin {

        @Test
        @DisplayName("관리자는 남의 예약도 취소할 수 있다")
        void adminCancel() {
            given(userRepository.findById(1L)).willReturn(Optional.of(createUser(1L, "관리자", Role.ADMIN)));
            Reservation reservation = createReservation(5L, createUser(8L, "정민재", Role.USER), FUTURE);
            given(reservationRepository.findWithUserById(5L)).willReturn(Optional.of(reservation));

            reservationService.cancelByAdmin(1L, 5L);

            assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.CANCELED);
        }

        @Test
        @DisplayName("일반 직원은 관리자 취소를 쓸 수 없다 (ADMIN_ONLY)")
        void nonAdminCancel() {
            given(userRepository.findById(8L)).willReturn(Optional.of(createUser(8L, "정민재", Role.USER)));

            assertThatThrownBy(() -> reservationService.cancelByAdmin(8L, 5L))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ReservationErrorCode.ADMIN_ONLY);
            verify(reservationRepository, never()).findWithUserById(any());
        }

        @Test
        @DisplayName("일반 직원은 전체 예약 목록을 볼 수 없다 (ADMIN_ONLY)")
        void nonAdminList() {
            given(userRepository.findById(8L)).willReturn(Optional.of(createUser(8L, "정민재", Role.USER)));

            assertThatThrownBy(() -> reservationService.getAllReservations(8L, null))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ReservationErrorCode.ADMIN_ONLY);
        }
    }

    @Nested
    @DisplayName("빈 회의실 검색")
    class Available {

        @Test
        @DisplayName("예약된 회의실과 정원이 모자란 회의실은 빠진다")
        void findAvailable() {
            // A실(4명)은 정원 부족, B실은 이미 예약 → C실만 남는다
            given(reservationRepository.findBookedRooms(FUTURE, LocalTime.of(14, 0), LocalTime.of(15, 0),
                    ReservationStatus.RESERVED)).willReturn(List.of(MeetingRoom.B));

            List<MeetingRoomResponse> result = reservationService.findAvailableRooms(
                    FUTURE, LocalTime.of(14, 0), LocalTime.of(15, 0), 5);

            assertThat(result).extracting(MeetingRoomResponse::code).containsExactly(MeetingRoom.C);
        }

        @Test
        @DisplayName("회의실 불가 공지가 있는 날은 빈 회의실이 없다")
        void findAvailableBlockedByNotice() {
            given(noticeService.isReservationBlocked(FUTURE)).willReturn(true);

            List<MeetingRoomResponse> result = reservationService.findAvailableRooms(
                    FUTURE, LocalTime.of(10, 0), LocalTime.of(11, 0), 2);

            assertThat(result).isEmpty();
            verify(reservationRepository, never()).findBookedRooms(any(), any(), any(), any());
        }

        @Test
        @DisplayName("예약이 없으면 인원이 들어가는 회의실이 모두 나온다")
        void findAllAvailable() {
            given(reservationRepository.findBookedRooms(FUTURE, LocalTime.of(10, 0), LocalTime.of(11, 0),
                    ReservationStatus.RESERVED)).willReturn(List.of());

            List<MeetingRoomResponse> result = reservationService.findAvailableRooms(
                    FUTURE, LocalTime.of(10, 0), LocalTime.of(11, 0), 2);

            assertThat(result).extracting(MeetingRoomResponse::code)
                    .containsExactly(MeetingRoom.A, MeetingRoom.B, MeetingRoom.C);
        }
    }

    private ReservationCreateRequest request(MeetingRoom room, LocalDate date,
                                             int sh, int sm, int eh, int em, int attendees) {
        return new ReservationCreateRequest(room, date,
                LocalTime.of(sh, sm), LocalTime.of(eh, em), attendees, "주간 회의");
    }

    private ReservationUpdateRequest updateRequest(MeetingRoom room, LocalDate date,
                                                   int sh, int sm, int eh, int em, int attendees) {
        return new ReservationUpdateRequest(room, date,
                LocalTime.of(sh, sm), LocalTime.of(eh, em), attendees, "회의 변경");
    }

    private User createUser(Long id, String name, Role role) {
        User user = User.builder()
                .email(id + "@officemate.com").password("pw").name(name).role(role)
                .build();
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    private Reservation createReservation(Long id, User user, LocalDate date) {
        Reservation reservation = Reservation.builder()
                .meetingRoom(MeetingRoom.A).user(user).reservationDate(date)
                .startTime(LocalTime.of(14, 0)).endTime(LocalTime.of(15, 0))
                .attendees(2).reason("주간 회의")
                .build();
        ReflectionTestUtils.setField(reservation, "id", id);
        return reservation;
    }
}
