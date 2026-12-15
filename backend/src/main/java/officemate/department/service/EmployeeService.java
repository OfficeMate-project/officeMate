package officemate.department.service;

import lombok.RequiredArgsConstructor;
import officemate.department.dto.EmployeeResponse;
import officemate.global.exception.BusinessException;
import officemate.department.exception.DepartmentErrorCode;
import officemate.department.repository.DepartmentRepository;
import officemate.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// 2번 조직·직원 영역의 직원 조회. (회원가입·로그인은 1번 UserService 담당)
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EmployeeService {

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;

    // 부서별 직원 목록. 없는 부서면 빈 목록 대신 404 를 준다.
    public List<EmployeeResponse> getUsersByDepartment(Long departmentId) {
        if (!departmentRepository.existsById(departmentId)) {
            throw new BusinessException(DepartmentErrorCode.DEPARTMENT_NOT_FOUND);
        }
        return userRepository.findAllByDepartmentId(departmentId).stream()
                .map(EmployeeResponse::from)
                .toList();
    }

    // 직원 검색 (이름 부분 일치, 부서). 조건을 비우면 전체 조회.
    public List<EmployeeResponse> search(String name, Long departmentId) {
        String keyword = (name == null || name.isBlank()) ? null : name.trim();
        return userRepository.search(keyword, departmentId).stream()
                .map(EmployeeResponse::from)
                .toList();
    }
}
