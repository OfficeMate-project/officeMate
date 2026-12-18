package officemate.department.service;

import officemate.department.dto.EmployeeResponse;
import officemate.department.entity.Department;
import officemate.user.entity.Role;
import officemate.user.entity.User;
import officemate.user.exception.UserErrorCode;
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
import java.util.Optional;
import java.util.Set;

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

    @Nested
    @DisplayName("부서 없는 직원 목록")
    class GetUnassignedUsers {

        @Test
        @DisplayName("관리자를 뺀 USER 만 조회하고 부서는 null 이다")
        void getUnassigned() {
            // given
            given(userRepository.findAllByDepartmentIsNullAndRoleOrderByName(Role.USER))
                    .willReturn(List.of(createUser(11L, "한지민", null)));

            // when
            List<EmployeeResponse> result = employeeService.getUnassignedUsers();

            // then
            assertThat(result).extracting(EmployeeResponse::name).containsExactly("한지민");
            assertThat(result.get(0).departmentId()).isNull();
        }
    }

    @Nested
    @DisplayName("부서 배정")
    class AssignDepartment {

        @Test
        @DisplayName("부서 없는 직원 여러 명을 한 번에 배정한다")
        void assign() {
            // given
            Department department = createDepartment(4L, "영업팀");
            User first = createUser(11L, "한지민", null);
            User second = createUser(12L, "신입", null);
            given(departmentRepository.findById(4L)).willReturn(Optional.of(department));
            given(userRepository.findAllById(Set.of(11L, 12L))).willReturn(List.of(first, second));

            // when
            List<EmployeeResponse> result = employeeService.assignDepartment(4L, Set.of(11L, 12L));

            // then
            assertThat(first.getDepartment()).isSameAs(department);
            assertThat(second.getDepartment()).isSameAs(department);
            assertThat(result).hasSize(2).allMatch(e -> "영업팀".equals(e.departmentName()));
        }

        @Test
        @DisplayName("이미 부서가 있는 직원이 섞이면 USER_ALREADY_IN_DEPARTMENT, 아무도 바뀌지 않는다")
        void alreadyInDepartment() {
            // given
            Department sales = createDepartment(4L, "영업팀");
            Department dev = createDepartment(3L, "개발팀");
            User unassigned = createUser(11L, "한지민", null);
            User developer = createUser(8L, "정민재", dev);
            given(departmentRepository.findById(4L)).willReturn(Optional.of(sales));
            given(userRepository.findAllById(Set.of(11L, 8L))).willReturn(List.of(unassigned, developer));

            // when & then
            assertThatThrownBy(() -> employeeService.assignDepartment(4L, Set.of(11L, 8L)))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(DepartmentErrorCode.USER_ALREADY_IN_DEPARTMENT);
            assertThat(unassigned.getDepartment()).isNull();
            assertThat(developer.getDepartment()).isSameAs(dev);
        }

        @Test
        @DisplayName("없는 직원이 섞이면 USER_NOT_FOUND, 아무도 바뀌지 않는다")
        void userNotFound() {
            // given
            User unassigned = createUser(11L, "한지민", null);
            given(departmentRepository.findById(4L)).willReturn(Optional.of(createDepartment(4L, "영업팀")));
            given(userRepository.findAllById(Set.of(11L, 99L))).willReturn(List.of(unassigned));

            // when & then
            assertThatThrownBy(() -> employeeService.assignDepartment(4L, Set.of(11L, 99L)))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(UserErrorCode.USER_NOT_FOUND);
            assertThat(unassigned.getDepartment()).isNull();
        }

        @Test
        @DisplayName("없는 부서면 DEPARTMENT_NOT_FOUND")
        void departmentNotFound() {
            // given
            given(departmentRepository.findById(99L)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> employeeService.assignDepartment(99L, Set.of(11L)))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(DepartmentErrorCode.DEPARTMENT_NOT_FOUND);
        }
    }

    @Nested
    @DisplayName("부서 해제")
    class RemoveFromDepartment {

        @Test
        @DisplayName("일반 직원은 부서 없음이 된다")
        void remove() {
            // given
            User user = createUser(8L, "정민재", createDepartment(3L, "개발팀"));
            given(userRepository.findById(8L)).willReturn(Optional.of(user));
            given(departmentRepository.existsByManagerId(8L)).willReturn(false);

            // when
            employeeService.removeFromDepartment(8L);

            // then
            assertThat(user.getDepartment()).isNull();
        }

        @Test
        @DisplayName("부서장이면 MANAGER_CANNOT_LEAVE_DEPARTMENT, 부서는 그대로다")
        void manager() {
            // given
            Department dev = createDepartment(3L, "개발팀");
            User manager = createUser(6L, "홍길동", dev);
            given(userRepository.findById(6L)).willReturn(Optional.of(manager));
            given(departmentRepository.existsByManagerId(6L)).willReturn(true);

            // when & then
            assertThatThrownBy(() -> employeeService.removeFromDepartment(6L))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(DepartmentErrorCode.MANAGER_CANNOT_LEAVE_DEPARTMENT);
            assertThat(manager.getDepartment()).isSameAs(dev);
        }

        @Test
        @DisplayName("이미 부서가 없으면 오류 없이 끝난다")
        void alreadyUnassigned() {
            // given
            User user = createUser(11L, "한지민", null);
            given(userRepository.findById(11L)).willReturn(Optional.of(user));
            given(departmentRepository.existsByManagerId(11L)).willReturn(false);

            // when
            employeeService.removeFromDepartment(11L);

            // then
            assertThat(user.getDepartment()).isNull();
        }

        @Test
        @DisplayName("없는 직원이면 USER_NOT_FOUND")
        void userNotFound() {
            // given
            given(userRepository.findById(99L)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> employeeService.removeFromDepartment(99L))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(UserErrorCode.USER_NOT_FOUND);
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
