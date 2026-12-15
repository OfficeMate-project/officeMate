package officemate.department.service;

import officemate.department.dto.EmployeeResponse;
import officemate.department.entity.Department;
import officemate.user.entity.User;
import officemate.global.exception.BusinessException;
import officemate.department.exception.DepartmentErrorCode;
import officemate.department.repository.DepartmentRepository;
import officemate.user.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private DepartmentRepository departmentRepository;

    @InjectMocks
    private EmployeeService employeeService;

    @Nested
    @DisplayName("부서별 직원 목록")
    class GetUsersByDepartment {

        @Test
        @DisplayName("부서의 직원 목록을 반환한다")
        void getUsers() {
            // given
            Department department = createDepartment(1L, "개발팀");
            given(departmentRepository.existsById(1L)).willReturn(true);
            given(userRepository.findAllByDepartmentId(1L)).willReturn(List.of(
                    createUser(10L, "홍길동", department),
                    createUser(11L, "김철수", department)
            ));

            // when
            List<EmployeeResponse> result = employeeService.getUsersByDepartment(1L);

            // then
            assertThat(result).extracting(EmployeeResponse::name)
                    .containsExactly("홍길동", "김철수");
            assertThat(result).allMatch(e -> "개발팀".equals(e.departmentName()));
        }

        @Test
        @DisplayName("없는 부서면 DEPARTMENT_NOT_FOUND")
        void departmentNotFound() {
            // given
            given(departmentRepository.existsById(99L)).willReturn(false);

            // when & then
            assertThatThrownBy(() -> employeeService.getUsersByDepartment(99L))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(DepartmentErrorCode.DEPARTMENT_NOT_FOUND);
        }
    }

    @Nested
    @DisplayName("직원 검색")
    class Search {

        @Test
        @DisplayName("이름이 공백이면 이름 조건 없이 검색한다")
        void blankName() {
            // when
            employeeService.search("   ", 1L);

            // then
            verify(userRepository).search(null, 1L);
        }

        @Test
        @DisplayName("이름 앞뒤 공백을 제거하고 검색한다")
        void trimName() {
            // when
            employeeService.search("  홍길동 ", null);

            // then
            verify(userRepository).search("홍길동", null);
        }
    }

    // ---- 픽스처 ----

    private Department createDepartment(Long id, String name) {
        Department department = Department.builder().name(name).build();
        ReflectionTestUtils.setField(department, "id", id);
        return department;
    }

    private User createUser(Long id, String name, Department department) {
        User user = User.builder()
                .email(name + "@officemate.com")
                .password("encoded")
                .name(name)
                .department(department)
                .build();
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }
}
