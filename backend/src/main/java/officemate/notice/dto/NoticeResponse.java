package officemate.notice.dto;

import officemate.notice.entity.Notice;

import java.time.LocalDate;

// 공지 응답. 6번 챗봇 Tool 도 이 형태를 그대로 받아 AI 에게 넘긴다.
public record NoticeResponse(
        Long id,
        LocalDate noticeDate,
        String title,
        String content,
        boolean blockLeave,
        boolean blockReservation
) {

    public static NoticeResponse from(Notice notice) {
        return new NoticeResponse(
                notice.getId(),
                notice.getNoticeDate(),
                notice.getTitle(),
                notice.getContent(),
                notice.isBlockLeave(),
                notice.isBlockReservation()
        );
    }
}
