package officemate.chat.quota;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import officemate.global.exception.ErrorCode;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ChatLimit implements ErrorCode {
    CHAT_RATE_LIMIT("최근 1분간 질문 한도를 모두 사용했습니다."),
    CHAT_IN_PROGRESS("이미 답변을 생성하고 있습니다. 완료 후 다시 질문해 주세요."),
    CHAT_TOKEN_LIMIT("AI 사용량을 모두 소진했습니다.");

    private final String message;

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.TOO_MANY_REQUESTS;
    }
}
