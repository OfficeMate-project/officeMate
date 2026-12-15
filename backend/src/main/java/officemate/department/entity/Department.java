package officemate.department.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import officemate.user.entity.User;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "department")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Department {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String name;

    // 부서 대표 연락처 (챗봇 "부서 연락처 조회"에 사용)
    @Column(length = 20)
    private String phone;

    // 부서장: 부서당 1명. unique 로 한 사람이 여러 부서의 부서장이 되는 것을 막는다.
    // 부서를 처음 만들 때는 부서장이 없으므로 nullable.
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "manager_id", unique = true)
    private User manager;

    // 소속 직원 (조회 전용). 외래키는 User.department 가 관리한다.
    // cascade 를 쓰지 않는다: 부서를 지워도 직원이 함께 지워지면 안 된다.
    @OneToMany(mappedBy = "department")
    private List<User> users = new ArrayList<>();

    @Builder
    public Department(String name, String phone) {
        this.name = name;
        this.phone = phone;
    }

    public void update(String name, String phone) {
        this.name = name;
        this.phone = phone;
    }

    // "부서장은 이 부서 소속이어야 한다" 검사는 Service 에서 한다.
    public void assignManager(User manager) {
        this.manager = manager;
    }

    public void removeManager() {
        this.manager = null;
    }
}
