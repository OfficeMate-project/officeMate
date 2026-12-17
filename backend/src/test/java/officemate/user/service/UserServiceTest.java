package officemate.user.service;

import officemate.department.entity.Department;
import officemate.global.exception.BusinessException;
import officemate.user.dto.MyInfoResponse;
import officemate.user.entity.Role;
import officemate.user.entity.User;
import officemate.user.exception.UserErrorCode;
import officemate.user.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    private User user(Department department) {
        User user = User.builder()
                .email("kim@officemate.com")
                .password("encoded")
                .name("김직원")
                .phone("010-1234-5678")
                .department(department)
                .build();
        ReflectionTestUtils.setField(user, "id", 8L);
        return user;
    }

    @Test
    @DisplayName("부서가 있으면 부서 이름을 담는다")
    void withDepartment() {
        Department department = Mockito.mock(Department.class);
        given(department.getName()).willReturn("개발팀");
        given(userRepository.findById(8L)).willReturn(Optional.of(user(department)));

        MyInfoResponse response = userService.getMyInfo(8L);

        assertThat(response.id()).isEqualTo(8L);
        assertThat(response.name()).isEqualTo("김직원");
        assertThat(response.role()).isEqualTo(Role.USER);
        assertThat(response.annualLeave()).isEqualByComparingTo(new BigDecimal("15"));
        assertThat(response.departmentName()).isEqualTo("개발팀");
    }

    @Test
    @DisplayName("부서가 없으면 departmentName 은 null 이다")
    void withoutDepartment() {
        given(userRepository.findById(8L)).willReturn(Optional.of(user(null)));

        assertThat(userService.getMyInfo(8L).departmentName()).isNull();
    }

    @Test
    @DisplayName("직원이 없으면 USER_NOT_FOUND")
    void notFound() {
        given(userRepository.findById(8L)).willReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getMyInfo(8L))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(UserErrorCode.USER_NOT_FOUND);
    }
}
