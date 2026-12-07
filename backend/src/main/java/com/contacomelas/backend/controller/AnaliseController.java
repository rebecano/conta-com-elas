
package com.contacomelas.backend.controller;

import com.contacomelas.backend.dto.TransacaoResponse;
import com.contacomelas.backend.service.AnaliseService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/analista")
@RequiredArgsConstructor
public class AnaliseController {

    private final AnaliseService analiseService;

    @GetMapping("/transacoes-retidas")
    public List<TransacaoResponse> listarRetidas() {
        return analiseService.listarRetidas();
    }

    @PutMapping("/transacoes/{id}/liberar")
    public TransacaoResponse liberar(@PathVariable Long id) {
        return analiseService.liberar(id);
    }

    @PutMapping("/transacoes/{id}/recusar")
    public TransacaoResponse recusar(@PathVariable Long id) {
        return analiseService.recusar(id);
    }
}
