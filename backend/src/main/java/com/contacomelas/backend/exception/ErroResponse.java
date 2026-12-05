package com.contacomelas.backend.exception;

import java.time.LocalDateTime;

public record ErroResponse(int status, String mensagem, LocalDateTime data) {

    public static ErroResponse de(int status, String mensagem) {
        return new ErroResponse(status, mensagem, LocalDateTime.now());
    }
}
