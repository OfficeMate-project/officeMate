package officemate.regulation.repository;

import officemate.regulation.entity.RegulationDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RegulationDocumentRepository extends JpaRepository<RegulationDocument, Long> {

    // 최근에 올린 문서가 먼저 오도록 정렬한 전체 목록
    List<RegulationDocument> findAllByOrderByUploadedAtDesc();

    // 같은 이름으로 올린 문서들. 다시 올릴 때 옛 문서를 찾는 데 쓴다.
    List<RegulationDocument> findAllByFileName(String fileName);
}
