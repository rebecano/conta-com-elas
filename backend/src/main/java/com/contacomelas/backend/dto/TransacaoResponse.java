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
    // Para a cliente: sem a probabilidade de fraude (mostrar o número ensinaria um golpista a escapar do modelo)
    public static TransacaoResponse from(Transacao transacao) {
        return montar(transacao, false);
    }

    // Para a analista: com a probabilidade de fraude
    public static TransacaoResponse paraAnalise(Transacao transacao) {
        return montar(transacao, true);
    }

    private static TransacaoResponse montar(Transacao transacao, boolean comProbabilidade) {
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
                comProbabilidade ? transacao.getProbabilidadeFraude() : null,
                transacao.getDataHora(),
                transacao.getDataLiberacao(),
                transacao.getContaOrigem().getNumero(),
                numeroDestino
        );
    }
}