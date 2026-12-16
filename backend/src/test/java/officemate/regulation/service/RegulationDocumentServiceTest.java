package officemate.regulation.service;

import officemate.regulation.dto.RegulationDocumentResponse;
import officemate.regulation.entity.RegulationCategory;
import officemate.regulation.entity.RegulationDocument;
import officemate.regulation.repository.RegulationDocumentRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

@ExtendWith(MockitoExtension.class)
class RegulationDocumentServiceTest {

    @Mock
    private RegulationDocumentRepository regulationDocumentRepository;

    @InjectMocks
    private RegulationDocumentService regulationDocumentService;

    @Nested
    @DisplayName("규정 문서 목록")
    class FindAll {

        @Test
        @DisplayName("Repository 가 준 순서대로 번호, 파일 이름, 분류, 올린 시각을 돌려준다")
        void findAllDocuments() {
            // given
            LocalDateTime newer = LocalDateTime.of(2026, 12, 16, 15, 0);
            LocalDateTime older = LocalDateTime.of(2026, 12, 15, 10, 0);
            given(regulationDocumentRepository.findAllByOrderByUploadedAtDesc()).willReturn(List.of(
                    createDocument(2L, "보안_IT_규정.txt", RegulationCategory.SECURITY_IT, newer),
                    createDocument(1L, "회의실_이용_규정.txt", RegulationCategory.MEETING_ROOM, older)
            ));

            // when
            List<RegulationDocumentResponse> responses = regulationDocumentService.findAll();

            // then
            assertThat(responses).containsExactly(
                    new RegulationDocumentResponse(2L, "보안_IT_규정.txt", RegulationCategory.SECURITY_IT, "보안·IT", newer),
                    new RegulationDocumentResponse(1L, "회의실_이용_규정.txt", RegulationCategory.MEETING_ROOM, "회의실", older)
            );
        }

        @Test
        @DisplayName("올린 문서가 없으면 빈 목록을 돌려준다")
        void findAllWithoutDocuments() {
            // given
            given(regulationDocumentRepository.findAllByOrderByUploadedAtDesc()).willReturn(List.of());

            // when
            List<RegulationDocumentResponse> responses = regulationDocumentService.findAll();

            // then
            assertThat(responses).isEmpty();
        }
    }

    // id 와 uploadedAt 은 DB 가 넣는 값이라 테스트에서는 직접 채운다.
    private RegulationDocument createDocument(Long id, String fileName, RegulationCategory category,
                                              LocalDateTime uploadedAt) {
        RegulationDocument document = RegulationDocument.builder()
                .fileName(fileName)
                .category(category)
                .build();
        ReflectionTestUtils.setField(document, "id", id);
        ReflectionTestUtils.setField(document, "uploadedAt", uploadedAt);
        return document;
    }
}
