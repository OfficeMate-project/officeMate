package officemate.regulation.service;

import lombok.RequiredArgsConstructor;
import officemate.regulation.dto.RegulationDocumentResponse;
import officemate.regulation.repository.RegulationDocumentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RegulationDocumentService {

    private final RegulationDocumentRepository regulationDocumentRepository;

    public List<RegulationDocumentResponse> findAll() {
        return regulationDocumentRepository.findAllByOrderByUploadedAtDesc().stream()
                .map(RegulationDocumentResponse::from)
                .toList();
    }
}
