package com.contacomelas.backend.service;

import com.contacomelas.backend.dto.LoginRequest;
import com.contacomelas.backend.dto.LoginResponse;
import com.contacomelas.backend.model.Cliente;
import com.contacomelas.backend.repository.ClienteRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import com.contacomelas.backend.exception.CredenciaisInvalidasException;
import com.contacomelas.backend.exception.RegraNegocioException;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final ClienteRepository clienteRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;


    // Proteção contra força bruta: depois de 5 senhas erradas, o e-mail fica bloqueado por 15 minutos.
    // Protótipo: fica em memória (zera quando a API reinicia).
    private static final int MAXIMO_TENTATIVAS = 5;
    private static final Duration TEMPO_BLOQUEIO = Duration.ofMinutes(15);

    private record Tentativas(int erros, Instant bloqueadoAte) {}

    private final Map<String, Tentativas> tentativasDeLogin = new ConcurrentHashMap<>();

    public LoginResponse login(LoginRequest request) {

        String email = request.email().trim().toLowerCase();
        verificarBloqueio(email);

        Cliente cliente = clienteRepository.findByEmail(email).orElse(null);

        if (cliente == null || !passwordEncoder.matches(request.senha(), cliente.getSenha())) {
            registrarErro(email);
            throw new CredenciaisInvalidasException();
        }

        tentativasDeLogin.remove(email);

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

    private void verificarBloqueio(String email) {
        Tentativas tentativas = tentativasDeLogin.get(email);
        if (tentativas == null || tentativas.bloqueadoAte() == null) {
            return;
        }
        if (Instant.now().isBefore(tentativas.bloqueadoAte())) {
            throw new RegraNegocioException(
                    "Muitas tentativas de login. Por segurança, tente de novo em 15 minutos.");
        }
        tentativasDeLogin.remove(email);
    }

    private void registrarErro(String email) {
        tentativasDeLogin.compute(email, (chave, atual) -> {
            int erros = (atual == null ? 0 : atual.erros()) + 1;
            return erros >= MAXIMO_TENTATIVAS
                    ? new Tentativas(0, Instant.now().plus(TEMPO_BLOQUEIO))
                    : new Tentativas(erros, null);
        });
    }
}
