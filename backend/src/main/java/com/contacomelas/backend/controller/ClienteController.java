package com.contacomelas.backend.controller;

import com.contacomelas.backend.dto.ClienteResponse;
import com.contacomelas.backend.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/clientes")
@RequiredArgsConstructor
public class ClienteController {

    private final AuthService authService;

    // Dados da cliente logada (o e-mail vem do token, nunca de um id enviado)
    @GetMapping("/eu")
    public ClienteResponse dadosDaClienteLogada() {
        return ClienteResponse.from(authService.clienteLogado());
    }
}
