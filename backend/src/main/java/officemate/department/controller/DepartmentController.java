package officemate.department.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import officemate.department.dto.DepartmentRequest;
import officemate.department.dto.DepartmentResponse;
import officemate.department.dto.DepartmentUsersRequest;
import officemate.department.dto.EmployeeResponse;
import officemate.department.dto.ManagerAssignRequest;
import officemate.department.service.DepartmentService;
import officemate.department.service.EmployeeService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/**
 * 2번 조직·직원 영역: 부서 API
 *
 * 권한 (로그인은 1번 SecurityConfig 가 확인한다)
 *   - 관리자 전용: 부서 생성·수정·삭제, 부서장 지정·해제, 직원 배정 → @PreAuthorize("hasRole('ADMIN')")
 *                  관리자가 아니면 403 FORBIDDEN
 *   - 로그인 사용자: 부서 목록·상세, 부서별 직원 목록
 */
@RestController
@RequestMapping("/api/departments")
@RequiredArgsConstructor
public class DepartmentController {

    private final DepartmentService departmentService;
    private final EmployeeService employeeService;

    // 부서 생성 → 201 Created + Location 헤더
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<DepartmentResponse> create(@Valid @RequestBody DepartmentRequest request) {
        DepartmentResponse response = departmentService.create(request);
        return ResponseEntity.created(URI.create("/api/departments/" + response.id()))
                .body(response);
    }

    // 부서 목록 (부서장 포함, 이름순)
    @GetMapping
    public ResponseEntity<List<DepartmentResponse>> findAll() {
        return ResponseEntity.ok(departmentService.findAll());
    }

    // 부서 상세
    @GetMapping("/{id}")
    public ResponseEntity<DepartmentResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(departmentService.findById(id));
    }

    // 부서 수정 (이름, 연락처 전체 수정)
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public ResponseEntity<DepartmentResponse> update(@PathVariable Long id,
                                                     @Valid @RequestBody DepartmentRequest request) {
        return ResponseEntity.ok(departmentService.update(id, request));
    }

    // 부서 삭제 → 204 No Content (직원이 있으면 409 DEPARTMENT_HAS_USERS)
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        departmentService.delete(id);
        return ResponseEntity.noContent().build();
    }

    // 부서장 지정 (부서당 1명이라 기존 부서장은 교체된다)
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}/manager")
    public ResponseEntity<DepartmentResponse> assignManager(@PathVariable Long id,
                                                            @Valid @RequestBody ManagerAssignRequest request) {
        return ResponseEntity.ok(departmentService.assignManager(id, request.userId()));
    }

    // 부서장 해제 → 204 No Content
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}/manager")
    public ResponseEntity<Void> removeManager(@PathVariable Long id) {
        departmentService.removeManager(id);
        return ResponseEntity.noContent().build();
    }

    // 부서별 직원 목록
    @GetMapping("/{id}/users")
    public ResponseEntity<List<EmployeeResponse>> getUsers(@PathVariable Long id) {
        return ResponseEntity.ok(employeeService.getUsersByDepartment(id));
    }

    // 부서 없는 직원을 한 명 이상 배정. 한 명이라도 안 되면 전원 취소된다.
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/{id}/users")
    public ResponseEntity<List<EmployeeResponse>> assignUsers(@PathVariable Long id,
                                                              @Valid @RequestBody DepartmentUsersRequest request) {
        return ResponseEntity.ok(employeeService.assignDepartment(id, request.userIds()));
    }
}
