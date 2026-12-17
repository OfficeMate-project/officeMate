package officemate.regulation.controller;

import lombok.RequiredArgsConstructor;
import officemate.regulation.dto.RegulationDocumentResponse;
import officemate.regulation.dto.RegulationSearchResponse;
import officemate.regulation.entity.RegulationCategory;
import officemate.regulation.service.RegulationDocumentService;
import officemate.regulation.service.RegulationSearchService;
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
    private final RegulationSearchService regulationSearchService;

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

    // 검색 테스트: 질문과 가까운 규정 문단 목록. category 를 주면 그 분류에서만 찾는다.
    // 예) GET /api/regulations/search?question=비밀번호는 며칠마다 바꾸나요&category=SECURITY_IT
    @GetMapping("/search")
    public ResponseEntity<List<RegulationSearchResponse>> search(
            @RequestParam("question") String question,
            @RequestParam(value = "category", required = false) RegulationCategory category) {
        return ResponseEntity.ok(regulationSearchService.search(question, category));
    }

    // 규정 문서 목록 (최근에 올린 순)
    @GetMapping
    public ResponseEntity<List<RegulationDocumentResponse>> findAll() {
        return ResponseEntity.ok(regulationDocumentService.findAll());
    }
}
