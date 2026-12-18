package officemate.regulation.service;

import lombok.RequiredArgsConstructor;
import officemate.global.exception.BusinessException;
import officemate.regulation.dto.RegulationDocumentResponse;
import officemate.regulation.entity.RegulationCategory;
import officemate.regulation.entity.RegulationDocument;
import officemate.regulation.exception.RegulationErrorCode;
import officemate.regulation.repository.RegulationDocumentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RegulationDocumentService {

    private final RegulationDocumentRepository regulationDocumentRepository;
    private final RegulationAnswerCache answers;
    private final RegulationVectorService regulationVectorService;

    // 핵심 규칙: 올리면 목록에 저장하고 PGvector 에 적재한다.
    // 목록을 먼저 저장해 번호를 얻고, 그 번호를 벡터 메타데이터에 넣는다.
    // 적재가 실패하면 예외가 나서 목록 저장도 되돌려진다.
    // 같은 이름의 문서가 이미 있으면 새 문서를 다 적재한 뒤 옛 문서와 그 벡터를 지운다.
    // 새 적재가 먼저라서, 적재가 실패하면 옛 문서는 목록에도 PGvector 에도 그대로 남는다.
    @Transactional
    public RegulationDocumentResponse upload(MultipartFile file, RegulationCategory category) {
        if (file == null) {
            throw new BusinessException(RegulationErrorCode.MISSING_REGULATION_FILE);
        }
        if (file.isEmpty()) {
            throw new BusinessException(RegulationErrorCode.EMPTY_REGULATION_FILE);
        }
        // 규정 문서는 txt 로 정했다. 다른 파일은 글자로 읽을 수 없어 적재 전에 막는다.
        String fileName = file.getOriginalFilename();
        if (fileName == null || !fileName.toLowerCase().endsWith(".txt")) {
            throw new BusinessException(RegulationErrorCode.UNSUPPORTED_REGULATION_FILE);
        }
        List<RegulationDocument> previous = regulationDocumentRepository.findAllByFileName(file.getOriginalFilename());
        RegulationDocument document = regulationDocumentRepository.save(RegulationDocument.builder()
                .fileName(file.getOriginalFilename())
                .category(category)
                .build());
        regulationVectorService.ingest(document, file.getResource());
        previous.forEach(this::remove);
        answers.invalidateAfterCommit();
        return RegulationDocumentResponse.from(document);
    }

    // 핵심 규칙: 삭제하면 그 문서의 벡터도 삭제한다.
    // 벡터를 먼저 지우고 목록에서 지운다. 벡터 삭제가 실패하면 예외가 나서 목록 삭제도 되돌려진다.
    @Transactional
    public void delete(Long id) {
        RegulationDocument document = regulationDocumentRepository.findById(id)
                .orElseThrow(() -> new BusinessException(RegulationErrorCode.REGULATION_DOCUMENT_NOT_FOUND));
        remove(document);
        answers.invalidateAfterCommit();
    }

    private void remove(RegulationDocument document) {
        regulationVectorService.delete(document.getId());
        regulationDocumentRepository.delete(document);
    }

    public List<RegulationDocumentResponse> findAll() {
        return regulationDocumentRepository.findAllByOrderByUploadedAtDesc().stream()
                .map(RegulationDocumentResponse::from)
                .toList();
    }
}
