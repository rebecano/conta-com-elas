package com.contacomelas.backend.controller;

import com.contacomelas.backend.dto.BiometriaRequest;
import com.contacomelas.backend.dto.BiometriaStatusResponse;
import com.contacomelas.backend.dto.ConfirmacaoFacialRequest;
import com.contacomelas.backend.dto.TransacaoResponse;
import com.contacomelas.backend.service.BiometriaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/biometria")
@RequiredArgsConstructor
public class BiometriaController {

    private final BiometriaService biometriaService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BiometriaStatusResponse cadastrar(@RequestBody @Valid BiometriaRequest request) {
        return biometriaService.cadastrar(request);
    }

    @GetMapping
    public BiometriaStatusResponse status() {
        return biometriaService.status();
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remover() {
        biometriaService.remover();
    }

    @PostMapping("/transacoes/{id}/confirmar")
    public TransacaoResponse confirmarTransacao(@PathVariable Long id,
                                                @RequestBody @Valid ConfirmacaoFacialRequest request) {
        return biometriaService.confirmarTransacao(id, request.descritor());
    }
}
