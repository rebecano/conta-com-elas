package com.contacomelas.backend.dto;

import com.contacomelas.backend.model.Conta;
import com.contacomelas.backend.model.StatusConta;
import com.contacomelas.backend.model.TipoConta;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ContaResponse(
        Long id,
        String numero,
        TipoConta tipo,
        BigDecimal saldo,
        StatusConta status,
        LocalDateTime dataCriacao
) {
    public static ContaResponse from(Conta conta) {
        return new ContaResponse(
                conta.getId(),
                conta.getNumero(),
                conta.getTipo(),
                conta.getSaldo(),
                conta.getStatus(),
                conta.getDataCriacao()
        );
    }
}