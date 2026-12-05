package com.contacomelas.backend.dto;

import com.contacomelas.backend.model.Modalidade;
import com.contacomelas.backend.model.StatusTransacao;
import com.contacomelas.backend.model.TipoTransacao;
import com.contacomelas.backend.model.Transacao;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransacaoResponse(
        Long id,
        TipoTransacao tipo,
        Modalidade modalidade,
        String categoria,
        BigDecimal valor,
        StatusTransacao status,
        String motivo,
        Double probabilidadeFraude,
        LocalDateTime dataHora,
        LocalDateTime dataLiberacao,
        String numeroContaOrigem,
        String numeroContaDestino
) {
    public static TransacaoResponse from(Transacao transacao) {
        String numeroDestino= null;
            if (transacao.getContaDestino() != null) {
                numeroDestino = transacao.getContaDestino().getNumero();
            }

        return new TransacaoResponse(
                transacao.getId(),
                transacao.getTipo(),
                transacao.getModalidade(),
                transacao.getCategoria(),
                transacao.getValor(),
                transacao.getStatus(),
                transacao.getMotivo(),
                transacao.getProbabilidadeFraude(),
                transacao.getDataHora(),
                transacao.getDataLiberacao(),
                transacao.getContaOrigem().getNumero(),
                numeroDestino
        );
    }
}