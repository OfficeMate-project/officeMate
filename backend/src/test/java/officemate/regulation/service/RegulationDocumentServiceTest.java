package officemate.regulation.service;

import officemate.global.exception.BusinessException;
import officemate.regulation.dto.RegulationDocumentResponse;
import officemate.regulation.entity.RegulationCategory;
import officemate.regulation.entity.RegulationDocument;
import officemate.regulation.exception.RegulationErrorCode;
import officemate.regulation.repository.RegulationDocumentRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class RegulationDocumentServiceTest {

    @Mock
    private RegulationDocumentRepository regulationDocumentRepository;

    @Mock
    private RegulationVectorService regulationVectorService;

    @Mock
    private RegulationAnswerCache answers;

    @InjectMocks
    private RegulationDocumentService regulationDocumentService;

    @Nested
    @DisplayName("규정 문서 삭제 (핵심 규칙: 삭제하면 벡터도 삭제)")
    class Delete {

        @Test
        @DisplayName("문서를 지우면 그 문서의 벡터도 지운다")
        void deleteRemovesDocumentAndVectors() {
            // given
            RegulationDocument document = RegulationDocument.builder()
                    .fileName("보안_IT_규정.txt")
                    .category(RegulationCategory.SECURITY_IT)
                    .build();
            ReflectionTestUtils.setField(document, "id", 3L);
            given(regulationDocumentRepository.findById(3L)).willReturn(Optional.of(document));

            // when
            regulationDocumentService.delete(3L);
            verify(answers).invalidateAfterCommit();

            // then
            verify(regulationVectorService).delete(3L);
            verify(regulationDocumentRepository).delete(document);
        }

        @Test
        @DisplayName("없는 문서를 지우려 하면 404이고, 벡터도 지우지 않는다")
        void deleteMissingDocument() {
            // given
            given(regulationDocumentRepository.findById(99L)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> regulationDocumentService.delete(99L))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(RegulationErrorCode.REGULATION_DOCUMENT_NOT_FOUND);
            verify(regulationVectorService, never()).delete(any());
            verify(regulationDocumentRepository, never()).delete(any());
        }
    }

    @Nested
    @DisplayName("규정 문서 업로드 (핵심 규칙: 올리면 목록에 저장하고 PGvector 에 적재)")
    class Upload {

        @Test
        @DisplayName("파일을 올리면 목록에 저장하고 그 문서를 적재한다")
        void uploadSavesAndIngests() {
            // given
            MockMultipartFile file = new MockMultipartFile(
                    "file", "보안_IT_규정.txt", "text/plain", "제1조 (계정과 비밀번호)".getBytes());
            given(regulationDocumentRepository.save(any(RegulationDocument.class))).willAnswer(invocation -> {
                RegulationDocument saved = invocation.getArgument(0);
                ReflectionTestUtils.setField(saved, "id", 1L);
                return saved;
            });

            // when
            RegulationDocumentResponse response = regulationDocumentService.upload(file, RegulationCategory.SECURITY_IT);
            verify(answers).invalidateAfterCommit();

            // then
            assertThat(response.id()).isEqualTo(1L);
            assertThat(response.fileName()).isEqualTo("보안_IT_규정.txt");
            assertThat(response.category()).isEqualTo(RegulationCategory.SECURITY_IT);
            verify(regulationVectorService).ingest(any(RegulationDocument.class), eq(file.getResource()));
        }

        @Test
        @DisplayName("내용이 없는 파일은 올릴 수 없고, 저장도 적재도 하지 않는다")
        void uploadEmptyFile() {
            // given
            MockMultipartFile file = new MockMultipartFile("file", "빈_파일.txt", "text/plain", new byte[0]);

            // when & then
            assertThatThrownBy(() -> regulationDocumentService.upload(file, RegulationCategory.HR))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(RegulationErrorCode.EMPTY_REGULATION_FILE);
            verify(regulationDocumentRepository, never()).save(any());
            verify(regulationVectorService, never()).ingest(any(), any());
        }

        @Test
        @DisplayName("같은 이름의 문서를 다시 올리면 새 문서를 적재한 뒤 옛 문서와 그 벡터를 지운다")
        void reuploadReplacesPreviousDocument() {
            // given
            RegulationDocument previous = RegulationDocument.builder()
                    .fileName("보안_IT_규정.txt")
                    .category(RegulationCategory.SECURITY_IT)
                    .build();
            ReflectionTestUtils.setField(previous, "id", 3L);
            given(regulationDocumentRepository.findAllByFileName("보안_IT_규정.txt")).willReturn(List.of(previous));
            given(regulationDocumentRepository.save(any(RegulationDocument.class))).willAnswer(invocation -> {
                RegulationDocument saved = invocation.getArgument(0);
                ReflectionTestUtils.setField(saved, "id", 4L);
                return saved;
            });
            MockMultipartFile file = new MockMultipartFile(
                    "file", "보안_IT_규정.txt", "text/plain", "제1조 (계정과 비밀번호) 바뀐 내용".getBytes());

            // when
            RegulationDocumentResponse response = regulationDocumentService.upload(file, RegulationCategory.SECURITY_IT);
            verify(answers).invalidateAfterCommit();

            // then
            assertThat(response.id()).isEqualTo(4L);
            InOrder order = inOrder(regulationVectorService, regulationDocumentRepository);
            order.verify(regulationVectorService).ingest(any(RegulationDocument.class), eq(file.getResource()));
            order.verify(regulationVectorService).delete(3L);
            order.verify(regulationDocumentRepository).delete(previous);
        }

        @Test
        @DisplayName("다시 올린 문서의 적재가 실패하면 옛 문서는 지우지 않는다")
        void reuploadKeepsPreviousWhenIngestFails() {
            // given
            RegulationDocument previous = RegulationDocument.builder()
                    .fileName("보안_IT_규정.txt")
                    .category(RegulationCategory.SECURITY_IT)
                    .build();
            ReflectionTestUtils.setField(previous, "id", 3L);
            given(regulationDocumentRepository.findAllByFileName("보안_IT_규정.txt")).willReturn(List.of(previous));
            given(regulationDocumentRepository.save(any(RegulationDocument.class))).willAnswer(invocation -> invocation.getArgument(0));
            given(regulationVectorService.ingest(any(RegulationDocument.class), any())).willThrow(new IllegalStateException("적재 실패"));
            MockMultipartFile file = new MockMultipartFile(
                    "file", "보안_IT_규정.txt", "text/plain", "제1조 (계정과 비밀번호)".getBytes());

            // when & then
            assertThatThrownBy(() -> regulationDocumentService.upload(file, RegulationCategory.SECURITY_IT))
                    .isInstanceOf(IllegalStateException.class);
            verify(regulationVectorService, never()).delete(any());
            verify(regulationDocumentRepository, never()).delete(any());
        }

        @Test
        @DisplayName("파일을 빼고 보내면 400이고, 저장도 적재도 하지 않는다")
        void uploadWithoutFile() {
            // when & then
            assertThatThrownBy(() -> regulationDocumentService.upload(null, RegulationCategory.HR))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(RegulationErrorCode.MISSING_REGULATION_FILE);
            verify(regulationDocumentRepository, never()).save(any());
            verify(regulationVectorService, never()).ingest(any(), any());
        }

        @Test
        @DisplayName("txt 가 아닌 파일은 400이고, 저장도 적재도 하지 않는다")
        void uploadNonTextFile() {
            // given
            MockMultipartFile file = new MockMultipartFile(
                    "file", "규정.pdf", "application/pdf", new byte[]{0x25, 0x50, 0x44, 0x46, 0x00});

            // when & then
            assertThatThrownBy(() -> regulationDocumentService.upload(file, RegulationCategory.HR))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(RegulationErrorCode.UNSUPPORTED_REGULATION_FILE);
            verify(regulationDocumentRepository, never()).save(any());
            verify(regulationVectorService, never()).ingest(any(), any());
        }

        @Test
        @DisplayName("확장자가 대문자 .TXT 여도 올릴 수 있다")
        void uploadUpperCaseTxt() {
            // given
            MockMultipartFile file = new MockMultipartFile(
                    "file", "인사_규정.TXT", "text/plain", "제1조 (입사)".getBytes());
            given(regulationDocumentRepository.save(any(RegulationDocument.class))).willAnswer(invocation -> invocation.getArgument(0));

            // when
            RegulationDocumentResponse response = regulationDocumentService.upload(file, RegulationCategory.HR);

            // then
            assertThat(response.fileName()).isEqualTo("인사_규정.TXT");
            verify(regulationVectorService).ingest(any(RegulationDocument.class), eq(file.getResource()));
        }
    }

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
