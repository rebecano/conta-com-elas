package com.contacomelas.backend.controller;

import com.contacomelas.backend.dto.ClienteRequest;
import com.contacomelas.backend.dto.ClienteResponse;
import com.contacomelas.backend.service.ClienteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/clientes")
@RequiredArgsConstructor
public class ClienteController {

    private final ClienteService clienteService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClienteResponse cadastrar(@RequestBody @Valid ClienteRequest request){
        return clienteService.cadastrar(request);
    }

}
