package officemate.regulation.dto;

import officemate.regulation.entity.RegulationCategory;
import officemate.regulation.entity.RegulationDocument;

import java.time.LocalDateTime;

// 규정 문서 목록 응답. category 는 상수 이름(HR), categoryLabel 은 화면에 보여 줄 이름(인사).
public record RegulationDocumentResponse(
        Long id,
        String fileName,
        RegulationCategory category,
        String categoryLabel,
        LocalDateTime uploadedAt
) {

    public static RegulationDocumentResponse from(RegulationDocument document) {
        return new RegulationDocumentResponse(
                document.getId(),
                document.getFileName(),
                document.getCategory(),
                document.getCategory().getLabel(),
                document.getUploadedAt()
        );
    }
}
