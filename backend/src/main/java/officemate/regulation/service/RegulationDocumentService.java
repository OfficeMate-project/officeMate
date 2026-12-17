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
    private final RegulationVectorService regulationVectorService;

    // 핵심 규칙: 올리면 목록에 저장하고 PGvector 에 적재한다.
    // 목록을 먼저 저장해 번호를 얻고, 그 번호를 벡터 메타데이터에 넣는다.
    // 적재가 실패하면 예외가 나서 목록 저장도 되돌려진다.
    @Transactional
    public RegulationDocumentResponse upload(MultipartFile file, RegulationCategory category) {
        if (file == null) {
            throw new BusinessException(RegulationErrorCode.MISSING_REGULATION_FILE);
        }
        if (file.isEmpty()) {
            throw new BusinessException(RegulationErrorCode.EMPTY_REGULATION_FILE);
        }
        RegulationDocument document = regulationDocumentRepository.save(RegulationDocument.builder()
                .fileName(file.getOriginalFilename())
                .category(category)
                .build());
        regulationVectorService.ingest(document, file.getResource());
        return RegulationDocumentResponse.from(document);
    }

    // 핵심 규칙: 삭제하면 그 문서의 벡터도 삭제한다.
    // 벡터를 먼저 지우고 목록에서 지운다. 벡터 삭제가 실패하면 예외가 나서 목록 삭제도 되돌려진다.
    @Transactional
    public void delete(Long id) {
        RegulationDocument document = regulationDocumentRepository.findById(id)
                .orElseThrow(() -> new BusinessException(RegulationErrorCode.REGULATION_DOCUMENT_NOT_FOUND));
        regulationVectorService.delete(document.getId());
        regulationDocumentRepository.delete(document);
    }

    public List<RegulationDocumentResponse> findAll() {
        return regulationDocumentRepository.findAllByOrderByUploadedAtDesc().stream()
                .map(RegulationDocumentResponse::from)
                .toList();
    }
}
