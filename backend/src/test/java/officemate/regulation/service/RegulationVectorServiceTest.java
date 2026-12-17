package officemate.regulation.service;

import officemate.regulation.entity.RegulationCategory;
import officemate.regulation.entity.RegulationDocument;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class RegulationVectorServiceTest {

    private static final int CHUNK_SIZE = 500;

    @Mock
    private VectorStore vectorStore;

    @Captor
    private ArgumentCaptor<List<Document>> chunksCaptor;

    @Nested
    @DisplayName("규정 문서 적재 (핵심 규칙: 분류 메타데이터)")
    class Ingest {

        @Test
        @DisplayName("문서 내용을 조각으로 저장하고, 조각마다 문서 번호·파일 이름·분류를 붙인다")
        void ingestAddsChunksWithMetadata() {
            // given
            RegulationVectorService regulationVectorService = new RegulationVectorService(vectorStore, CHUNK_SIZE);
            RegulationDocument document = RegulationDocument.builder()
                    .fileName("보안_IT_규정.txt")
                    .category(RegulationCategory.SECURITY_IT)
                    .build();
            ReflectionTestUtils.setField(document, "id", 1L);
            String text = "제1조 (계정과 비밀번호)\n비밀번호는 영문, 숫자, 특수문자를 모두 넣어 10자 이상으로 만든다.\n"
                    + "비밀번호는 90일마다 바꾸며, 직전에 쓴 비밀번호 3개는 다시 쓸 수 없다.";

            // when
            int chunkCount = regulationVectorService.ingest(
                    document, new ByteArrayResource(text.getBytes(StandardCharsets.UTF_8)));

            // then
            verify(vectorStore).add(chunksCaptor.capture());
            List<Document> chunks = chunksCaptor.getValue();
            assertThat(chunks).isNotEmpty().hasSize(chunkCount);
            assertThat(chunks).allSatisfy(chunk -> {
                assertThat(chunk.getMetadata()).containsEntry(RegulationVectorService.DOCUMENT_ID_KEY, 1L);
                assertThat(chunk.getMetadata()).containsEntry(RegulationVectorService.FILE_NAME_KEY, "보안_IT_규정.txt");
                assertThat(chunk.getMetadata()).containsEntry(RegulationVectorService.CATEGORY_KEY, "SECURITY_IT");
            });
            assertThat(chunks.get(0).getText()).contains("비밀번호는 90일마다 바꾸며");
        }
    }
}
