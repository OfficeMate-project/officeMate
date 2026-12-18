package officemate.chat.controller;

import officemate.chat.service.ChatService;
import officemate.chat.dto.ChatHistoryMessage;
import java.util.List;
import org.springframework.mock.web.MockHttpSession;
import org.mockito.ArgumentCaptor;
import static org.assertj.core.api.Assertions.assertThat;
import officemate.global.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ChatControllerTest {
    private final ChatService service = mock(ChatService.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new ChatController(service))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

    @Test
    void returns429WithNextRefillTime() throws Exception {
        when(service.ask("user:8", "질문")).thenThrow(new officemate.global.exception.BusinessException(
                officemate.chat.quota.ChatLimit.CHAT_TOKEN_LIMIT, "00:00 KST에 다시 충전됩니다."));
        mvc.perform(get("/api/chat/ask").principal(() -> "8").param("question", "질문"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("CHAT_TOKEN_LIMIT"))
                .andExpect(jsonPath("$.message").value("00:00 KST에 다시 충전됩니다."));
    }

    @Test
    void historyIgnoresClientSuppliedIdentity() throws Exception {
        when(service.history("user:1")).thenReturn(List.of(new ChatHistoryMessage("user", "안녕")));
        mvc.perform(get("/api/chat/history").principal(() -> "1")
                        .param("conversationId", "user:2").header("X-User-Id", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].role").value("user"))
                .andExpect(jsonPath("$[0].content").value("안녕"));
        mvc.perform(get("/api/chat/history").principal(() -> "2").param("userId", "1"))
                .andExpect(status().isOk()).andExpect(content().json("[]"));
        verify(service).history("user:2");
    }

    @Test
    void acceptsExactly300Characters() throws Exception {
        String question = "가".repeat(300);
        when(service.ask("user:1", question)).thenReturn("ok");
        mvc.perform(get("/api/chat/ask").principal(() -> "1")
                        .param("conversationId", "user:2").param("question", question))
                .andExpect(status().isOk())
                .andExpect(content().string("ok"));
    }

    @Test
    void isolatesAnonymousSessionsDespiteIdenticalClientIds() throws Exception {
        var first = new MockHttpSession();
        for (var session : new MockHttpSession[]{first, first, new MockHttpSession()}) {
            mvc.perform(get("/api/chat/ask").session(session)
                            .param("conversationId", "user:1").param("question", "안녕"))
                    .andExpect(status().isOk());
        }
        var ids = ArgumentCaptor.forClass(String.class);
        verify(service, times(3)).ask(ids.capture(), eq("안녕"));
        var values = ids.getAllValues();
        assertThat(values.get(0)).startsWith("guest:").isEqualTo(values.get(1))
                .isNotEqualTo(values.get(2));
    }

    @Test
    void rejectsInvalidQuestionsBeforeCallingService() throws Exception {
        for (String question : new String[]{null, "", " \t\n", "가".repeat(301)}) {
            var request = get("/api/chat/ask");
            if (question != null) {
                request.param("question", question);
            }
            mvc.perform(request)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                    .andExpect(jsonPath("$.errors[0].field").value("question"));
        }
        verifyNoInteractions(service);
    }
}
