package officemate.user.service;

import lombok.RequiredArgsConstructor;
import officemate.global.exception.BusinessException;
import officemate.global.security.jwt.JwtService;
import officemate.user.dto.LoginRequest;
import officemate.user.dto.LoginResponse;
import officemate.user.dto.SignupRequest;
import officemate.user.dto.SignupResponse;
import officemate.user.entity.User;
import officemate.user.exception.UserErrorCode;
import officemate.user.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 1번 인증: 회원가입, 로그인
 *
 * 회원가입 흐름
 *   1) 이메일 중복 확인 → 겹치면 409 DUPLICATE_EMAIL
 *   2) 비밀번호를 BCrypt 로 암호화
 *   3) 역할 USER, 부서 없음으로 저장 (부서는 관리자가 나중에 지정)
 *
 * 로그인 흐름
 *   1) 이메일로 직원 찾기 → 없으면 401 INVALID_CREDENTIALS
 *   2) 비밀번호 비교 → 틀리면 같은 401 INVALID_CREDENTIALS
 *   3) 직원 id 와 역할을 담은 JWT 발급
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    public SignupResponse signup(SignupRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new BusinessException(UserErrorCode.DUPLICATE_EMAIL);
        }

        User user = User.builder()
                .email(request.email())
                .password(passwordEncoder.encode(request.password()))
                .name(request.name())
                .phone(request.phone())
                .build();

        return SignupResponse.from(userRepository.save(user));
    }

    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new BusinessException(UserErrorCode.INVALID_CREDENTIALS));

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new BusinessException(UserErrorCode.INVALID_CREDENTIALS);
        }

        return new LoginResponse(jwtService.createAccessToken(user.getId(), user.getRole()));
    }
}
