package officemate.user.repository;

import officemate.user.entity.Role;
import officemate.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

// 1번(인증) 담당과 함께 쓰는 Repository.
public interface UserRepository extends JpaRepository<User, Long> {

    // ===== 1번(인증) =====

    // 회원가입: 이메일 중복 검사
    boolean existsByEmail(String email);

    // 로그인: 이메일로 사용자 찾기 (없을 수 있어서 Optional)
    Optional<User> findByEmail(String email);

    // ===== 2번(조직·직원) =====

    // 핵심 규칙: 직원이 있는 부서는 삭제 금지
    boolean existsByDepartmentId(Long departmentId);

    // 부서별 직원 목록
    List<User> findAllByDepartmentId(Long departmentId);

    // 부서 없는 직원 목록 (이름순). 부서 번호가 users 에 있어 조인 없이 찾는다.
    List<User> findAllByDepartmentIsNullAndRoleOrderByName(Role role);

    // 직원 검색 (이름·부서). 조건이 null 이면 그 조건은 무시한다.
    // 결과에 부서명을 함께 보여 주므로 department 를 fetch join 한다.
    // 부서가 없는 직원도 검색되어야 하므로 left join 을 쓴다.
    @Query("""
            select u from User u
            left join fetch u.department d
            where (:name is null or u.name like concat('%', :name, '%'))
              and (:departmentId is null or d.id = :departmentId)
            order by u.name
            """)
    List<User> search(@Param("name") String name, @Param("departmentId") Long departmentId);
}
