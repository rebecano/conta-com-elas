package com.contacomelas.backend.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record MovimentacaoRequest(
        @NotNull(message = "A conta é obrigatória")
        Long contaId,

        @NotNull(message = "O valor é obrigatório")
        @Positive(message = "O valor deve ser maior que zero")
        @Digits(integer = 9, fraction = 2, message = "Use no máximo 2 casas decimais")
        @DecimalMax(value = "1000000.00", message = "O valor máximo por operação é R$ 1.000.000,00")
        BigDecimal valor
) {}
