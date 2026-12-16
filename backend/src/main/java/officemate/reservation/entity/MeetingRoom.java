package officemate.reservation.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 회의실. 바뀔 일이 없어 엔티티 대신 enum 으로 고정한다. (팀 결정)
 * RESERVATION.meeting_room 에 상수 이름(A, B, C)을 문자열로 저장한다.
 */
@Getter
@RequiredArgsConstructor
public enum MeetingRoom {

    A("A실", 4),
    B("B실", 8),
    C("C실", 12);

    private final String displayName;
    private final int capacity;

    public boolean canHold(int attendees) {
        return attendees <= capacity;
    }
}
