package com.contacomelas.backend.ai.controller;

import com.contacomelas.backend.ai.dto.ChatRequest;
import com.contacomelas.backend.ai.dto.ChatResponse;
import com.contacomelas.backend.ai.service.LiaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

@RestController
@ConditionalOnProperty(
        name = "app.ai.enabled",
        havingValue = "true",
        matchIfMissing = false
)
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final LiaService liaService;

    @PostMapping
    public ChatResponse conversar(@Valid @RequestBody ChatRequest request) {
        return liaService.conversar(request);
    }
}