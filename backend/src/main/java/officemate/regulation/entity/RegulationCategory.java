package officemate.regulation.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

// 규정 문서 분류. 영역별 규정 문서 6개와 하나씩 대응한다.
// DB 와 벡터 메타데이터에는 상수 이름(HR, LEAVE ...)을 저장하고, 화면에는 label 을 보여 준다.
@Getter
@RequiredArgsConstructor
public enum RegulationCategory {

    HR("인사"),
    ORGANIZATION("조직"),
    LEAVE("휴가"),
    MEETING_ROOM("회의실"),
    SECURITY_IT("보안·IT"),
    WELFARE("복리후생");

    private final String label;
}
