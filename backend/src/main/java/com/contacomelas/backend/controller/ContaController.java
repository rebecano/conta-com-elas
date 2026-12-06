package com.contacomelas.backend.controller;

import com.contacomelas.backend.dto.ContaRequest;
import com.contacomelas.backend.dto.ContaResponse;
import com.contacomelas.backend.service.ContaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/clientes/{clienteId}/contas")
@RequiredArgsConstructor
public class ContaController {

    private final ContaService contaService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ContaResponse abrirConta(@PathVariable Long clienteId, @RequestBody @Valid ContaRequest request){
        return contaService.abrirConta(clienteId, request);
    }

    @GetMapping
    public List<ContaResponse> listar(@PathVariable Long clienteId) {
        return contaService.listarDaCliente(clienteId);
    }
}

