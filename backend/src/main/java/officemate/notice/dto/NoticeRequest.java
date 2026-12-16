package officemate.notice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

// 공지 등록 요청.
// blockLeave, blockReservation 은 보내지 않아도 된다. (null 이면 Service 에서 false 로 처리)
// 기본형 boolean 으로 두면 Jackson 3 은 값이 없을 때 400 을 내므로 Boolean 을 쓴다.
public record NoticeRequest(

        @NotNull(message = "공지 날짜는 필수입니다.")
        LocalDate noticeDate,

        @NotBlank(message = "공지 제목은 필수입니다.")
        @Size(max = 100, message = "공지 제목은 100자 이하여야 합니다.")
        String title,

        @Size(max = 1000, message = "공지 내용은 1000자 이하여야 합니다.")
        String content,

        Boolean blockLeave,

        Boolean blockReservation
) {
}
