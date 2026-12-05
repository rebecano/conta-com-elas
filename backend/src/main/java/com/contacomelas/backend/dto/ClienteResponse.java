package com.contacomelas.backend.dto;

import com.contacomelas.backend.model.Cliente;
import com.contacomelas.backend.model.Perfil;

import java.time.LocalDate;

public record ClienteResponse(
        Long id,
        String nome,
        String email,
        LocalDate dataNascimento,
        Perfil perfil
) {

    public static ClienteResponse from(Cliente cliente) {
        return new ClienteResponse(
                cliente.getId(),
                cliente.getNome(),
                cliente.getEmail(),
                cliente.getDataNascimento(),
                cliente.getPerfil()
        );
    }
}