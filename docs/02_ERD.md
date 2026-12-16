# OfficeMate ERD (초안)

> 작성: 이병규 (2번 조직·직원) / 상태: **초안 – 팀 합의 전**
> `User`와 `Department`는 상세하게 적었고, 나머지 엔티티는 관계에 필요한 키와 팀 결정 사항만 적었습니다.
> 12/15 밤 결정 반영: 엔티티 6개, 회의실은 enum, 챗봇 대화는 Spring AI `ChatMemory`, 공지(`NOTICE`) 추가, 휴가·예약에 사유 필드.
> 각 담당자가 자기 엔티티의 컬럼을 PR로 채워 주세요.

## ERD

```mermaid
erDiagram
    DEPARTMENT ||--o{ USERS : "소속 (직원)"
    DEPARTMENT |o--o| USERS : "부서장"
    USERS ||--o{ LEAVE_REQUEST : "신청"
    USERS ||--o{ RESERVATION : "예약"

    DEPARTMENT {
        bigint id PK
        varchar name UK "부서명"
        bigint manager_id FK "부서장 (nullable, UK)"
    }

    USERS {
        bigint id PK
        varchar email UK "로그인 ID (1번 확정)"
        varchar password "BCrypt (1번 확정)"
        varchar name "이름"
        varchar phone "연락처"
        varchar role "USER / ADMIN"
        decimal annual_leave "연차 일수 (3번 사용)"
        bigint department_id FK "소속 부서 (nullable)"
    }

    LEAVE_REQUEST {
        bigint id PK
        bigint user_id FK "신청자"
        varchar reason "사유 (부서장이 확인)"
        string 나머지 "3번 이가현 작성"
    }

    RESERVATION {
        bigint id PK
        varchar meeting_room "회의실 enum (A실, B실, C실)"
        bigint user_id FK "예약자"
        varchar reason "사유"
        string 나머지 "4번 김민진 작성"
    }

    NOTICE {
        bigint id PK
        date notice_date "공지 날짜 (하루 단위)"
        varchar title "제목 (예: 전사 야유회)"
        varchar content "내용 (선택)"
        boolean block_leave "휴가 불가"
        boolean block_reservation "회의실 예약 불가"
    }

    REGULATION_DOCUMENT {
        bigint id PK
        varchar file_name "올린 파일 이름"
        varchar category "분류 enum (HR, ORGANIZATION, LEAVE, MEETING_ROOM, SECURITY_IT, WELFARE)"
        datetime uploaded_at "올린 시각 (저장할 때 자동 입력)"
    }
```

## 2번 영역 설계 메모

### 연관관계
| 관계 | 구현 | 비고 |
|---|---|---|
| Department 1 : N User | `User.department_id` (`@ManyToOne`), `Department.users` (`@OneToMany(mappedBy)`) | 직원 목록, 삭제 검사에 사용 |
| Department 1 : 1 User(부서장) | `Department.manager_id` (`@OneToOne`) | `User`와 `Department`가 서로를 참조하므로 `manager_id`는 nullable |

### 공지 (`NOTICE`)
- 관리자가 등록하고 **전사에 적용**되므로 부서나 직원과 연관관계가 없습니다.
- 하루 단위입니다. 여러 날 행사는 날짜마다 등록합니다. 하루에 공지가 여러 개 있을 수 있어 날짜에 unique 제약을 두지 않습니다.
- `block_leave`, `block_reservation`으로 그날 휴가·회의실 예약을 막을지 표시합니다.
- 3번 휴가와 4번 회의실은 이 테이블을 FK로 잇지 않고 `NoticeService` 메서드로 확인합니다.

### 엔티티가 아닌 것
- **회의실:** `MeetingRoom` enum(이름, 정원 고정)입니다. `RESERVATION.meeting_room`에 enum 이름을 문자열로 저장합니다(`@Enumerated(STRING)`).
- **챗봇 대화:** Spring AI `ChatMemory` 저장소가 자체 테이블에 저장합니다. 우리가 엔티티로 만들지 않습니다.

### 핵심 규칙과 ERD의 관계
- **부서장은 부서당 1명**: `manager_id` 컬럼이 하나라서 구조상 1명만 들어갑니다. 한 사람이 여러 부서의 부서장이 되는 것은 `manager_id`에 unique 제약을 걸어 막습니다.
- **부서장은 그 부서 소속이어야 함**: 컬럼으로는 막을 수 없으므로 Service에서 검사합니다 (`manager.department == 이 부서`).
- **직원이 있는 부서는 삭제 금지**: Service에서 소속 직원 수를 확인합니다. 외래키 제약은 마지막 안전장치입니다.

## 팀에 확인할 것
- [ ] `User` 컬럼(이름, 연락처, 역할, 연차)을 1번 최인하 님과 확정
- [ ] 휴가 승인자를 `LeaveRequest`에 따로 저장할지 (3번), 부서장으로만 판단할지
- [ ] 공통 컬럼(`createdAt`, `updatedAt`) `BaseEntity` 사용 여부
- [ ] `Department`의 직원 연결을 단방향으로 둘지 양방향으로 둘지
