package officemate.user.dto;

import officemate.department.entity.Department;
import officemate.user.entity.Role;
import officemate.user.entity.User;

import java.math.BigDecimal;

// 내 정보 응답. 프런트 api/auth.ts 의 MyInfo 와 같은 모양이다. password 는 절대 담지 않는다.
public record MyInfoResponse(
        Long id,
        String email,
        String name,
        String phone,
        Role role,
        BigDecimal annualLeave,
        String departmentName
) {

    public static MyInfoResponse from(User user) {
        Department department = user.getDepartment();
        return new MyInfoResponse(
                user.getId(),
                user.getEmail(),
                user.getName(),
                user.getPhone(),
                user.getRole(),
                user.getAnnualLeave(),
                department != null ? department.getName() : null
        );
    }
}
