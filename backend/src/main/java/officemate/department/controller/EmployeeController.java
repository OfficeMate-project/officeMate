package officemate.department.controller;

import lombok.RequiredArgsConstructor;
import officemate.department.dto.EmployeeResponse;
import officemate.department.service.EmployeeService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 2번 조직·직원 영역: 직원 API
 *
 * 권한 (로그인은 1번 SecurityConfig 가 확인한다)
 *   - 로그인 사용자: 직원 검색
 *   - 관리자 전용: 부서 없는 직원 목록, 부서 해제 → @PreAuthorize("hasRole('ADMIN')")
 */
@RestController
@RequestMapping("/api/employees")
@RequiredArgsConstructor
public class EmployeeController {

    private final EmployeeService employeeService;

    // 직원 검색: 이름(부분 일치), 부서. 둘 다 선택이며 비우면 전체 조회.
    // 예) GET /api/employees?name=길동&departmentId=1
    @GetMapping
    public ResponseEntity<List<EmployeeResponse>> search(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Long departmentId) {
        return ResponseEntity.ok(employeeService.search(name, departmentId));
    }

    // 부서 없는 직원 목록 (이름순, 관리자 계정 제외)
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/unassigned")
    public ResponseEntity<List<EmployeeResponse>> getUnassigned() {
        return ResponseEntity.ok(employeeService.getUnassignedUsers());
    }

    // 부서 해제 → 204. 부서장이면 409
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}/department")
    public ResponseEntity<Void> removeFromDepartment(@PathVariable Long id) {
        employeeService.removeFromDepartment(id);
        return ResponseEntity.noContent().build();
    }
}
