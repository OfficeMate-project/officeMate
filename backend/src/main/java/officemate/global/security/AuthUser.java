package officemate.global.security;

import officemate.user.entity.Role;
import org.springframework.security.core.AuthenticatedPrincipal;

/**
 * 로그인한 직원. JWT 필터가 토큰을 검증한 뒤 SecurityContext 에 넣는다.
 *
 * getName() 은 직원 id 문자열이다. 그래서 Principal.getName() 을 쓰는 코드(챗봇)도 그대로 동작한다.
 */
public record AuthUser(Long id, Role role) implements AuthenticatedPrincipal {

    @Override
    public String getName() {
        return String.valueOf(id);
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }
}
