package com.contacomelas.backend.controller;

import com.contacomelas.backend.dto.CofreRequest;
import com.contacomelas.backend.dto.TransacaoResponse;
import com.contacomelas.backend.service.CofreService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cofre")
@RequiredArgsConstructor
public class CofreController {

    private final CofreService cofreService;

    @PostMapping("/guardar")
    @ResponseStatus(HttpStatus.CREATED)
    public TransacaoResponse guardar(@RequestBody @Valid CofreRequest request) {
        return cofreService.guardar(request.valor());
    }

    @PostMapping("/resgatar")
    @ResponseStatus(HttpStatus.CREATED)
    public TransacaoResponse resgatar(@RequestBody @Valid CofreRequest request) {
        return cofreService.resgatar(request.valor());
    }

    @PostMapping("/resgatar/{id}/cancelar")
    public TransacaoResponse cancelar(@PathVariable Long id) {
        return cofreService.cancelarResgate(id);
    }
}