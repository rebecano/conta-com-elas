package com.contacomelas.backend.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

// Cadastro do rosto: os 128 números gerados pelo face-api.js no navegador + o consentimento (LGPD)
public record BiometriaRequest(
        @NotNull(message = "O descritor facial é obrigatório")
        @Size(min = 128, max = 128, message = "O descritor facial precisa ter 128 números")
        List<Double> descritor,

        @NotNull(message = "É preciso informar o consentimento")
        @AssertTrue(message = "É preciso autorizar o uso da biometria para continuar")
        Boolean consentimento
) {}
