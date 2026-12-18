package officemate.chat.service;

import java.util.regex.Pattern;

enum ChatIntent {
    APPROVAL("챗봇의 기능으로는 승인처리를 할 수 없습니다"),
    REJECT("챗봇에서는 반려 처리를 할 수 없습니다. 담당자가 직접 처리해 주세요."),
    NOTICE("챗봇에서는 공지를 게시·수정·삭제할 수 없습니다. 관리자가 공지 관리 페이지에서 직접 처리해 주세요."),
    LEAVE("챗봇에서는 휴가 신청이나 취소를 처리할 수 없습니다. 휴가 페이지를 이용해 주세요."),
    ROOM("챗봇에서는 회의실 예약·변경·취소를 처리할 수 없습니다. 회의실 페이지를 이용해 주세요."),
    ORGANIZATION("직원 정보, 부서 및 권한 변경은 관리자에게 요청해 주세요."),
    DOCUMENT("규정 문서 등록·교체·삭제는 관리자가 규정 문서 페이지에서 직접 처리해 주세요."),
    WRITE("챗봇에서는 업무 데이터를 변경할 수 없습니다. 해당 업무 화면을 이용해 주세요."),
    DRAFT(null), QUESTION(null);

    final String reply;

    ChatIntent(String reply) {
        this.reply = reply;
    }

    private static final String REQUEST = "(?:을|를)?(?:처리(?:를)?)?(?:좀|바로|대신)?"
            + "(?:해(?:줘|주세요|주실|줄래|줄수|주시|주겠|달라|주라|봐|라)|부탁(?:해|드|합니다|할게|$)"
            + "|버튼을?눌러줘|하라|하십시오|줘|주세요)";
    private static final Pattern ACTION = Pattern.compile(
            "(승인|결재|반려|거절|등록|게시|발행|업로드|배포|발송|삭제|신청|예약|취소|변경|수정|"
            + "지정|해제|부여|생성|추가|제거|교체|이동|저장|확정|철회|처리|올려|내려|지워|바꿔|잡아|넣어)" + REQUEST);
    private static final Pattern DRAFT_TEXT = Pattern.compile(
            "작성|초안|써줘|써주|만들어|다듬|고쳐|문구|문안|본문|제목|글을?수정|글을?바꿔");
    private static final Pattern EXPLAIN = Pattern.compile("방법|절차|하는법|어떻게|가능한지|여부|상태|알려|설명");
    private static final Pattern LEAVE_WORD = Pattern.compile("휴가|연차|반차");
    private static final Pattern ORG_WORD = Pattern.compile("직원|사원|부서|조직|관리자|권한|직급|직책");

    static ChatIntent classify(String question) {
        String text = question.replaceAll("\\s+", "").replaceFirst("[?!.~]+$", "");
        boolean notice = text.contains("공지");
        boolean draft = notice && DRAFT_TEXT.matcher(text).find();
        var action = ACTION.matcher(text);
        while (action.find()) {
            String verb = action.group(1);
            if (draft && (verb.equals("수정") || verb.equals("바꿔") || verb.equals("생성"))
                    && !text.contains("게시된") && !text.contains("등록된")) continue;
            if (verb.equals("승인") || verb.equals("결재")) return APPROVAL;
            if (verb.equals("반려") || verb.equals("거절")) return REJECT;
            if (notice) return NOTICE;
            if (text.contains("회의실") || text.contains("예약")) return ROOM;
            if (LEAVE_WORD.matcher(text).find()) return LEAVE;
            if (text.contains("규정")) return DOCUMENT;
            if (ORG_WORD.matcher(text).find()) return ORGANIZATION;
            return WRITE;
        }
        if (draft && !EXPLAIN.matcher(text).find()) return DRAFT;
        return QUESTION;
    }
}
