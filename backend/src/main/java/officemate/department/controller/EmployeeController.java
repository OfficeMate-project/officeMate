package officemate.department.controller;

import lombok.RequiredArgsConstructor;
import officemate.department.dto.EmployeeResponse;
import officemate.department.service.EmployeeService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 2번 조직·직원 영역: 직원 검색 API
 *
 * 권한: 로그인 사용자 누구나 (관리자 전용 아님). 로그인은 1번 SecurityConfig 가 확인한다.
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
}
