package officemate.chat.service;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import officemate.regulation.entity.RegulationCategory;

final class RegulationTopic {
    private RegulationTopic() {}

    private static final Map<RegulationCategory, Pattern> TOPICS = Map.of(
            RegulationCategory.LEAVE, Pattern.compile("연차|반차|휴가"),
            RegulationCategory.ORGANIZATION, Pattern.compile("부서|조직|소속|연락처"),
            RegulationCategory.WELFARE, Pattern.compile("복리후생|복지|식대|점심|자기계발|강의|지원금|헬스장|체력단련|생일|축하금"),
            RegulationCategory.SECURITY_IT, Pattern.compile("비밀번호|보안|와이파이|노트북|메신저"),
            RegulationCategory.MEETING_ROOM, Pattern.compile("회의실|회의 시간|노쇼"));

    private static final Pattern CARRY = Pattern.compile(
            "이월|(?:남은|잔여|미사용|못\\s*쓴|올해).{0,30}(내년|다음\\s*해|다음\\s*연도)|(?:내년|다음\\s*해).{0,8}넘[겨기]");

    private static final Pattern POLICY = Pattern.compile(
            "규정|규칙|규격|절차|기준|변경주기|신청방법|지원한도|승인권자|이월|노쇼|정산방법");
    private static final Pattern CONTEXTUAL = Pattern.compile(
            "공지|잔여|남은|연락처|담당자|예약내역|현황|조회|빈방|빈회의실|가능한회의실|내예약|내연차|제연차|우리부서|그럼|그거|앞에서|아까|방금|이전");

    static boolean isStandalonePolicy(String question) {
        String compact = question.replaceAll("\\s+", "");
        return POLICY.matcher(compact).find() && !CONTEXTUAL.matcher(compact).find()
                && (!categories(question).isEmpty() || question.contains("규정"));
    }

    static boolean mentionsCarryOver(String text) {
        return CARRY.matcher(text).find();
    }

    static String requirements(Set<RegulationCategory> categories) {
        var instructions = new StringBuilder("조건과 예외를 '등'으로 생략하지 말고 관련 절차를 함께 설명하세요.");
        if (categories.contains(RegulationCategory.SECURITY_IT)) {
            instructions.append("\n비밀번호 규격은 문자 종류가 열거된 문장 전체를 그대로 인용한 뒤 변경 주기를 안내하세요.");
        }
        if (categories.contains(RegulationCategory.LEAVE)) {
            instructions.append("\n신청 불가 질문에는 해결 절차와 요청 대상을, 승인 질문에는 승인권자와 차감 시점을 근거가 있을 때만 명시하세요.");
        }
        if (categories.contains(RegulationCategory.MEETING_ROOM)) {
            instructions.append("\n예약 변경 질문에는 변경 가능한 항목과 변경 후에도 지켜야 하는 조건을 빠짐없이 나열하세요.");
        }
        if (categories.contains(RegulationCategory.WELFARE)) {
            instructions.append("\n비용 지원 답변은 다음 항목을 줄별로 작성하세요. 근거가 있는 항목만 씁니다.")
                    .append("\n- 대상 및 한도: 합산 항목과 금액이 나온 원문 문장을 그대로 인용")
                    .append("\n- 적용 조건: 질문과 관련된 조건만 표시하고 해당 없는 항목은 생략")
                    .append("\n- 결제액이 주어지면 지원액과 본인 부담액 계산")
                    .append("\n- 정산 질문에만: 제출처, 모든 증빙 서류의 명칭, 횟수, 기한(월이 주어지면 실제 날짜 계산)");
        }
        return instructions.toString();
    }

    static Set<RegulationCategory> categories(String question) {
        var matches = EnumSet.noneOf(RegulationCategory.class);
        for (var entry : TOPICS.entrySet()) {
            if (entry.getValue().matcher(question).find()) {
                matches.add(entry.getKey());
            }
        }
        return matches;
    }
}
