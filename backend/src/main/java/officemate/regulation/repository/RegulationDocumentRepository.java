package officemate.regulation.repository;

import officemate.regulation.entity.RegulationDocument;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RegulationDocumentRepository extends JpaRepository<RegulationDocument, Long> {
}
