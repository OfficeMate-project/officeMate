package officemate.department.tool;

import lombok.RequiredArgsConstructor;
import officemate.department.dto.DepartmentContactResponse;
import officemate.department.dto.EmployeeResponse;
import officemate.department.service.DepartmentService;
import officemate.department.service.EmployeeService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 2번 조직·직원 영역의 챗봇 Tool. (6번 ChatService 에서 defaultTools(...) 로 등록한다)
 *
 * 부서장·연락처처럼 바뀌는 정보는 규정 문서(RAG)가 아니라 이 Tool 로 DB 에서 조회한다.
 * 로직은 Service 에 그대로 두고, 여기서는 전달만 한다.
 * 없는 부서면 Service 가 DEPARTMENT_NOT_FOUND 를 던지고, Spring AI 가 그 메시지를 AI 에게 돌려준다.
 */
@Component
@RequiredArgsConstructor
public class DepartmentTools {

    private final DepartmentService departmentService;
    private final EmployeeService employeeService;

    @Tool(description = "부서 이름으로 부서장(이름, 연락처, 이메일)과 부서 대표 연락처를 조회한다. "
            + "부서장이 없으면 부서장 정보는 null 이다.")
    public DepartmentContactResponse getDepartmentContact(
            @ToolParam(description = "부서 이름 (예: 개발팀, 인사팀)") String departmentName) {
        return departmentService.getContact(departmentName);
    }

    // AI 는 부서 id 를 모르므로 이름으로만 검색한다. 응답에 소속 부서 이름이 들어 있다.
    @Tool(description = "직원 이름(일부도 가능)으로 직원을 검색해 소속 부서, 이메일, 연락처를 돌려준다. "
            + "찾는 직원이 없으면 빈 목록이다.")
    public List<EmployeeResponse> searchEmployees(
            @ToolParam(description = "검색할 직원 이름 (예: 홍길동)") String name) {
        return employeeService.search(name, null);
    }
}
