package officemate.user.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import officemate.user.dto.LoginRequest;
import officemate.user.dto.LoginResponse;
import officemate.user.dto.SignupRequest;
import officemate.user.dto.SignupResponse;
import officemate.user.service.AuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

/**
 * 1번 인증 API (로그인 없이 호출할 수 있다)
 *
 * 회원가입
 *   POST /api/auth/signup
 *   {"email": "test@officemate.com", "password": "password1234", "name": "테스트", "phone": "010-1234-5678"}
 *
 * 로그인
 *   POST /api/auth/login
 *   {"email": "test@officemate.com", "password": "password1234"}
 *   → 200 {"accessToken": "eyJ..."}
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/signup")
    public ResponseEntity<SignupResponse> signup(@Valid @RequestBody SignupRequest request) {
        SignupResponse response = authService.signup(request);
        return ResponseEntity.created(URI.create("/api/users/" + response.id()))
                .body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }
}
