package officemate.reservation.dto;

import officemate.reservation.entity.MeetingRoom;

// 회의실 목록·빈 회의실 검색 응답. 예) { "code": "A", "name": "A실", "capacity": 4 }
public record MeetingRoomResponse(
        MeetingRoom code,
        String name,
        int capacity
) {

    public static MeetingRoomResponse from(MeetingRoom room) {
        return new MeetingRoomResponse(room, room.getDisplayName(), room.getCapacity());
    }
}
