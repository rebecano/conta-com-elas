package com.contacomelas.backend.service;

import com.contacomelas.backend.dto.ClienteRequest;
import com.contacomelas.backend.dto.ClienteResponse;
import com.contacomelas.backend.exception.ConflitoException;
import com.contacomelas.backend.exception.RecursoNaoEncontradoException;
import com.contacomelas.backend.exception.RegraNegocioException;
import com.contacomelas.backend.model.Cliente;
import com.contacomelas.backend.model.Perfil;
import com.contacomelas.backend.repository.ClienteRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.time.Period;

@Service
@RequiredArgsConstructor
public class ClienteService {

    private final ClienteRepository clienteRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public ClienteResponse cadastrar(ClienteRequest request) {
        String email = request.email().trim().toLowerCase();

        if (clienteRepository.existsByCpf(request.cpf())) {
            throw new ConflitoException("Já existe uma cliente com este CPF");
        }
        if (clienteRepository.existsByEmail(email)) {
            throw new ConflitoException("Já existe uma cliente com este e-mail");
        }

        int idade = Period.between(request.dataNascimento(), LocalDate.now()).getYears();
        if (idade < 18) {
            throw new RegraNegocioException("A titular precisa ter pelo menos 18 anos");
        }

        Cliente cliente = new Cliente();
        cliente.setNome(request.nome().trim());
        cliente.setCpf(request.cpf());
        cliente.setEmail(email);
        cliente.setSenha(passwordEncoder.encode(request.senha()));
        cliente.setDataNascimento(request.dataNascimento());
        cliente.setPerfil(Perfil.CLIENTE);

        Cliente clienteSalvo = clienteRepository.save(cliente);
        return ClienteResponse.from(clienteSalvo);
    }

    public Cliente buscarPorId(Long id) {
        return clienteRepository.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Cliente não encontrada"));
    }
}

