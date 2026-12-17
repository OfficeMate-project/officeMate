package officemate.user.controller;

import lombok.RequiredArgsConstructor;
import officemate.global.security.AuthUser;
import officemate.user.dto.MyInfoResponse;
import officemate.user.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 1번 인증: 내 정보 (로그인 필요)
 *
 *   GET /api/users/me
 *   → 200 {"id": 8, "email": "...", "name": "...", "phone": "...", "role": "USER",
 *          "annualLeave": 15.0, "departmentName": "개발팀"}
 *
 * 누구의 정보인지는 토큰의 직원 id 로만 정한다.
 */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    public ResponseEntity<MyInfoResponse> getMyInfo(@AuthenticationPrincipal AuthUser authUser) {
        return ResponseEntity.ok(userService.getMyInfo(authUser.id()));
    }
}
