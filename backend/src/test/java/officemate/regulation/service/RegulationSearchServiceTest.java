package officemate.regulation.service;

import officemate.global.exception.BusinessException;
import officemate.regulation.dto.RegulationSearchResponse;
import officemate.regulation.entity.RegulationCategory;
import officemate.regulation.exception.RegulationErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.document.Document;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class RegulationSearchServiceTest {

    @Mock
    private RegulationVectorService regulationVectorService;

    @InjectMocks
    private RegulationSearchService regulationSearchService;

    @Nested
    @DisplayName("규정 검색 (핵심 규칙: 분류 메타데이터와 검색 필터)")
    class Search {

        @Test
        @DisplayName("찾은 조각을 문서 번호·파일 이름·분류·내용으로 바꿔 돌려준다")
        void searchMapsChunks() {
            // given
            Document chunk = new Document("비밀번호는 90일마다 바꾼다.", Map.of(
                    RegulationVectorService.DOCUMENT_ID_KEY, 3,
                    RegulationVectorService.FILE_NAME_KEY, "보안_IT_규정.txt",
                    RegulationVectorService.CATEGORY_KEY, "SECURITY_IT"));
            given(regulationVectorService.search("비밀번호는 며칠마다 바꾸나요", null)).willReturn(List.of(chunk));

            // when
            List<RegulationSearchResponse> responses = regulationSearchService.search("비밀번호는 며칠마다 바꾸나요");

            // then
            assertThat(responses).hasSize(1);
            RegulationSearchResponse response = responses.get(0);
            assertThat(response.documentId()).isEqualTo(3L);
            assertThat(response.fileName()).isEqualTo("보안_IT_규정.txt");
            assertThat(response.category()).isEqualTo(RegulationCategory.SECURITY_IT);
            assertThat(response.categoryLabel()).isEqualTo("보안·IT");
            assertThat(response.content()).isEqualTo("비밀번호는 90일마다 바꾼다.");
        }

        @Test
        @DisplayName("분류를 주면 그 분류로 걸러 찾는다")
        void searchWithCategory() {
            // given
            given(regulationVectorService.search("예약은 몇 시까지", RegulationCategory.MEETING_ROOM))
                    .willReturn(List.of());

            // when
            List<RegulationSearchResponse> responses =
                    regulationSearchService.search("예약은 몇 시까지", RegulationCategory.MEETING_ROOM);

            // then
            assertThat(responses).isEmpty();
            verify(regulationVectorService).search("예약은 몇 시까지", RegulationCategory.MEETING_ROOM);
        }

        @Test
        @DisplayName("질문이 비어 있으면 찾지 않고 거절한다")
        void searchBlankQuestion() {
            // when & then
            assertThatThrownBy(() -> regulationSearchService.search(" ", null))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(RegulationErrorCode.EMPTY_SEARCH_QUESTION);
            verify(regulationVectorService, never()).search(any(), any());
        }
    }
}
