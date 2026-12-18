package officemate.user.service;

import lombok.RequiredArgsConstructor;
import officemate.global.exception.BusinessException;
import officemate.user.dto.MyInfoResponse;
import officemate.user.exception.UserErrorCode;
import officemate.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 1번 인증: 로그인한 직원 본인 정보
 *
 * 토큰은 유효한데 직원이 지워졌으면 404 USER_NOT_FOUND 를 준다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;

    public MyInfoResponse getMyInfo(Long userId) {
        return userRepository.findById(userId)
                .map(MyInfoResponse::from)
                .orElseThrow(() -> new BusinessException(UserErrorCode.USER_NOT_FOUND));
    }
}
