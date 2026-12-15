package officemate.department.service;

import lombok.RequiredArgsConstructor;
import officemate.department.dto.DepartmentContactResponse;
import officemate.department.dto.DepartmentRequest;
import officemate.department.dto.DepartmentResponse;
import officemate.department.entity.Department;
import officemate.user.entity.User;
import officemate.global.exception.BusinessException;
import officemate.department.exception.DepartmentErrorCode;
import officemate.user.exception.UserErrorCode;
import officemate.department.repository.DepartmentRepository;
import officemate.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;

    @Transactional
    public DepartmentResponse create(DepartmentRequest request) {
        if (departmentRepository.existsByName(request.name())) {
            throw new BusinessException(DepartmentErrorCode.DUPLICATE_DEPARTMENT_NAME);
        }
        Department department = Department.builder()
                .name(request.name())
                .phone(request.phone())
                .build();
        return DepartmentResponse.from(departmentRepository.save(department));
    }

    public List<DepartmentResponse> findAll() {
        return departmentRepository.findAllWithManager().stream()
                .map(DepartmentResponse::from)
                .toList();
    }

    public DepartmentResponse findById(Long id) {
        return DepartmentResponse.from(getDepartmentWithManager(id));
    }

    @Transactional
    public DepartmentResponse update(Long id, DepartmentRequest request) {
        Department department = getDepartmentWithManager(id);

        // 이름이 바뀔 때만 중복 검사 (자기 자신의 이름과 비교되지 않도록)
        boolean nameChanged = !department.getName().equals(request.name());
        if (nameChanged && departmentRepository.existsByName(request.name())) {
            throw new BusinessException(DepartmentErrorCode.DUPLICATE_DEPARTMENT_NAME);
        }

        // 변경 감지(dirty checking)로 트랜잭션 종료 시 UPDATE 된다.
        department.update(request.name(), request.phone());
        return DepartmentResponse.from(department);
    }

    // 핵심 규칙 1: 직원이 있는 부서는 삭제할 수 없다.
    // 부서장도 그 부서 직원이므로, 직원이 없으면 부서장도 없다.
    @Transactional
    public void delete(Long id) {
        Department department = getDepartment(id);
        if (userRepository.existsByDepartmentId(id)) {
            throw new BusinessException(DepartmentErrorCode.DEPARTMENT_HAS_USERS);
        }
        departmentRepository.delete(department);
    }

    // 핵심 규칙 2: 부서장은 부서당 1명이며, 그 부서 소속 직원이어야 한다.
    // manager_id 컬럼이 하나라서 새로 지정하면 기존 부서장은 자동으로 교체된다.
    @Transactional
    public DepartmentResponse assignManager(Long departmentId, Long userId) {
        Department department = getDepartmentWithManager(departmentId);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(UserErrorCode.USER_NOT_FOUND));

        // equals 대신 id 로 비교한다. LAZY 프록시는 equals 가 실패할 수 있고,
        // 프록시의 getId() 는 추가 쿼리를 내지 않는다.
        Department userDepartment = user.getDepartment();
        if (userDepartment == null || !userDepartment.getId().equals(departmentId)) {
            throw new BusinessException(DepartmentErrorCode.MANAGER_NOT_IN_DEPARTMENT);
        }

        department.assignManager(user);
        return DepartmentResponse.from(department);
    }

    @Transactional
    public void removeManager(Long departmentId) {
        getDepartment(departmentId).removeManager();
    }

    // 부서장 여부 (1번 내 정보, 3번 부서장 대기 목록, 화면 메뉴 표시에 사용)
    // Role 에는 부서장이 없고, Department.manager 로 판단한다.
    public boolean isManager(Long userId) {
        return departmentRepository.existsByManagerId(userId);
    }

    // 챗봇 제공용: 부서 이름으로 담당자·연락처 조회
    public DepartmentContactResponse getContact(String departmentName) {
        Department department = departmentRepository.findWithManagerByName(departmentName)
                .orElseThrow(() -> new BusinessException(DepartmentErrorCode.DEPARTMENT_NOT_FOUND));
        return DepartmentContactResponse.from(department);
    }

    private Department getDepartment(Long id) {
        return departmentRepository.findById(id)
                .orElseThrow(() -> new BusinessException(DepartmentErrorCode.DEPARTMENT_NOT_FOUND));
    }

    private Department getDepartmentWithManager(Long id) {
        return departmentRepository.findWithManagerById(id)
                .orElseThrow(() -> new BusinessException(DepartmentErrorCode.DEPARTMENT_NOT_FOUND));
    }
}
