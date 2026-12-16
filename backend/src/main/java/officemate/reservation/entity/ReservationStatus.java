package officemate.reservation.entity;

// 승인 절차가 없어서 예약하면 바로 RESERVED(확정)이다. 취소하면 CANCELED.
public enum ReservationStatus {
    RESERVED,
    CANCELED
}
