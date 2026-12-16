package officemate.reservation.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import officemate.user.entity.User;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(name = "reservation",
        indexes = @Index(name = "idx_reservation_room_date", columnList = "meeting_room, reservation_date"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 회의실 enum 이름을 문자열로 저장 (A, B, C)
    @Enumerated(EnumType.STRING)
    @Column(name = "meeting_room", nullable = false, length = 10)
    private MeetingRoom meetingRoom;

    // 예약자. 직원 1명이 여러 번 예약할 수 있다(N:1).
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "reservation_date", nullable = false)
    private LocalDate reservationDate;

    @Column(nullable = false)
    private LocalTime startTime;

    @Column(nullable = false)
    private LocalTime endTime;

    // 참석 인원 (정원 검사에 사용)
    @Column(nullable = false)
    private int attendees;

    @Column(nullable = false, length = 200)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private ReservationStatus status;

    @Builder
    public Reservation(MeetingRoom meetingRoom, User user, LocalDate reservationDate,
                       LocalTime startTime, LocalTime endTime, int attendees, String reason) {
        this.meetingRoom = meetingRoom;
        this.user = user;
        this.reservationDate = reservationDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.attendees = attendees;
        this.reason = reason;
        this.status = ReservationStatus.RESERVED;  // 승인 절차 없이 바로 확정
    }

    // 예약 변경: 회의실, 날짜, 시간, 인원, 사유를 한 번에 바꾼다. 검증은 Service 에서 끝낸 뒤 호출한다.
    public void change(MeetingRoom meetingRoom, LocalDate reservationDate, LocalTime startTime,
                       LocalTime endTime, int attendees, String reason) {
        this.meetingRoom = meetingRoom;
        this.reservationDate = reservationDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.attendees = attendees;
        this.reason = reason;
    }

    public void cancel() {
        this.status = ReservationStatus.CANCELED;
    }

    public boolean isCanceled() {
        return status == ReservationStatus.CANCELED;
    }

    // 시작 시각이 지났으면 지난 예약 (취소 불가)
    public boolean hasStarted(LocalDateTime now) {
        return !LocalDateTime.of(reservationDate, startTime).isAfter(now);
    }

    // LAZY 프록시는 equals 가 실패할 수 있어 id 로 비교한다.
    public boolean isOwnedBy(Long userId) {
        return user.getId().equals(userId);
    }
}
