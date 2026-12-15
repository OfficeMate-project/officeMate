package officemate.department.dto;

import officemate.department.entity.Department;
import officemate.user.entity.User;

// 챗봇용: 부서 담당자(부서장)·연락처
public record DepartmentContactResponse(
        String departmentName,
        String phone,
        String managerName,
        String managerPhone,
        String managerEmail
) {

    public static DepartmentContactResponse from(Department department) {
        User manager = department.getManager();
        return new DepartmentContactResponse(
                department.getName(),
                department.getPhone(),
                manager != null ? manager.getName() : null,
                manager != null ? manager.getPhone() : null,
                manager != null ? manager.getEmail() : null
        );
    }
}
