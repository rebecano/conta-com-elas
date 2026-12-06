package com.contacomelas.backend.dto;

public record LoginResponse(
        String token,
        String tipo
) {}