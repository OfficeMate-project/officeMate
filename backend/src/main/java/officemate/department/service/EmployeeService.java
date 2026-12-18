package officemate.department.service;

import lombok.RequiredArgsConstructor;
import officemate.department.dto.EmployeeResponse;
import officemate.department.entity.Department;
import officemate.global.exception.BusinessException;
import officemate.department.exception.DepartmentErrorCode;
import officemate.department.repository.DepartmentRepository;
import officemate.user.entity.Role;
import officemate.user.entity.User;
import officemate.user.exception.UserErrorCode;
import officemate.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

// 2번 조직·직원 영역의 직원 조회와 부서 배정. (회원가입·로그인은 1번 UserService 담당)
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

    // 부서 없는 직원 목록 (부서 배정 화면용). 관리자 계정도 부서가 없으므로 USER 만 찾는다.
    public List<EmployeeResponse> getUnassignedUsers() {
        return userRepository.findAllByDepartmentIsNullAndRoleOrderByName(Role.USER).stream()
                .map(EmployeeResponse::from)
                .toList();
    }

    // 핵심 규칙: 부서 없는 직원만 배정한다. 한 명이라도 문제가 있으면 아무도 바꾸지 않는다.
    // 부서를 옮길 때는 해제한 뒤 다시 배정한다.
    @Transactional
    public List<EmployeeResponse> assignDepartment(Long departmentId, Set<Long> userIds) {
        Department department = departmentRepository.findById(departmentId)
                .orElseThrow(() -> new BusinessException(DepartmentErrorCode.DEPARTMENT_NOT_FOUND));

        // findAllById 는 없는 id 를 조용히 빼고 돌려주므로 개수로 확인한다.
        List<User> users = userRepository.findAllById(userIds);
        if (users.size() != userIds.size()) {
            throw new BusinessException(UserErrorCode.USER_NOT_FOUND);
        }
        if (users.stream().anyMatch(user -> user.getDepartment() != null)) {
            throw new BusinessException(DepartmentErrorCode.USER_ALREADY_IN_DEPARTMENT);
        }

        users.forEach(user -> user.changeDepartment(department));
        return users.stream().map(EmployeeResponse::from).toList();
    }

    // 핵심 규칙: 부서장은 해제할 수 없다. 그냥 빼면 소속이 아닌 사람이 부서장으로 남는다.
    // 이미 부서가 없으면 그대로 끝낸다. 승인된 휴가와 예약은 바뀌지 않는다.
    @Transactional
    public void removeFromDepartment(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(UserErrorCode.USER_NOT_FOUND));
        if (departmentRepository.existsByManagerId(userId)) {
            throw new BusinessException(DepartmentErrorCode.MANAGER_CANNOT_LEAVE_DEPARTMENT);
        }
        user.changeDepartment(null);
    }
}
