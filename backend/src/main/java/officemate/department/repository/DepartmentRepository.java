package officemate.department.repository;

import officemate.department.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DepartmentRepository extends JpaRepository<Department, Long> {

    // 부서 생성·수정 시 이름 중복 검사
    boolean existsByName(String name);

    // 부서 상세 + 부서장을 한 번의 쿼리로 조회 (fetch join)
    // 부서장이 없는 부서도 조회되어야 하므로 left join 을 쓴다.
    @Query("select d from Department d left join fetch d.manager where d.id = :id")
    Optional<Department> findWithManagerById(@Param("id") Long id);

    // 부서 목록 + 부서장 (fetch join 으로 N+1 방지)
    @Query("select d from Department d left join fetch d.manager order by d.name")
    List<Department> findAllWithManager();

    // 챗봇용: 부서 이름으로 부서 + 부서장 연락처 조회
    @Query("select d from Department d left join fetch d.manager where d.name = :name")
    Optional<Department> findWithManagerByName(@Param("name") String name);

    // 이 직원이 어떤 부서의 부서장인지 (manager.id 로 검색)
    boolean existsByManagerId(Long userId);
}
