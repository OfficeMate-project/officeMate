package officemate.user.controller;

import officemate.global.exception.BusinessException;
import officemate.global.exception.GlobalExceptionHandler;
import officemate.global.security.SecurityConfig;
import officemate.global.security.SecurityErrorHandler;
import officemate.global.security.jwt.JwtService;
import officemate.user.dto.MyInfoResponse;
import officemate.user.entity.Role;
import officemate.user.exception.UserErrorCode;
import officemate.user.service.UserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 내 정보 API 가 토큰의 직원 id 로 조회하고, 프런트가 기대하는 필드를 돌려주는지 확인한다.
 */
@WebMvcTest(controllers = UserController.class)
@Import({SecurityConfig.class, SecurityErrorHandler.class, JwtService.class, GlobalExceptionHandler.class})
class UserControllerTest {

    private static final Long EMPLOYEE_ID = 8L;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private UserService userService;

    private String bearer(Long userId, Role role) {
        return "Bearer " + jwtService.createAccessToken(userId, role);
    }

    @Test
    @DisplayName("토큰의 직원 id 로 내 정보를 돌려준다")
    void returnsMyInfo() throws Exception {
        when(userService.getMyInfo(EMPLOYEE_ID)).thenReturn(new MyInfoResponse(
                EMPLOYEE_ID, "kim@officemate.com", "김직원", "010-1234-5678",
                Role.USER, new BigDecimal("15.0"), "개발팀"));

        mvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, bearer(EMPLOYEE_ID, Role.USER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(8))
                .andExpect(jsonPath("$.email").value("kim@officemate.com"))
                .andExpect(jsonPath("$.name").value("김직원"))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.annualLeave").value(15.0))
                .andExpect(jsonPath("$.departmentName").value("개발팀"))
                .andExpect(jsonPath("$.password").doesNotExist());

        verify(userService).getMyInfo(EMPLOYEE_ID);
    }

    @Test
    @DisplayName("토큰이 없으면 401 이다")
    void requiresToken() throws Exception {
        mvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(userService);
    }

    @Test
    @DisplayName("토큰의 직원이 없으면 404 USER_NOT_FOUND 이다")
    void userNotFound() throws Exception {
        when(userService.getMyInfo(EMPLOYEE_ID))
                .thenThrow(new BusinessException(UserErrorCode.USER_NOT_FOUND));

        mvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, bearer(EMPLOYEE_ID, Role.USER)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
    }
}
