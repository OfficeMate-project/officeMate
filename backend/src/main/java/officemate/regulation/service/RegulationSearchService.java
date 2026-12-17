package officemate.regulation.service;

import lombok.RequiredArgsConstructor;
import officemate.global.exception.BusinessException;
import officemate.regulation.dto.RegulationSearchResponse;
import officemate.regulation.entity.RegulationCategory;
import officemate.regulation.exception.RegulationErrorCode;
import org.springframework.stereotype.Service;

import java.util.List;

// 규정 검색. 검색 테스트 API 와 6번 챗봇이 함께 쓴다.
@Service
@RequiredArgsConstructor
public class RegulationSearchService {

    private final RegulationVectorService regulationVectorService;

    // 6번 챗봇이 부르는 메서드: 모든 분류에서 질문과 가까운 규정 문단을 찾는다.
    public List<RegulationSearchResponse> search(String question) {
        return search(question, null);
    }

    // 핵심 규칙: 분류를 주면 그 분류의 문서에서만 찾는다.
    public List<RegulationSearchResponse> search(String question, RegulationCategory category) {
        if (question == null || question.isBlank()) {
            throw new BusinessException(RegulationErrorCode.EMPTY_SEARCH_QUESTION);
        }
        return regulationVectorService.search(question, category).stream()
                .map(RegulationSearchResponse::from)
                .toList();
    }
}
