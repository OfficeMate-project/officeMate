package officemate.department.dto;

import officemate.department.entity.Department;
import officemate.user.entity.User;

// 직원 목록·검색 응답. password 는 절대 담지 않는다.
public record EmployeeResponse(
        Long id,
        String name,
        String email,
        String phone,
        Long departmentId,
        String departmentName
) {

    public static EmployeeResponse from(User user) {
        Department department = user.getDepartment();
        return new EmployeeResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getPhone(),
                department != null ? department.getId() : null,
                department != null ? department.getName() : null
        );
    }
}
