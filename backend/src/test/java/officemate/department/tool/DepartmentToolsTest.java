package officemate.department.tool;

import officemate.department.dto.DepartmentContactResponse;
import officemate.department.dto.DepartmentResponse;
import officemate.department.dto.EmployeeResponse;
import officemate.department.exception.DepartmentErrorCode;
import officemate.department.service.DepartmentService;
import officemate.department.service.EmployeeService;
import officemate.global.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class DepartmentToolsTest {

    @Mock
    private DepartmentService departmentService;

    @Mock
    private EmployeeService employeeService;

    @InjectMocks
    private DepartmentTools departmentTools;

    @Nested
    @DisplayName("부서 목록 조회 Tool")
    class GetDepartments {

        @Test
        @DisplayName("전체 부서 목록을 그대로 돌려준다")
        void success() {
            // given
            DepartmentResponse management = new DepartmentResponse(1L, "경영지원팀", "02-100-1000", 2L, "김영희");
            DepartmentResponse sales = new DepartmentResponse(4L, "영업팀", "02-100-4000", null, null);
            given(departmentService.findAll()).willReturn(List.of(management, sales));

            // when
            List<DepartmentResponse> result = departmentTools.getDepartments();

            // then
            assertThat(result).containsExactly(management, sales);
        }

        @Test
        @DisplayName("부서가 없으면 빈 목록을 돌려준다")
        void empty() {
            // given
            given(departmentService.findAll()).willReturn(List.of());

            // when
            List<DepartmentResponse> result = departmentTools.getDepartments();

            // then
            assertThat(result).isEmpty();
        }
    }

    @Nested
    @DisplayName("부서장·연락처 조회 Tool")
    class GetDepartmentContact {

        @Test
        @DisplayName("부서 이름으로 부서장과 연락처를 돌려준다")
        void success() {
            // given
            DepartmentContactResponse contact = new DepartmentContactResponse(
                    "개발팀", "02-100-3000", "홍길동", "010-0000-0006", "hong.gildong@officemate.com");
            given(departmentService.getContact("개발팀")).willReturn(contact);

            // when
            DepartmentContactResponse result = departmentTools.getDepartmentContact("개발팀");

            // then
            assertThat(result.managerName()).isEqualTo("홍길동");
            verify(departmentService).getContact("개발팀");
        }

        @Test
        @DisplayName("없는 부서면 DEPARTMENT_NOT_FOUND 예외가 그대로 전달된다")
        void notFound() {
            // given
            given(departmentService.getContact("없는팀"))
                    .willThrow(new BusinessException(DepartmentErrorCode.DEPARTMENT_NOT_FOUND));

            // when & then
            assertThatThrownBy(() -> departmentTools.getDepartmentContact("없는팀"))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(DepartmentErrorCode.DEPARTMENT_NOT_FOUND);
        }
    }

    @Nested
    @DisplayName("직원 이름 검색 Tool")
    class SearchEmployees {

        @Test
        @DisplayName("이름으로만 검색한다 (부서 조건은 null)")
        void searchByNameOnly() {
            // given
            EmployeeResponse employee = new EmployeeResponse(
                    6L, "홍길동", "hong.gildong@officemate.com", "010-0000-0006", 3L, "개발팀");
            given(employeeService.search("홍길동", null)).willReturn(List.of(employee));

            // when
            List<EmployeeResponse> result = departmentTools.searchEmployees("홍길동");

            // then
            assertThat(result).containsExactly(employee);
            verify(employeeService).search("홍길동", null);
        }

        @Test
        @DisplayName("찾는 직원이 없으면 빈 목록을 돌려준다")
        void empty() {
            // given
            given(employeeService.search("없는사람", null)).willReturn(List.of());

            // when
            List<EmployeeResponse> result = departmentTools.searchEmployees("없는사람");

            // then
            assertThat(result).isEmpty();
        }
    }
}
