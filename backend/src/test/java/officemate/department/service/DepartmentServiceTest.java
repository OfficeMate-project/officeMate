package officemate.department.service;

import officemate.department.dto.DepartmentRequest;
import officemate.department.dto.DepartmentResponse;
import officemate.department.entity.Department;
import officemate.user.entity.User;
import officemate.global.exception.BusinessException;
import officemate.department.exception.DepartmentErrorCode;
import officemate.user.exception.UserErrorCode;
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

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class DepartmentServiceTest {

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private DepartmentService departmentService;

    @Nested
    @DisplayName("부서 삭제 (핵심 규칙 1: 직원 있는 부서 삭제 금지)")
    class Delete {

        @Test
        @DisplayName("직원이 없는 부서는 삭제된다")
        void deleteEmptyDepartment() {
            // given
            Department department = createDepartment(1L, "개발팀");
            given(departmentRepository.findById(1L)).willReturn(Optional.of(department));
            given(userRepository.existsByDepartmentId(1L)).willReturn(false);

            // when
            departmentService.delete(1L);

            // then
            verify(departmentRepository).delete(department);
        }

        @Test
        @DisplayName("직원이 있는 부서는 삭제할 수 없다")
        void deleteDepartmentWithUsers() {
            // given
            Department department = createDepartment(1L, "개발팀");
            given(departmentRepository.findById(1L)).willReturn(Optional.of(department));
            given(userRepository.existsByDepartmentId(1L)).willReturn(true);

            // when & then
            assertThatThrownBy(() -> departmentService.delete(1L))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(DepartmentErrorCode.DEPARTMENT_HAS_USERS);
            verify(departmentRepository, never()).delete(any());
        }

        @Test
        @DisplayName("없는 부서를 삭제하면 DEPARTMENT_NOT_FOUND")
        void deleteNotFound() {
            // given
            given(departmentRepository.findById(99L)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> departmentService.delete(99L))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(DepartmentErrorCode.DEPARTMENT_NOT_FOUND);
        }
    }

    @Nested
    @DisplayName("부서장 지정 (핵심 규칙 2: 부서장은 부서당 1명, 소속 직원만)")
    class AssignManager {

        @Test
        @DisplayName("소속 직원을 부서장으로 지정한다")
        void assignMember() {
            // given
            Department department = createDepartment(1L, "개발팀");
            User user = createUser(10L, "홍길동", department);
            given(departmentRepository.findWithManagerById(1L)).willReturn(Optional.of(department));
            given(userRepository.findById(10L)).willReturn(Optional.of(user));

            // when
            DepartmentResponse response = departmentService.assignManager(1L, 10L);

            // then
            assertThat(response.managerId()).isEqualTo(10L);
            assertThat(response.managerName()).isEqualTo("홍길동");
            assertThat(department.getManager()).isSameAs(user);
        }

        @Test
        @DisplayName("기존 부서장이 있으면 새 부서장으로 교체된다")
        void replaceManager() {
            // given
            Department department = createDepartment(1L, "개발팀");
            User oldManager = createUser(10L, "홍길동", department);
            User newManager = createUser(11L, "김철수", department);
            department.assignManager(oldManager);
            given(departmentRepository.findWithManagerById(1L)).willReturn(Optional.of(department));
            given(userRepository.findById(11L)).willReturn(Optional.of(newManager));

            // when
            departmentService.assignManager(1L, 11L);

            // then
            assertThat(department.getManager()).isSameAs(newManager);
        }

        @Test
        @DisplayName("다른 부서 직원은 부서장으로 지정할 수 없다")
        void assignOtherDepartmentUser() {
            // given
            Department department = createDepartment(1L, "개발팀");
            Department otherDepartment = createDepartment(2L, "인사팀");
            User user = createUser(10L, "홍길동", otherDepartment);
            given(departmentRepository.findWithManagerById(1L)).willReturn(Optional.of(department));
            given(userRepository.findById(10L)).willReturn(Optional.of(user));

            // when & then
            assertThatThrownBy(() -> departmentService.assignManager(1L, 10L))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(DepartmentErrorCode.MANAGER_NOT_IN_DEPARTMENT);
            assertThat(department.getManager()).isNull();
        }

        @Test
        @DisplayName("부서가 없는 직원은 부서장으로 지정할 수 없다")
        void assignUserWithoutDepartment() {
            // given
            Department department = createDepartment(1L, "개발팀");
            User user = createUser(10L, "홍길동", null);
            given(departmentRepository.findWithManagerById(1L)).willReturn(Optional.of(department));
            given(userRepository.findById(10L)).willReturn(Optional.of(user));

            // when & then
            assertThatThrownBy(() -> departmentService.assignManager(1L, 10L))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(DepartmentErrorCode.MANAGER_NOT_IN_DEPARTMENT);
        }

        @Test
        @DisplayName("없는 직원을 지정하면 USER_NOT_FOUND")
        void assignNotFoundUser() {
            // given
            Department department = createDepartment(1L, "개발팀");
            given(departmentRepository.findWithManagerById(1L)).willReturn(Optional.of(department));
            given(userRepository.findById(99L)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> departmentService.assignManager(1L, 99L))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(UserErrorCode.USER_NOT_FOUND);
        }
    }

    @Nested
    @DisplayName("부서 생성")
    class Create {

        @Test
        @DisplayName("이름이 겹치지 않으면 부서를 생성한다")
        void create() {
            // given
            DepartmentRequest request = new DepartmentRequest("개발팀", "02-123-4567");
            given(departmentRepository.existsByName("개발팀")).willReturn(false);
            given(departmentRepository.save(any(Department.class))).will(returnsFirstArg());

            // when
            DepartmentResponse response = departmentService.create(request);

            // then
            assertThat(response.name()).isEqualTo("개발팀");
            assertThat(response.phone()).isEqualTo("02-123-4567");
            assertThat(response.managerId()).isNull();
            verify(departmentRepository).save(any(Department.class));
        }

        @Test
        @DisplayName("이미 있는 부서 이름이면 생성할 수 없다")
        void createDuplicateName() {
            // given
            DepartmentRequest request = new DepartmentRequest("개발팀", null);
            given(departmentRepository.existsByName("개발팀")).willReturn(true);

            // when & then
            assertThatThrownBy(() -> departmentService.create(request))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(DepartmentErrorCode.DUPLICATE_DEPARTMENT_NAME);
            verify(departmentRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("부서 수정")
    class Update {

        @Test
        @DisplayName("이름은 그대로 두고 연락처만 바꾸면 중복 검사를 하지 않는다")
        void updatePhoneOnly() {
            // given
            Department department = createDepartment(1L, "개발팀");
            given(departmentRepository.findWithManagerById(1L)).willReturn(Optional.of(department));

            // when
            DepartmentResponse response = departmentService.update(1L, new DepartmentRequest("개발팀", "02-999-9999"));

            // then
            assertThat(response.phone()).isEqualTo("02-999-9999");
            verify(departmentRepository, never()).existsByName(any());
        }

        @Test
        @DisplayName("다른 부서의 이름으로 바꿀 수 없다")
        void updateDuplicateName() {
            // given
            Department department = createDepartment(1L, "개발팀");
            given(departmentRepository.findWithManagerById(1L)).willReturn(Optional.of(department));
            given(departmentRepository.existsByName("인사팀")).willReturn(true);

            // when & then
            assertThatThrownBy(() -> departmentService.update(1L, new DepartmentRequest("인사팀", null)))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(DepartmentErrorCode.DUPLICATE_DEPARTMENT_NAME);
            assertThat(department.getName()).isEqualTo("개발팀");
        }
    }

    @Nested
    @DisplayName("부서장 해제")
    class RemoveManager {

        @Test
        @DisplayName("부서장을 해제하면 부서장이 없어진다")
        void removeManager() {
            // given
            Department department = createDepartment(1L, "개발팀");
            department.assignManager(createUser(10L, "홍길동", department));
            given(departmentRepository.findById(1L)).willReturn(Optional.of(department));

            // when
            departmentService.removeManager(1L);

            // then
            assertThat(department.getManager()).isNull();
        }
    }

    @Nested
    @DisplayName("부서장 여부 확인")
    class IsManager {

        @Test
        @DisplayName("부서장으로 지정된 직원이면 true를 반환한다")
        void managerReturnsTrue() {
            // given
            given(departmentRepository.existsByManagerId(6L)).willReturn(true);

            // when
            boolean result = departmentService.isManager(6L);

            // then
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("부서장이 아닌 직원이면 false를 반환한다")
        void nonManagerReturnsFalse() {
            // given
            given(departmentRepository.existsByManagerId(8L)).willReturn(false);

            // when
            boolean result = departmentService.isManager(8L);

            // then
            assertThat(result).isFalse();
        }
    }

    // ---- 픽스처 ----
    // 엔티티 id 는 DB 가 만들기 때문에 mock 테스트에서는 직접 넣어 준다.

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
