package officemate.reservation.service;

import lombok.RequiredArgsConstructor;
import officemate.global.exception.BusinessException;
import officemate.global.exception.CommonErrorCode;
import officemate.notice.service.NoticeService;
import officemate.reservation.dto.MeetingRoomResponse;
import officemate.reservation.dto.ReservationCreateRequest;
import officemate.reservation.dto.ReservationResponse;
import officemate.reservation.entity.MeetingRoom;
import officemate.reservation.entity.Reservation;
import officemate.reservation.entity.ReservationStatus;
import officemate.reservation.exception.ReservationErrorCode;
import officemate.reservation.repository.ReservationRepository;
import officemate.user.entity.Role;
import officemate.user.entity.User;
import officemate.user.exception.UserErrorCode;
import officemate.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;
import java.util.EnumSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReservationService {

    static final LocalTime OPEN_TIME = LocalTime.of(9, 0);
    static final LocalTime CLOSE_TIME = LocalTime.of(18, 0);
    static final Duration MAX_DURATION = Duration.ofHours(2);

    private final ReservationRepository reservationRepository;
    private final UserRepository userRepository;
    private final NoticeService noticeService;

    // 회의실 목록 (enum 값)
    public List<MeetingRoomResponse> getMeetingRooms() {
        return Arrays.stream(MeetingRoom.values())
                .map(MeetingRoomResponse::from)
                .toList();
    }

    // 예약: 승인 절차 없이 바로 확정(RESERVED)
    @Transactional
    public ReservationResponse reserve(Long userId, ReservationCreateRequest request) {
        User user = getUser(userId);
        MeetingRoom room = request.meetingRoom();

        validateTimeSlot(request.date(), request.startTime(), request.endTime());
        if (!room.canHold(request.attendees())) {
            throw new BusinessException(ReservationErrorCode.EXCEEDS_CAPACITY,
                    room.getDisplayName() + " 정원은 " + room.getCapacity() + "명입니다.");
        }
        validateNotBlockedByNotice(request.date());
        if (reservationRepository.existsOverlapping(room, request.date(),
                request.startTime(), request.endTime(), ReservationStatus.RESERVED)) {
            throw new BusinessException(ReservationErrorCode.RESERVATION_TIME_CONFLICT);
        }

        Reservation reservation = Reservation.builder()
                .meetingRoom(room)
                .user(user)
                .reservationDate(request.date())
                .startTime(request.startTime())
                .endTime(request.endTime())
                .attendees(request.attendees())
                .reason(request.reason())
                .build();
        return ReservationResponse.from(reservationRepository.save(reservation));
    }

    // 내 예약 목록 (본인 것만)
    public List<ReservationResponse> getMyReservations(Long userId) {
        return reservationRepository.findAllByUserId(userId).stream()
                .map(ReservationResponse::from)
                .toList();
    }

    // 내 예약 취소: 본인 예약만, 지난 예약은 취소 불가
    @Transactional
    public void cancel(Long userId, Long reservationId) {
        Reservation reservation = getReservation(reservationId);
        if (!reservation.isOwnedBy(userId)) {
            throw new BusinessException(ReservationErrorCode.NOT_RESERVATION_OWNER);
        }
        cancelReservation(reservation);
    }

    // 빈 회의실 검색: 그 시간에 예약이 없고 인원이 들어가는 회의실
    // 6번 챗봇 @Tool 에서도 이 메서드를 호출하면 된다.
    public List<MeetingRoomResponse> findAvailableRooms(LocalDate date, LocalTime startTime,
                                                        LocalTime endTime, int attendees) {
        if (attendees < 1) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT, "참석 인원은 1명 이상이어야 합니다.");
        }
        validateTimeSlot(date, startTime, endTime);
        // 회의실 불가 공지가 있는 날은 빈 회의실이 없다.
        if (isBlockedByNotice(date)) {
            return List.of();
        }
        List<MeetingRoom> booked = reservationRepository.findBookedRooms(
                date, startTime, endTime, ReservationStatus.RESERVED);
        Set<MeetingRoom> bookedSet = booked.isEmpty()
                ? EnumSet.noneOf(MeetingRoom.class) : EnumSet.copyOf(booked);
        return Arrays.stream(MeetingRoom.values())
                .filter(room -> !bookedSet.contains(room))
                .filter(room -> room.canHold(attendees))
                .map(MeetingRoomResponse::from)
                .toList();
    }

    // 관리자: 전체 예약 목록 (date 가 null 이면 전체)
    public List<ReservationResponse> getAllReservations(Long adminId, LocalDate date) {
        validateAdmin(adminId);
        return reservationRepository.findAllWithUser(date).stream()
                .map(ReservationResponse::from)
                .toList();
    }

    // 관리자: 예약 취소 (승인 기능은 없고 취소만 할 수 있다)
    @Transactional
    public void cancelByAdmin(Long adminId, Long reservationId) {
        validateAdmin(adminId);
        cancelReservation(getReservation(reservationId));
    }

    // 운영 시간 09~18시, 최대 2시간, 종료 > 시작, 지난 시간 금지
    private void validateTimeSlot(LocalDate date, LocalTime startTime, LocalTime endTime) {
        if (!endTime.isAfter(startTime)) {
            throw new BusinessException(ReservationErrorCode.INVALID_TIME_RANGE);
        }
        if (startTime.isBefore(OPEN_TIME) || endTime.isAfter(CLOSE_TIME)) {
            throw new BusinessException(ReservationErrorCode.OUTSIDE_OPERATING_HOURS);
        }
        if (Duration.between(startTime, endTime).compareTo(MAX_DURATION) > 0) {
            throw new BusinessException(ReservationErrorCode.EXCEEDS_MAX_DURATION);
        }
        if (!LocalDateTime.of(date, startTime).isAfter(LocalDateTime.now())) {
            throw new BusinessException(ReservationErrorCode.PAST_RESERVATION_TIME);
        }
    }

    private void validateNotBlockedByNotice(LocalDate date) {
        if (isBlockedByNotice(date)) {
            throw new BusinessException(ReservationErrorCode.RESERVATION_BLOCKED_BY_NOTICE);
        }
    }

    // 회의실 불가 공지가 있는 날인지. 다른 영역이라 Repository 가 아니라 NoticeService 로 확인한다.
    private boolean isBlockedByNotice(LocalDate date) {
        return noticeService.isReservationBlocked(date);
    }

    private void cancelReservation(Reservation reservation) {
        if (reservation.isCanceled()) {
            throw new BusinessException(ReservationErrorCode.ALREADY_CANCELED);
        }
        if (reservation.hasStarted(LocalDateTime.now())) {
            throw new BusinessException(ReservationErrorCode.PAST_RESERVATION_CANCEL);
        }
        reservation.cancel();  // 변경 감지로 UPDATE
    }

    // TODO(Security): @PreAuthorize("hasRole('ADMIN')") 가 붙으면 이 검사는 지워도 된다.
    private void validateAdmin(Long userId) {
        if (getUser(userId).getRole() != Role.ADMIN) {
            throw new BusinessException(ReservationErrorCode.ADMIN_ONLY);
        }
    }

    private User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(UserErrorCode.USER_NOT_FOUND));
    }

    private Reservation getReservation(Long reservationId) {
        return reservationRepository.findWithUserById(reservationId)
                .orElseThrow(() -> new BusinessException(ReservationErrorCode.RESERVATION_NOT_FOUND));
    }
}
