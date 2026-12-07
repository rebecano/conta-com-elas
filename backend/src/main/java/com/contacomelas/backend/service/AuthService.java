package com.contacomelas.backend.service;

import com.contacomelas.backend.dto.LoginRequest;
import com.contacomelas.backend.dto.LoginResponse;
import com.contacomelas.backend.model.Cliente;
import com.contacomelas.backend.repository.ClienteRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import com.contacomelas.backend.exception.CredenciaisInvalidasException;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final ClienteRepository clienteRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;


    public LoginResponse login(LoginRequest request) {

        Cliente cliente = clienteRepository.findByEmail(request.email())
                .orElseThrow(CredenciaisInvalidasException::new);

        if (!passwordEncoder.matches(request.senha(), cliente.getSenha())) {
            throw new CredenciaisInvalidasException();
        }

        String token = jwtService.gerarToken(
                cliente.getEmail(),
                cliente.getPerfil().name()
        );

        return new LoginResponse(token, "Bearer");
    }

    public Cliente clienteLogado() {
        String email = org.springframework.security.core.context.SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getName();

        return clienteRepository.findByEmail(email)
                .orElseThrow(CredenciaisInvalidasException::new);
    }
}