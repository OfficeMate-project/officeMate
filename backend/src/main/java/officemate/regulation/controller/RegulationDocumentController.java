package officemate.regulation.controller;

import lombok.RequiredArgsConstructor;
import officemate.regulation.dto.RegulationDocumentResponse;
import officemate.regulation.service.RegulationDocumentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// 5번 규정 RAG 영역: 규정 문서 API
@RestController
@RequestMapping("/api/regulations")
@RequiredArgsConstructor
public class RegulationDocumentController {

    private final RegulationDocumentService regulationDocumentService;

    // 규정 문서 목록 (최근에 올린 순)
    @GetMapping
    public ResponseEntity<List<RegulationDocumentResponse>> findAll() {
        return ResponseEntity.ok(regulationDocumentService.findAll());
    }
}
