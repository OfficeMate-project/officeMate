package officemate.global.runner;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import officemate.department.entity.Department;
import officemate.user.entity.Role;
import officemate.user.entity.User;
import officemate.department.repository.DepartmentRepository;
import officemate.notice.entity.Notice;
import officemate.notice.repository.NoticeRepository;
import officemate.user.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/**
 * 초기 데이터 Runner (2번 조직·직원 공통 작업)
 *
 * 앱이 시작될 때 부서·직원 샘플 데이터를 넣는다.
 * 부서가 이미 있으면 아무것도 하지 않는다. (ddl-auto 를 update 로 바꿔도 중복 저장되지 않게)
 *
 * 부서와 부서장은 서로를 참조하므로 저장 순서가 중요하다.
 *   1) 부서 저장 (부서장 없음) → 2) 직원 저장 (부서 지정) → 3) 부서장 지정
 *
 * 샘플 구성 (Postman 으로 핵심 규칙을 확인할 수 있게)
 *   - 개발팀   : 직원 3명, 부서장 있음 → 직원 있는 부서 삭제 금지(409), 부서장 교체
 *   - 영업팀   : 직원 2명, 부서장 없음 → 부서장 지정 성공
 *   - 디자인팀 : 직원 0명            → 직원 없는 부서 삭제 성공(204)
 *   - 신규입사자: 부서 없음            → 부서장 지정 실패(MANAGER_NOT_IN_DEPARTMENT)
 *   - 홍길동·고길동                    → 직원 이름 부분 검색 ("길동")
 *   - 공지 12/24 종무식 안내 (휴가 불가) → 3번 휴가 불가 검사, 6번 챗봇 날짜별 공지 조회
 *     (시연에서 관리자가 직접 등록하는 12/19, 12/23 과 겹치지 않는 날짜)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    // 모든 샘플 계정의 비밀번호. 저장할 때 BCrypt 로 암호화한다.
    private static final String SAMPLE_PASSWORD = "password1234";

    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final NoticeRepository noticeRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        if (departmentRepository.count() > 0) {
            log.info("[DataInitializer] 이미 데이터가 있어 초기 데이터를 넣지 않습니다.");
            return;
        }

        // 1) 부서
        Department management = saveDepartment("경영지원팀", "02-100-1000");
        Department hr = saveDepartment("인사팀", "02-100-2000");
        Department dev = saveDepartment("개발팀", "02-100-3000");
        Department sales = saveDepartment("영업팀", "02-100-4000");
        saveDepartment("디자인팀", "02-100-5000"); // 직원 없는 부서 (삭제 성공 확인용)

        // 2) 직원
        saveUser("admin@officemate.com", "관리자", "010-0000-0000", Role.ADMIN, null);

        User kim = saveUser("kim.younghee@officemate.com", "김영희", "010-1000-0001", Role.USER, management);
        saveUser("park.minsu@officemate.com", "박민수", "010-1000-0002", Role.USER, management);

        User lee = saveUser("lee.sujin@officemate.com", "이수진", "010-2000-0001", Role.USER, hr);
        saveUser("choi.junho@officemate.com", "최준호", "010-2000-0002", Role.USER, hr);

        User hong = saveUser("hong.gildong@officemate.com", "홍길동", "010-3000-0001", Role.USER, dev);
        saveUser("ko.gildong@officemate.com", "고길동", "010-3000-0002", Role.USER, dev);
        saveUser("jung.minjae@officemate.com", "정민재", "010-3000-0003", Role.USER, dev);

        saveUser("kang.daeun@officemate.com", "강다은", "010-4000-0001", Role.USER, sales);
        saveUser("yoon.seojun@officemate.com", "윤서준", "010-4000-0002", Role.USER, sales);

        saveUser("han.jimin@officemate.com", "한지민", "010-9000-0001", Role.USER, null); // 신규입사자 (부서 없음)

        // 3) 부서장 (영업팀, 디자인팀은 부서장 없음)
        management.assignManager(kim);
        hr.assignManager(lee);
        dev.assignManager(hong);

        // 4) 공지 샘플 (Repository 로 직접 저장하므로 지난 날짜 검사를 거치지 않는다)
        noticeRepository.save(Notice.builder()
                .noticeDate(LocalDate.of(2026, 12, 24))
                .title("종무식 안내")
                .content("오후 3시 대회의실, 전 직원 참석")
                .blockLeave(true)
                .blockReservation(false)
                .build());

        log.info("[DataInitializer] 초기 데이터 생성 완료: 부서 {}개, 직원 {}명, 공지 {}개",
                departmentRepository.count(), userRepository.count(), noticeRepository.count());
    }

    private Department saveDepartment(String name, String phone) {
        return departmentRepository.save(Department.builder()
                .name(name)
                .phone(phone)
                .build());
    }

    private User saveUser(String email, String name, String phone, Role role, Department department) {
        return userRepository.save(User.builder()
                .email(email)
                .password(passwordEncoder.encode(SAMPLE_PASSWORD))
                .name(name)
                .phone(phone)
                .role(role)
                .department(department)
                .build());
    }
}
