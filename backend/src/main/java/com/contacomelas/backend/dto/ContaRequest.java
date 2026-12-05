package com.contacomelas.backend.dto;

import com.contacomelas.backend.model.TipoConta;
import jakarta.validation.constraints.NotNull;

public record ContaRequest(@NotNull(message = "O tipo da conta é obrigatório") TipoConta tipo) {
}
