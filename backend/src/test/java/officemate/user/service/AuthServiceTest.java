package officemate.user.service;

import officemate.global.exception.BusinessException;
import officemate.user.dto.SignupRequest;
import officemate.user.dto.SignupResponse;
import officemate.user.entity.Role;
import officemate.user.entity.User;
import officemate.user.exception.UserErrorCode;
import officemate.user.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthService authService;

    @Nested
    @DisplayName("회원가입")
    class Signup {

        private final SignupRequest request =
                new SignupRequest("new@officemate.com", "password1234", "신입", "010-1234-5678");

        @Test
        @DisplayName("비밀번호를 암호화하고 USER, 연차 15일로 저장한다")
        void signup() {
            // given
            given(userRepository.existsByEmail("new@officemate.com")).willReturn(false);
            given(passwordEncoder.encode("password1234")).willReturn("ENCODED");
            given(userRepository.save(any(User.class))).willAnswer(invocation -> invocation.getArgument(0));

            // when
            SignupResponse response = authService.signup(request);

            // then
            ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
            verify(userRepository).save(captor.capture());
            User saved = captor.getValue();

            assertThat(saved.getPassword()).isEqualTo("ENCODED");
            assertThat(saved.getRole()).isEqualTo(Role.USER);
            assertThat(saved.getAnnualLeave()).isEqualByComparingTo(new BigDecimal("15"));
            assertThat(saved.getDepartment()).isNull();
            assertThat(response.email()).isEqualTo("new@officemate.com");
        }

        @Test
        @DisplayName("이미 있는 이메일이면 DUPLICATE_EMAIL 예외를 던지고 저장하지 않는다")
        void duplicateEmail() {
            // given
            given(userRepository.existsByEmail("new@officemate.com")).willReturn(true);

            // when & then
            assertThatThrownBy(() -> authService.signup(request))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(UserErrorCode.DUPLICATE_EMAIL);
            verify(userRepository, never()).save(any());
        }
    }
}
