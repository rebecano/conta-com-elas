package com.contacomelas.backend.dto;

import com.contacomelas.backend.model.Modalidade;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record TransferenciaRequest(
        @NotNull(message = "A conta de origem é obrigatória")
        Long contaOrigemId,

        @NotBlank(message = "O número da conta de destino é obrigatório")
        String numeroContaDestino,

        @NotNull(message = "O valor é obrigatório")
        @Positive(message = "O valor deve ser maior que zero")
        BigDecimal valor,

        @NotNull(message = "A modalidade é obrigatória")
        Modalidade modalidade,

        String categoria
) {}