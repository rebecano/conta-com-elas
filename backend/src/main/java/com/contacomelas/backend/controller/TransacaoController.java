package com.contacomelas.backend.controller;

import com.contacomelas.backend.dto.ContaResponse;
import com.contacomelas.backend.dto.MovimentacaoRequest;
import com.contacomelas.backend.dto.TransacaoResponse;
import com.contacomelas.backend.dto.TransferenciaRequest;
import com.contacomelas.backend.service.TransacaoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class TransacaoController {

    private final TransacaoService transacaoService;

    @PostMapping("/transacoes/deposito")
    @ResponseStatus(HttpStatus.CREATED)
    public TransacaoResponse depositar(@RequestBody @Valid MovimentacaoRequest request) {
        return transacaoService.depositar(request);
    }

    @PostMapping("/transacoes/saque")
    @ResponseStatus(HttpStatus.CREATED)
    public TransacaoResponse sacar(@RequestBody @Valid MovimentacaoRequest request){
        return transacaoService.sacar(request);
    }

    @GetMapping("/contas/{contaId}/saldo")
    public ContaResponse consultarSaldo(@PathVariable Long contaId) {
        return transacaoService.consultarSaldo(contaId);
    }

    @GetMapping("/contas/{contaId}/extrato")
    public List<TransacaoResponse> consultarExtrato(@PathVariable Long contaId){
        return transacaoService.extrato(contaId);
    }

    @PostMapping("/transacoes/transferencia")
    @ResponseStatus(HttpStatus.CREATED)
    public TransacaoResponse transferir(@RequestBody @Valid TransferenciaRequest request) {
        return transacaoService.transferir(request);
    }
}
