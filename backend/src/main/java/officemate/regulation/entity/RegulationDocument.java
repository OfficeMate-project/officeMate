package officemate.regulation.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

// 업로드한 규정 문서의 목록 정보.
// 문서 내용은 잘게 잘라 PGvector 에 넣으므로 여기에는 저장하지 않는다.
@Entity
@Table(name = "regulation_document")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RegulationDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String fileName;

    // 순서 번호가 아니라 상수 이름으로 저장한다. 분류 순서를 바꿔도 기존 데이터가 어긋나지 않는다.
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RegulationCategory category;

    // 처음 저장될 때 현재 시각이 자동으로 들어간다.
    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime uploadedAt;

    @Builder
    public RegulationDocument(String fileName, RegulationCategory category) {
        this.fileName = fileName;
        this.category = category;
    }
}
