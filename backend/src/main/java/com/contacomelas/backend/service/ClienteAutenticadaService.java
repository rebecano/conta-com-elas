
package com.contacomelas.backend.service;

import com.contacomelas.backend.exception.CredenciaisInvalidasException;
import com.contacomelas.backend.exception.RecursoNaoEncontradoException;
import com.contacomelas.backend.model.Cliente;
import com.contacomelas.backend.repository.ClienteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ClienteAutenticadaService {

    private final ClienteRepository clienteRepository;

    public Cliente buscarClienteAutenticada() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getName() == null
                || authentication.getName().equals("anonymousUser")) {
            throw new CredenciaisInvalidasException();
        }

        String email = authentication.getName();

        return clienteRepository.findByEmail(email)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Cliente autenticada não encontrada."
                ));
    }
}
