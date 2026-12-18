package officemate.department.tool;

import lombok.RequiredArgsConstructor;
import officemate.department.dto.DepartmentContactResponse;
import officemate.department.dto.DepartmentResponse;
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

    // 부서 조회는 이름이 정확히 같아야 하므로, 줄여 말한 이름("경영팀")은 AI 가 이 목록에서 실제 이름을 찾는다.
    @Tool(description = "회사의 전체 부서 목록(부서 이름, 대표 연락처, 부서장 이름)을 조회한다. "
            + "사용자가 말한 부서 이름이 줄임말이거나 정확한지 모를 때 실제 부서 이름을 찾는 데 쓴다.")
    public List<DepartmentResponse> getDepartments() {
        return departmentService.findAll();
    }

    @Tool(description = "부서 이름으로 부서장(이름, 연락처, 이메일)과 부서 대표 연락처를 조회한다. "
            + "부서장이 없으면 부서장 정보는 null 이다. 부서 이름은 정확히 일치해야 한다. "
            + "부서를 찾을 수 없다는 결과가 나오면 바로 없다고 답하지 말고 getDepartments 로 비슷한 이름의 부서를 확인한다. "
            + "비슷한 부서가 하나면 그 부서로 다시 조회해 실제 부서 이름을 밝히고 답하고, 여러 개면 어느 부서인지 되묻는다.")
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
