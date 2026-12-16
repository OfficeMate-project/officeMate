package officemate.chat.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.stereotype.Service;

@Service
public class ChatService {


    private final ChatClient chatClient;

    //for Chatmemory Spring ai 가 제공하는 ChatMemory 를 사용
    //
    public ChatService(ChatClient.Builder builder, ChatMemory chatMemory) {
        this.chatClient = builder.defaultAdvisors(
                MessageChatMemoryAdvisor.builder(chatMemory).build()
                )
                .build();
    }

    public String ask(String conversationId, String question) {
        return chatClient.prompt()
                //.system("규칙을 설정해야합니다.")
                // 추후 어떤 ai 의 방향성에 대해서 결정이 되면 System의 인자를 넣을 지 결정하면 됩니다.
                .user(question)
                .advisors( a-> a.param(
                        ChatMemory.CONVERSATION_ID, conversationId
                )) // Spring Ai
                .call()
                .content();
    }
}
