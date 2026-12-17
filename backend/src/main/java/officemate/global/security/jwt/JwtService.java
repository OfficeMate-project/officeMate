package officemate.global.security.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import officemate.user.entity.Role;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT 발급과 검증 (HS256, jjwt 0.12)
 *
 * 토큰 내용
 *   sub  : 직원 id
 *   role : USER 또는 ADMIN
 *   exp  : 만료 시각 (기본 1시간)
 *
 * 비밀키는 backend/.env 의 JWT_SECRET 에서 읽는다(32자 이상).
 * 값이 없으면 서버를 켤 때마다 임시 키를 만든다. 서버를 다시 켜면 이전 토큰은 무효가 된다.
 */
@Slf4j
@Service
public class JwtService {

    private static final int MIN_SECRET_LENGTH = 32;

    private final SecretKey key;
    private final long expirationMs;

    public JwtService(@Value("${JWT_SECRET:}") String secret,
                      @Value("${JWT_EXPIRATION_MS:3600000}") long expirationMs) {
        this.key = createKey(secret);
        this.expirationMs = expirationMs;
    }

    private static SecretKey createKey(String secret) {
        if (secret == null || secret.isBlank()) {
            log.warn("JWT_SECRET 이 없어 임시 키를 사용합니다. backend/.env 에 JWT_SECRET 을 넣으세요.");
            return Jwts.SIG.HS256.key().build();
        }
        if (secret.length() < MIN_SECRET_LENGTH) {
            throw new IllegalStateException("JWT_SECRET 은 " + MIN_SECRET_LENGTH + "자 이상이어야 합니다.");
        }
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String createAccessToken(Long userId, Role role) {
        Date now = new Date();
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("role", role.name())
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expirationMs))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    /**
     * 서명과 만료를 확인하고 내용을 꺼낸다.
     * 위조됐거나 만료됐거나 형식이 틀리면 JwtException 을 던진다.
     */
    public Claims parse(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (IllegalArgumentException e) {
            throw new JwtException("토큰이 비어 있습니다.", e);
        }
    }

    public Long getUserId(Claims claims) {
        return Long.valueOf(claims.getSubject());
    }

    public Role getRole(Claims claims) {
        return Role.valueOf(claims.get("role", String.class));
    }
}
