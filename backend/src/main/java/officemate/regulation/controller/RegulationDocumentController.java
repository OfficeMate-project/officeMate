package officemate.regulation.controller;

import lombok.RequiredArgsConstructor;
import officemate.regulation.dto.RegulationDocumentResponse;
import officemate.regulation.entity.RegulationCategory;
import officemate.regulation.service.RegulationDocumentService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.net.URI;
import java.util.List;

// 5번 규정 RAG 영역: 규정 문서 API
@RestController
@RequestMapping("/api/regulations")
@RequiredArgsConstructor
public class RegulationDocumentController {

    private final RegulationDocumentService regulationDocumentService;

    // 규정 문서 업로드 → 201 Created + Location 헤더
    // 요청은 multipart/form-data: file(txt 파일), category(HR, LEAVE ...)
    // TODO(Security): @PreAuthorize("hasRole('ADMIN')")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<RegulationDocumentResponse> upload(@RequestPart("file") MultipartFile file,
                                                             @RequestParam("category") RegulationCategory category) {
        RegulationDocumentResponse response = regulationDocumentService.upload(file, category);
        return ResponseEntity.created(URI.create("/api/regulations/" + response.id()))
                .body(response);
    }

    // 규정 문서 목록 (최근에 올린 순)
    @GetMapping
    public ResponseEntity<List<RegulationDocumentResponse>> findAll() {
        return ResponseEntity.ok(regulationDocumentService.findAll());
    }
}
