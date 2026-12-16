package officemate.global.security;

import officemate.global.security.jwt.JwtService;
import officemate.user.entity.Role;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 실제 SecurityConfig 와 JWT 필터로 어떤 요청이 통과하고 막히는지 확인한다.
 * 다른 컨트롤러 대신 테스트용 컨트롤러(TestController)만 띄운다.
 */
@WebMvcTest(controllers = SecurityConfigTest.TestController.class)
@Import({SecurityConfig.class, SecurityErrorHandler.class, JwtService.class, SecurityConfigTest.TestController.class})
class SecurityConfigTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JwtService jwtService;

    @TestComponent
    @RestController
    static class TestController {

        @PostMapping("/api/auth/login")
        String login() {
            return "login";
        }

        @GetMapping("/api/test/me")
        String me(@AuthenticationPrincipal AuthUser user, Principal principal) {
            return user.id() + ":" + user.role() + ":" + principal.getName();
        }

        @GetMapping("/api/admin/test")
        String adminUrl() {
            return "admin";
        }

        @PreAuthorize("hasRole('ADMIN')")
        @GetMapping("/api/test/admin-only")
        String adminMethod() {
            return "admin";
        }
    }

    private String bearer(Long userId, Role role) {
        return "Bearer " + jwtService.createAccessToken(userId, role);
    }

    @Nested
    @DisplayName("공개 주소")
    class PublicUrl {

        @Test
        @DisplayName("로그인은 토큰 없이 호출할 수 있다")
        void loginWithoutToken() throws Exception {
            mvc.perform(post("/api/auth/login"))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("만료·위조 토큰을 들고 와도 로그인은 막지 않는다")
        void loginWithBrokenToken() throws Exception {
            mvc.perform(post("/api/auth/login").header(HttpHeaders.AUTHORIZATION, "Bearer broken"))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("브라우저 CORS 사전 요청(OPTIONS)은 토큰 없이 통과한다")
        void preflight() throws Exception {
            mvc.perform(options("/api/test/me"))
                    .andExpect(status().isOk());
        }
    }

    @Nested
    @DisplayName("로그인이 필요한 주소")
    class AuthenticatedUrl {

        @Test
        @DisplayName("토큰이 없으면 401 UNAUTHORIZED")
        void noToken() throws Exception {
            mvc.perform(get("/api/test/me"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                    .andExpect(jsonPath("$.message").value("로그인이 필요합니다."));
        }

        @Test
        @DisplayName("위조된 토큰이면 401 INVALID_TOKEN")
        void brokenToken() throws Exception {
            mvc.perform(get("/api/test/me").header(HttpHeaders.AUTHORIZATION, "Bearer broken.token.value"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
        }

        @Test
        @DisplayName("만료된 토큰이면 401 INVALID_TOKEN")
        void expiredToken() throws Exception {
            JwtService expired = new JwtService("test-secret-key-test-secret-key-1234", -1_000);
            mvc.perform(get("/api/test/me")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + expired.createAccessToken(7L, Role.USER)))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
        }

        @Test
        @DisplayName("올바른 토큰이면 통과하고, 컨트롤러에서 직원 id 와 역할을 꺼낼 수 있다")
        void validToken() throws Exception {
            mvc.perform(get("/api/test/me").header(HttpHeaders.AUTHORIZATION, bearer(7L, Role.USER)))
                    .andExpect(status().isOk())
                    .andExpect(content().string("7:USER:7"));
        }
    }

    @Nested
    @DisplayName("관리자 주소")
    class AdminUrl {

        @Test
        @DisplayName("/api/admin/** 에 일반 직원이 오면 403 FORBIDDEN")
        void userOnAdminUrl() throws Exception {
            mvc.perform(get("/api/admin/test").header(HttpHeaders.AUTHORIZATION, bearer(7L, Role.USER)))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        }

        @Test
        @DisplayName("/api/admin/** 에 관리자는 통과한다")
        void adminOnAdminUrl() throws Exception {
            mvc.perform(get("/api/admin/test").header(HttpHeaders.AUTHORIZATION, bearer(1L, Role.ADMIN)))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("@PreAuthorize 에 막히면 500 이 아니라 403 FORBIDDEN")
        void userOnPreAuthorize() throws Exception {
            mvc.perform(get("/api/test/admin-only").header(HttpHeaders.AUTHORIZATION, bearer(7L, Role.USER)))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        }

        @Test
        @DisplayName("@PreAuthorize 에 관리자는 통과한다")
        void adminOnPreAuthorize() throws Exception {
            mvc.perform(get("/api/test/admin-only").header(HttpHeaders.AUTHORIZATION, bearer(1L, Role.ADMIN)))
                    .andExpect(status().isOk());
        }
    }
}
