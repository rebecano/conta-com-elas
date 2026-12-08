package com.contacomelas.backend.dto;

import com.contacomelas.backend.model.Modalidade;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

public record TransferenciaRequest(
        @NotNull(message = "A conta de origem é obrigatória")
        Long contaOrigemId,

        @NotBlank(message = "O número da conta de destino é obrigatório")
        String numeroContaDestino,

        @NotNull(message = "O valor é obrigatório")
        @Positive(message = "O valor deve ser maior que zero")
        @Digits(integer = 9, fraction = 2, message = "Use no máximo 2 casas decimais")
        @DecimalMax(value = "1000000.00", message = "O valor máximo por operação é R$ 1.000.000,00")
        BigDecimal valor,

        @NotNull(message = "A modalidade é obrigatória")
        Modalidade modalidade,

        @Pattern(
                regexp = "salario|transporte|contas|mercado|saude|familia|educacao|lazer|outros|nao_informada",
                message = "Categoria inválida. Use: salario, transporte, contas, mercado, saude, familia, educacao, lazer, outros ou nao_informada"
        )
        String categoria
) {}