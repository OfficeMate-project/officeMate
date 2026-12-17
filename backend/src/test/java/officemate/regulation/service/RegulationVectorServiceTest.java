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
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class RegulationVectorServiceTest {

    private static final int CHUNK_SIZE = 500;
    private static final int SEARCH_TOP_K = 4;

    @Mock
    private VectorStore vectorStore;

    @Captor
    private ArgumentCaptor<List<Document>> chunksCaptor;

    @Captor
    private ArgumentCaptor<SearchRequest> searchRequestCaptor;

    @Nested
    @DisplayName("규정 검색 (핵심 규칙: 분류 메타데이터와 검색 필터)")
    class Search {

        @Test
        @DisplayName("분류를 주지 않으면 모든 문서에서 정해진 개수만큼 찾는다")
        void searchWithoutCategory() {
            // given
            RegulationVectorService regulationVectorService =
                    new RegulationVectorService(vectorStore, CHUNK_SIZE, SEARCH_TOP_K);

            // when
            regulationVectorService.search("비밀번호는 며칠마다 바꾸나요", null);

            // then
            verify(vectorStore).similaritySearch(searchRequestCaptor.capture());
            SearchRequest request = searchRequestCaptor.getValue();
            assertThat(request.getQuery()).isEqualTo("비밀번호는 며칠마다 바꾸나요");
            assertThat(request.getTopK()).isEqualTo(SEARCH_TOP_K);
            assertThat(request.getFilterExpression()).isNull();
        }

        @Test
        @DisplayName("분류를 주면 그 분류의 조각만 찾도록 필터를 건다")
        void searchWithCategory() {
            // given
            RegulationVectorService regulationVectorService =
                    new RegulationVectorService(vectorStore, CHUNK_SIZE, SEARCH_TOP_K);

            // when
            regulationVectorService.search("예약은 몇 시까지", RegulationCategory.MEETING_ROOM);

            // then
            verify(vectorStore).similaritySearch(searchRequestCaptor.capture());
            assertThat(searchRequestCaptor.getValue().getFilterExpression())
                    .isEqualTo(new FilterExpressionBuilder()
                            .eq(RegulationVectorService.CATEGORY_KEY, "MEETING_ROOM").build());
        }
    }

    @Nested
    @DisplayName("규정 문서 벡터 삭제 (핵심 규칙: 삭제하면 벡터도 삭제)")
    class Delete {

        @Test
        @DisplayName("문서 번호 메타데이터가 같은 조각을 모두 지운다")
        void deleteByDocumentId() {
            // given
            RegulationVectorService regulationVectorService =
                    new RegulationVectorService(vectorStore, CHUNK_SIZE, SEARCH_TOP_K);

            // when
            regulationVectorService.delete(3L);

            // then
            verify(vectorStore).delete(new FilterExpressionBuilder()
                    .eq(RegulationVectorService.DOCUMENT_ID_KEY, 3L).build());
        }
    }

    @Nested
    @DisplayName("규정 문서 적재 (핵심 규칙: 분류 메타데이터)")
    class Ingest {

        @Test
        @DisplayName("문서 내용을 조각으로 저장하고, 조각마다 문서 번호·파일 이름·분류를 붙인다")
        void ingestAddsChunksWithMetadata() {
            // given
            RegulationVectorService regulationVectorService = new RegulationVectorService(vectorStore, CHUNK_SIZE, SEARCH_TOP_K);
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
