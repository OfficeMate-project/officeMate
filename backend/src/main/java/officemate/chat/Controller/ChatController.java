package officemate.chat.Controller;

import jakarta.validation.Valid;
import officemate.chat.Service.ChatService;
import officemate.chat.dto.ChatRequest;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;

    //builder 로 간단하게 생성
    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping("/ask")
    public String ask(@Valid @ModelAttribute ChatRequest request) {
        return chatService.ask(request.conversationId(), request.question());
    }
}
