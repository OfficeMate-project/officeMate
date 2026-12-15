package officemate.department.dto;

import officemate.department.entity.Department;
import officemate.user.entity.User;

// 부서 목록·상세 응답. 부서장이 없으면 managerId, managerName 은 null.
public record DepartmentResponse(
        Long id,
        String name,
        String phone,
        Long managerId,
        String managerName
) {

    // manager 는 LAZY 라서, 부서장 이름까지 쓰려면 fetch join 으로 조회한 Department 를 넘겨야 N+1 이 없다.
    public static DepartmentResponse from(Department department) {
        User manager = department.getManager();
        return new DepartmentResponse(
                department.getId(),
                department.getName(),
                department.getPhone(),
                manager != null ? manager.getId() : null,
                manager != null ? manager.getName() : null
        );
    }
}
