package officemate.global.security.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import officemate.global.security.AuthUser;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * 요청마다 Authorization: Bearer <토큰> 을 확인한다.
 *
 *   토큰이 맞으면 → AuthUser(직원 id, 역할)를 SecurityContext 에 넣는다. 권한은 ROLE_USER 또는 ROLE_ADMIN.
 *   토큰이 없으면 → 아무것도 하지 않는다. 잠긴 주소라면 SecurityConfig 가 401 을 돌려준다.
 *   토큰이 틀리면 → 표시만 남긴다. 401 응답에서 INVALID_TOKEN 으로 알려 주기 위해서다.
 *
 * DB 를 조회하지 않는다. 토큰에 든 id 와 역할만 믿는다(STATELESS).
 * SecurityConfig 에서 직접 만들어 등록한다. @Component 로 만들면 필터가 두 번 등록된다.
 */
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    public static final String INVALID_TOKEN_ATTRIBUTE = "officemate.invalidToken";
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (header != null && header.startsWith(BEARER_PREFIX)) {
            String token = header.substring(BEARER_PREFIX.length()).trim();
            try {
                Claims claims = jwtService.parse(token);
                AuthUser user = new AuthUser(jwtService.getUserId(claims), jwtService.getRole(claims));
                var authentication = new UsernamePasswordAuthenticationToken(
                        user, null, List.of(new SimpleGrantedAuthority("ROLE_" + user.role().name())));
                SecurityContextHolder.getContext().setAuthentication(authentication);
            } catch (JwtException | IllegalArgumentException e) {
                // IllegalArgumentException: sub 가 숫자가 아니거나 role 값이 이상한 경우
                SecurityContextHolder.clearContext();
                request.setAttribute(INVALID_TOKEN_ATTRIBUTE, true);
            }
        }

        filterChain.doFilter(request, response);
    }
}
