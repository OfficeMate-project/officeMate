package officemate.reservation.controller;

import officemate.global.exception.GlobalExceptionHandler;
import officemate.global.security.SecurityConfig;
import officemate.global.security.SecurityErrorHandler;
import officemate.global.security.jwt.JwtService;
import officemate.reservation.service.ReservationService;
import officemate.user.entity.Role;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 회의실 컨트롤러가 "누가 요청했는지"를 토큰에서 정하는지 확인한다.
 * 실제 SecurityConfig 와 JWT 필터를 띄우고, ReservationService 는 가짜로 바꾼다.
 */
@WebMvcTest(controllers = {ReservationController.class, AdminReservationController.class})
@Import({SecurityConfig.class, SecurityErrorHandler.class, JwtService.class, GlobalExceptionHandler.class})
class ReservationControllerAuthTest {

    private static final Long EMPLOYEE_ID = 8L;
    private static final Long ADMIN_ID = 1L;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private ReservationService reservationService;

    private String bearer(Long userId, Role role) {
        return "Bearer " + jwtService.createAccessToken(userId, role);
    }

    @Nested
    @DisplayName("직원 예약 API")
    class Employee {

        @Test
        @DisplayName("내 예약 목록은 토큰의 직원 id 로 조회한다")
        void myReservationsUseTokenUser() throws Exception {
            when(reservationService.getMyReservations(EMPLOYEE_ID)).thenReturn(List.of());

            mvc.perform(get("/api/reservations/me")
                            .header(HttpHeaders.AUTHORIZATION, bearer(EMPLOYEE_ID, Role.USER)))
                    .andExpect(status().isOk());

            verify(reservationService).getMyReservations(EMPLOYEE_ID);
        }

        @Test
        @DisplayName("X-User-Id 헤더로 다른 사람인 척해도 토큰의 직원으로 처리한다")
        void ignoresXUserIdHeader() throws Exception {
            mvc.perform(delete("/api/reservations/{id}", 5L)
                            .header(HttpHeaders.AUTHORIZATION, bearer(EMPLOYEE_ID, Role.USER))
                            .header("X-User-Id", ADMIN_ID))
                    .andExpect(status().isNoContent());

            verify(reservationService).cancel(EMPLOYEE_ID, 5L);
            verify(reservationService, never()).cancel(ADMIN_ID, 5L);
        }

        @Test
        @DisplayName("토큰이 없으면 401 UNAUTHORIZED 이고 서비스는 부르지 않는다")
        void withoutTokenIsUnauthorized() throws Exception {
            mvc.perform(get("/api/reservations/me"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

            verify(reservationService, never()).getMyReservations(anyLong());
        }
    }

    @Nested
    @DisplayName("관리자 예약 API")
    class Admin {

        @Test
        @DisplayName("관리자 토큰이면 토큰의 관리자 id 로 전체 목록을 조회한다")
        void adminListUsesTokenUser() throws Exception {
            LocalDate date = LocalDate.of(2026, 12, 18);
            when(reservationService.getAllReservations(ADMIN_ID, date)).thenReturn(List.of());

            mvc.perform(get("/api/admin/reservations").param("date", "2026-12-18")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ADMIN_ID, Role.ADMIN)))
                    .andExpect(status().isOk());

            verify(reservationService).getAllReservations(ADMIN_ID, date);
        }

        @Test
        @DisplayName("관리자 취소는 토큰의 관리자 id 로 처리한다")
        void adminCancelUsesTokenUser() throws Exception {
            mvc.perform(delete("/api/admin/reservations/{id}", 7L)
                            .header(HttpHeaders.AUTHORIZATION, bearer(ADMIN_ID, Role.ADMIN)))
                    .andExpect(status().isNoContent());

            verify(reservationService).cancelByAdmin(ADMIN_ID, 7L);
        }

        @Test
        @DisplayName("직원 토큰이면 X-User-Id 에 관리자 id 를 넣어도 403 FORBIDDEN")
        void employeeTokenIsForbidden() throws Exception {
            mvc.perform(delete("/api/admin/reservations/{id}", 7L)
                            .header(HttpHeaders.AUTHORIZATION, bearer(EMPLOYEE_ID, Role.USER))
                            .header("X-User-Id", ADMIN_ID))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("FORBIDDEN"));

            verify(reservationService, never()).cancelByAdmin(anyLong(), any());
        }
    }
}
