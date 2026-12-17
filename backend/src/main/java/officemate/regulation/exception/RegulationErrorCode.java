package officemate.regulation.exception;

import officemate.global.exception.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

// 5번 규정 RAG 영역 에러
@Getter
@RequiredArgsConstructor
public enum RegulationErrorCode implements ErrorCode {

    REGULATION_DOCUMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "규정 문서를 찾을 수 없습니다."),
    EMPTY_REGULATION_FILE(HttpStatus.BAD_REQUEST, "내용이 없는 파일은 올릴 수 없습니다."),
    EMPTY_SEARCH_QUESTION(HttpStatus.BAD_REQUEST, "검색할 질문을 입력해 주세요.");

    private final HttpStatus status;
    private final String message;
}
