package officemate.user.dto;

import officemate.user.entity.User;

// 회원가입 응답. password 는 절대 담지 않는다.
public record SignupResponse(
        Long id,
        String email,
        String name
) {

    public static SignupResponse from(User user) {
        return new SignupResponse(user.getId(), user.getEmail(), user.getName());
    }
}
