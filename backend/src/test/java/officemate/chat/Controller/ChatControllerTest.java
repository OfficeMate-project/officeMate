package officemate.chat.Controller;

import officemate.chat.Service.ChatService;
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
    void acceptsExactly300Characters() throws Exception {
        String question = "가".repeat(300);
        when(service.ask("1", question)).thenReturn("ok");
        mvc.perform(get("/api/chat/ask").param("conversationId", "1").param("question", question))
                .andExpect(status().isOk())
                .andExpect(content().string("ok"));
    }

    @Test
    void rejectsInvalidQuestionsBeforeCallingService() throws Exception {
        for (String question : new String[]{null, "", " \t\n", "가".repeat(301)}) {
            var request = get("/api/chat/ask").param("conversationId", "1");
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
