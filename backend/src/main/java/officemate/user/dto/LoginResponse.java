package officemate.user.dto;

// 로그인 응답. 프론트는 이 토큰을 Authorization: Bearer <토큰> 헤더에 담아 보낸다.
public record LoginResponse(
        String accessToken
) {
}
