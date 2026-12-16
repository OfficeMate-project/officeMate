package officemate.reservation.repository;

import officemate.reservation.entity.MeetingRoom;
import officemate.reservation.entity.Reservation;
import officemate.reservation.entity.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    // 핵심 규칙: 같은 회의실, 같은 날짜에 시간이 겹치는 확정 예약이 있는지.
    // 두 구간이 겹치는 조건: 기존 시작 < 새 종료 AND 기존 종료 > 새 시작
    // (10:00~11:00 과 11:00~12:00 은 겹치지 않는다)
    @Query("""
            select count(r) > 0 from Reservation r
            where r.meetingRoom = :room
              and r.reservationDate = :date
              and r.status = :status
              and r.startTime < :endTime
              and r.endTime > :startTime
            """)
    boolean existsOverlapping(@Param("room") MeetingRoom room,
                              @Param("date") LocalDate date,
                              @Param("startTime") LocalTime startTime,
                              @Param("endTime") LocalTime endTime,
                              @Param("status") ReservationStatus status);

    // 예약 변경용: 겹침 검사에서 바꾸려는 예약 자신은 뺀다.
    @Query("""
            select count(r) > 0 from Reservation r
            where r.meetingRoom = :room
              and r.reservationDate = :date
              and r.status = :status
              and r.startTime < :endTime
              and r.endTime > :startTime
              and r.id <> :excludeId
            """)
    boolean existsOverlappingExcept(@Param("room") MeetingRoom room,
                                    @Param("date") LocalDate date,
                                    @Param("startTime") LocalTime startTime,
                                    @Param("endTime") LocalTime endTime,
                                    @Param("status") ReservationStatus status,
                                    @Param("excludeId") Long excludeId);

    // 빈 회의실 검색: 그 시간에 이미 예약이 있는 회의실 목록
    @Query("""
            select distinct r.meetingRoom from Reservation r
            where r.reservationDate = :date
              and r.status = :status
              and r.startTime < :endTime
              and r.endTime > :startTime
            """)
    List<MeetingRoom> findBookedRooms(@Param("date") LocalDate date,
                                      @Param("startTime") LocalTime startTime,
                                      @Param("endTime") LocalTime endTime,
                                      @Param("status") ReservationStatus status);

    // 내 예약 목록 (최근 날짜부터). 응답에 예약자 이름이 들어가서 user 를 fetch join 한다.
    @Query("""
            select r from Reservation r
            join fetch r.user
            where r.user.id = :userId
            order by r.reservationDate desc, r.startTime desc
            """)
    List<Reservation> findAllByUserId(@Param("userId") Long userId);

    // 관리자 전체 목록: 예약자 이름을 함께 보여 주므로 user 를 fetch join (N+1 방지).
    // date 가 null 이면 전체 날짜.
    @Query("""
            select r from Reservation r
            join fetch r.user
            where (:date is null or r.reservationDate = :date)
            order by r.reservationDate desc, r.startTime asc
            """)
    List<Reservation> findAllWithUser(@Param("date") LocalDate date);

    // 날짜별 회의실 현황: 그날 확정 예약을 회의실·시간순으로. 예약자 이름을 보여 주므로 fetch join.
    @Query("""
            select r from Reservation r
            join fetch r.user
            where r.reservationDate = :date
              and r.status = :status
            order by r.meetingRoom asc, r.startTime asc
            """)
    List<Reservation> findAllByDateWithUser(@Param("date") LocalDate date,
                                            @Param("status") ReservationStatus status);

    // 취소 시 예약자 확인용
    @Query("select r from Reservation r join fetch r.user where r.id = :id")
    Optional<Reservation> findWithUserById(@Param("id") Long id);
}
