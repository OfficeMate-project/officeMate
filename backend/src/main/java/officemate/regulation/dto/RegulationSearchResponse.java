package officemate.regulation.dto;

import officemate.regulation.entity.RegulationCategory;
import officemate.regulation.service.RegulationVectorService;
import org.springframework.ai.document.Document;

import java.util.Map;

// 검색으로 찾은 규정 문단 하나. score 는 질문과 가까운 정도(0~1, 클수록 가깝다).
public record RegulationSearchResponse(
        Long documentId,
        String fileName,
        RegulationCategory category,
        String categoryLabel,
        String content,
        Double score
) {

    public static RegulationSearchResponse from(Document chunk) {
        Map<String, Object> metadata = chunk.getMetadata();
        RegulationCategory category =
                RegulationCategory.valueOf((String) metadata.get(RegulationVectorService.CATEGORY_KEY));
        return new RegulationSearchResponse(
                ((Number) metadata.get(RegulationVectorService.DOCUMENT_ID_KEY)).longValue(),
                (String) metadata.get(RegulationVectorService.FILE_NAME_KEY),
                category,
                category.getLabel(),
                chunk.getText(),
                chunk.getScore()
        );
    }
}
