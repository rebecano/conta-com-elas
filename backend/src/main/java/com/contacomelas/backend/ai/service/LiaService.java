
package com.contacomelas.backend.ai.service;

import com.contacomelas.backend.ai.dto.ChatRequest;
import com.contacomelas.backend.ai.dto.ChatResponse;
import com.contacomelas.backend.service.ClienteAutenticadaService;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.stereotype.Service;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

@Service
@ConditionalOnProperty(
        name = "app.ai.enabled",
        havingValue = "true",
        matchIfMissing = false
)
@RequiredArgsConstructor
public class LiaService {

    private final ChatClient chatClient;
    private final ChatMemory chatMemory;
    private final ClienteAutenticadaService clienteAutenticadaService;

    public ChatResponse conversar(ChatRequest request) {

        String idConversa = clienteAutenticadaService
                .buscarClienteAutenticada()
                .getId()
                .toString();

        String resposta = chatClient
                .prompt()
                .advisors(advisor -> advisor.param(
                        ChatMemory.CONVERSATION_ID,
                        idConversa
                ))
                .user(request.mensagem())
                .call()
                .content();

        return new ChatResponse(resposta);
    }
}
