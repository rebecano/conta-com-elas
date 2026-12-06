
package com.contacomelas.backend.controller;

import com.contacomelas.backend.dto.ContaRequest;
import com.contacomelas.backend.dto.ContaResponse;
import com.contacomelas.backend.model.Cliente;
import com.contacomelas.backend.service.AuthService;
import com.contacomelas.backend.service.ContaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/contas")
@RequiredArgsConstructor
public class ContaController {

    private final ContaService contaService;
    private final AuthService authService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ContaResponse abrirConta(
            @RequestBody @Valid ContaRequest request) {

        Cliente cliente = authService.clienteLogado();
        return contaService.abrirConta(cliente, request);
    }

    @GetMapping
    public List<ContaResponse> listar() {

        Cliente cliente = authService.clienteLogado();
        return contaService.listarDaCliente(cliente);
    }
}
