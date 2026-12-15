# OfficeMate ERD (초안)

> 작성: 이병규 (2번 조직·직원) / 상태: **초안 – 팀 합의 전**
> `User`와 `Department`는 상세하게 적었고, 나머지 엔티티는 관계에 필요한 키만 적었습니다.
> 각 담당자가 자기 엔티티의 컬럼을 PR로 채워 주세요.

## ERD

```mermaid
erDiagram
    DEPARTMENT ||--o{ USERS : "소속 (직원)"
    DEPARTMENT |o--o| USERS : "부서장"
    USERS ||--o{ LEAVE_REQUEST : "신청"
    USERS ||--o{ RESERVATION : "예약"
    USERS ||--o{ CHAT_MESSAGE : "대화"
    MEETING_ROOM ||--o{ RESERVATION : "예약됨"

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
        string 나머지 "3번 이가현 작성"
    }

    MEETING_ROOM {
        bigint id PK
        string 나머지 "4번 김민진 작성"
    }

    RESERVATION {
        bigint id PK
        bigint meeting_room_id FK
        bigint user_id FK "예약자"
        string 나머지 "4번 김민진 작성"
    }

    CHAT_MESSAGE {
        bigint id PK
        bigint user_id FK
        string 나머지 "6번 김유진 작성"
    }

    REGULATION_DOCUMENT {
        bigint id PK
        string 나머지 "5번 이다영 작성 (벡터DB 메타데이터, MariaDB 관계 없음)"
    }
```

## 2번 영역 설계 메모

### 연관관계
| 관계 | 구현 | 비고 |
|---|---|---|
| Department 1 : N User | `User.department_id` (`@ManyToOne`), `Department.users` (`@OneToMany(mappedBy)`) | 직원 목록, 삭제 검사에 사용 |
| Department 1 : 1 User(부서장) | `Department.manager_id` (`@OneToOne`) | `User`와 `Department`가 서로를 참조하므로 `manager_id`는 nullable |

### 핵심 규칙과 ERD의 관계
- **부서장은 부서당 1명**: `manager_id` 컬럼이 하나라서 구조상 1명만 들어갑니다. 한 사람이 여러 부서의 부서장이 되는 것은 `manager_id`에 unique 제약을 걸어 막습니다.
- **부서장은 그 부서 소속이어야 함**: 컬럼으로는 막을 수 없으므로 Service에서 검사합니다 (`manager.department == 이 부서`).
- **직원이 있는 부서는 삭제 금지**: Service에서 소속 직원 수를 확인합니다. 외래키 제약은 마지막 안전장치입니다.

## 팀에 확인할 것
- [ ] `User` 컬럼(이름, 연락처, 역할, 연차)을 1번 최인하 님과 확정
- [ ] 휴가 승인자를 `LeaveRequest`에 따로 저장할지 (3번), 부서장으로만 판단할지
- [ ] 공통 컬럼(`createdAt`, `updatedAt`) `BaseEntity` 사용 여부
- [ ] `Department`의 직원 연결을 단방향으로 둘지 양방향으로 둘지
