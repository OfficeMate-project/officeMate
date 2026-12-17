package officemate.global.security.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import officemate.user.entity.Role;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRET = "test-secret-key-test-secret-key-1234";

    private final JwtService jwtService = new JwtService(SECRET, 60_000);

    @Test
    @DisplayName("발급한 토큰에서 직원 id 와 역할을 다시 꺼낼 수 있다")
    void createAndParse() {
        // given
        String token = jwtService.createAccessToken(7L, Role.ADMIN);

        // when
        Claims claims = jwtService.parse(token);

        // then
        assertThat(jwtService.getUserId(claims)).isEqualTo(7L);
        assertThat(jwtService.getRole(claims)).isEqualTo(Role.ADMIN);
    }

    @Test
    @DisplayName("다른 키로 서명한 토큰은 거부한다")
    void otherKey() {
        // given
        JwtService other = new JwtService("another-secret-key-another-secret-key", 60_000);
        String token = other.createAccessToken(7L, Role.USER);

        // when & then
        assertThatThrownBy(() -> jwtService.parse(token)).isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("만료된 토큰은 거부한다")
    void expired() {
        // given
        JwtService shortLived = new JwtService(SECRET, -1_000);
        String token = shortLived.createAccessToken(7L, Role.USER);

        // when & then
        assertThatThrownBy(() -> jwtService.parse(token)).isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("비밀키가 32자보다 짧으면 서버를 켜지 않는다")
    void shortSecret() {
        assertThatThrownBy(() -> new JwtService("short", 60_000))
                .isInstanceOf(IllegalStateException.class);
    }
}
