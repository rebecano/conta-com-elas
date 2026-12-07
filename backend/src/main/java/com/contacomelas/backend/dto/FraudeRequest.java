package com.contacomelas.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record FraudeRequest(
        double valor,
        @JsonProperty("saldo_antes") double saldoAntes,
        @JsonProperty("transacoes_24h") int transacoes24h,
        @JsonProperty("idade_cliente") int idadeCliente,
        @JsonProperty("tipo_conta") String tipoConta,
        @JsonProperty("tipo_transacao") String tipoTransacao,
        String modalidade,
        String categoria,
        @JsonProperty("destino_novo") String destinoNovo,
        @JsonProperty("idade_conta_destino_dias") long idadeContaDestinoDias
) {}