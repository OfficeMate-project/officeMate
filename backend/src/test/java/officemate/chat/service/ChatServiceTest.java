package officemate.chat.service;

import java.util.List;
import java.math.BigDecimal;
import java.util.Map;
import officemate.chat.tool.LeaveTools;
import officemate.reservation.tool.MeetingRoomTools;
import officemate.reservation.service.ReservationService;
import officemate.chat.dto.ChatHistoryMessage;
import org.springframework.ai.chat.messages.SystemMessage;
import officemate.department.tool.DepartmentTools;
import officemate.global.security.AuthUser;
import officemate.leave.service.LeaveService;
import officemate.notice.tool.NoticeTools;
import officemate.user.entity.Role;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import officemate.regulation.dto.RegulationSearchResponse;
import officemate.regulation.entity.RegulationCategory;
import officemate.regulation.service.RegulationSearchService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.chat.prompt.Prompt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class ChatServiceTest {
    @Test
    void requiresEvidenceForCarryOverAndStoresTheFallbackInHistory() {
        var search = mock(RegulationSearchService.class);
        var model = mock(ChatModel.class);
        when(model.getOptions()).thenReturn(ToolCallingChatOptions.builder().build());
        var service = new ChatService(ChatClient.builder(model), MessageWindowChatMemory.builder().build(),
                search, new LeaveTools(mock(LeaveService.class)), new NoticeTools(null),
                new DepartmentTools(null, null), new MeetingRoomTools(mock(ReservationService.class)));
        String question = "올해 사용하지 못한 연차는 내년으로 이월할 수 있어?";
        when(search.search(question, RegulationCategory.LEAVE)).thenReturn(List.of(
                new RegulationSearchResponse(1L, "휴가.txt", RegulationCategory.LEAVE,
                        "휴가", "연차는 부서장 승인 시 차감한다.", 0.91)));
        clearInvocations(model);
        String answer = service.ask("user:1", question);
        assertThat(answer).isEqualTo("제공된 사내 규정에서 확인할 수 없습니다.");
        assertThat(service.history("user:1")).containsExactly(new ChatHistoryMessage("user", question),
                new ChatHistoryMessage("assistant", answer));
        verifyNoInteractions(model);
        verify(search).search(question, RegulationCategory.LEAVE);
        verifyNoMoreInteractions(search);

        // 규정이 변경되어 직접적인 근거가 생기면 정상적인 모델 답변 경로를 사용한다.
        when(search.search(question, RegulationCategory.LEAVE)).thenReturn(List.of(
                new RegulationSearchResponse(1L, "휴가.txt", RegulationCategory.LEAVE,
                        "휴가", "미사용 연차는 2일까지 이월 가능하다.", 0.91)));
        when(model.call(any(Prompt.class))).thenReturn(new ChatResponse(List.of(
                new Generation(new AssistantMessage("2일까지 이월할 수 있습니다.")))));
        assertThat(service.ask("user:1", question)).isEqualTo("2일까지 이월할 수 있습니다.");
    }

    @Test
    void preservesMultipleTopicsAndFallsBackToGlobalSearchForUnclearQuestions() {
        assertThat(RegulationTopic.categories("자기계발비는 이월 가능해?")).containsExactly(RegulationCategory.WELFARE);
        assertThat(RegulationTopic.categories("우리 부서에 부서장이 없는데 휴가 신청할 수 있어?"))
                .containsExactlyInAnyOrder(RegulationCategory.LEAVE, RegulationCategory.ORGANIZATION);
        assertThat(RegulationTopic.categories("연차와 자기계발비 모두 이월할 수 있어?"))
                .containsExactlyInAnyOrder(RegulationCategory.LEAVE, RegulationCategory.WELFARE);
        assertThat(RegulationTopic.categories("그럼 내년은?")).isEmpty();
        assertThat(RegulationTopic.mentionsCarryOver("내년에 연차를 쓰려면?")).isFalse();
    }

    @Test
    void retrievesMultiplePassagesWithoutSavingThemInMemory() {
        var search = mock(RegulationSearchService.class);
        var model = mock(ChatModel.class);
        when(model.getOptions()).thenReturn(ToolCallingChatOptions.builder().build());
        var memory = MessageWindowChatMemory.builder().build();
        var service = new ChatService(ChatClient.builder(model), memory, search,
                new LeaveTools(mock(LeaveService.class)), new NoticeTools(null), new DepartmentTools(null, null),
                new MeetingRoomTools(mock(ReservationService.class)));
        String question = "10명이 회의하려면?";
        when(search.search(question)).thenReturn(List.of(
                passage("예약 취소 기준", 0.84), passage("제1조 (정원)\nC실 최대 12명", 0.82)));
        when(model.call(any(Prompt.class))).thenReturn(new ChatResponse(List.of(
                new Generation(new AssistantMessage("C실입니다.")))));

        assertThat(service.ask("user:1", question)).isEqualTo("C실입니다.");
        service.ask("user:1", "내가 한 질문은?");
        var prompts = ArgumentCaptor.forClass(Prompt.class);
        verify(model, times(2)).call(prompts.capture());
        assertThat(prompts.getAllValues().get(0).getContents().replace("\r\n", "\n"))
                .contains("예약 취소 기준", "[규정.txt 제1조 (정원)]\nC실 최대 12명", question);
        assertThat(prompts.getValue().getContents())
                .contains("검색 결과 없음", question, "C실입니다.")
                .doesNotContain("예약 취소 기준", "C실 최대 12명");
        clearInvocations(model, search);
        memory.add("user:1", new SystemMessage("내부 지침"));
        assertThat(service.history("user:1")).containsExactly(
                new ChatHistoryMessage("user", question),
                new ChatHistoryMessage("assistant", "C실입니다."),
                new ChatHistoryMessage("user", "내가 한 질문은?"),
                new ChatHistoryMessage("assistant", "C실입니다."));
        assertThat(service.history("user:2")).isEmpty();
        verifyNoInteractions(model, search);
    }

    @Test
    void toolUsesAuthenticatedIdEvenWhenModelSuppliesAnotherId() {
        var leave = mock(LeaveService.class);
        when(leave.getRemainingLeave(8L)).thenReturn(BigDecimal.TEN);
        var tools = new LeaveTools(leave);
        assertThatThrownBy(() -> tools.getMyRemainingLeave(new ToolContext(Map.of())))
                .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
        verifyNoInteractions(leave);
        var model = mock(ChatModel.class);
        when(model.getOptions()).thenReturn(ToolCallingChatOptions.builder().build());
        when(model.call(any(Prompt.class))).thenReturn(new ChatResponse(List.of(
                new Generation(new AssistantMessage("조회")))));
        var service = new ChatService(ChatClient.builder(model), MessageWindowChatMemory.builder().build(),
                mock(RegulationSearchService.class), tools, new NoticeTools(null), new DepartmentTools(null, null),
                new MeetingRoomTools(mock(ReservationService.class)));
        try {
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                    new AuthUser(8L, Role.USER), null, List.of()));
            service.ask("user:8", "내 연차 알려줘");
        } finally {
            SecurityContextHolder.clearContext();
        }
        var prompt = ArgumentCaptor.forClass(Prompt.class);
        verify(model).call(prompt.capture());
        var options = (ToolCallingChatOptions) prompt.getValue().getOptions();
        assertThat(options.getToolCallbacks()).extracting(t -> t.getToolDefinition().name())
                .contains("getNotices", "getDepartmentContact", "searchEmployees", "getMyRemainingLeave",
                        "getRoomStatus", "findAvailableRooms", "getMyReservations");
        var callback = options.getToolCallbacks().stream()
                .filter(t -> t.getToolDefinition().name().equals("getMyRemainingLeave")).findFirst().orElseThrow();
        assertThat(callback.getToolDefinition().inputSchema()).doesNotContain("userId", "authenticatedUserId");
        callback.call("{\"userId\":1}", new ToolContext(options.getToolContext()));
        verify(leave).getRemainingLeave(8L);
        verifyNoMoreInteractions(leave);
    }

    private RegulationSearchResponse passage(String text, double score) {
        return new RegulationSearchResponse(1L, "규정.txt", RegulationCategory.MEETING_ROOM,
                "회의실", text, score);
    }
}
