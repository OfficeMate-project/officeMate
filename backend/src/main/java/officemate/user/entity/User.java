package officemate.user.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import officemate.department.entity.Department;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

// "user" 는 DB 예약어와 겹칠 수 있어 테이블 이름을 users 로 둔다.
@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User {

    private static final BigDecimal DEFAULT_ANNUAL_LEAVE = new BigDecimal("15");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String email;

    // BCrypt 로 암호화한 값 (1번 인증 담당)
    @Column(nullable = false)
    private String password;

    @Column(nullable = false, length = 30)
    private String name;

    @Column(length = 20)
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Role role;

    // 연차 일수. 반차가 0.5일이라 BigDecimal 을 쓴다. (3번 휴가 담당이 사용)
    @Column(nullable = false, precision = 4, scale = 1)
    private BigDecimal annualLeave;

    // 소속 부서. 관리자나 신규 가입자는 부서가 없을 수 있어 nullable.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id")
    private Department department;

    @Builder
    public User(String email, String password, String name, String phone,
                Role role, BigDecimal annualLeave, Department department) {
        this.email = email;
        this.password = password;
        this.name = name;
        this.phone = phone;
        this.role = (role != null) ? role : Role.USER;
        this.annualLeave = (annualLeave != null) ? annualLeave : DEFAULT_ANNUAL_LEAVE;
        this.department = department;
    }

    public void changeDepartment(Department department) {
        this.department = department;
    }
}
