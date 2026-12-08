package com.contacomelas.backend.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

// Confirmação de transação retida: os 128 números do rosto capturado agora
public record ConfirmacaoFacialRequest(
        @NotNull(message = "O descritor facial é obrigatório")
        @Size(min = 128, max = 128, message = "O descritor facial precisa ter 128 números")
        List<Double> descritor
) {}
