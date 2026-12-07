package com.contacomelas.backend.service;

import com.contacomelas.backend.dto.ContaRequest;
import com.contacomelas.backend.dto.ContaResponse;
import com.contacomelas.backend.exception.RecursoNaoEncontradoException;
import com.contacomelas.backend.exception.RegraNegocioException;
import com.contacomelas.backend.model.Cliente;
import com.contacomelas.backend.model.Conta;
import com.contacomelas.backend.model.StatusConta;
import com.contacomelas.backend.repository.ContaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;
import java.util.List;
import java.util.Random;

@Service
@RequiredArgsConstructor
public class ContaService {

    private final ContaRepository contaRepository;

    @Transactional
    public ContaResponse abrirConta(Cliente cliente, ContaRequest request) {

        if (contaRepository.existsByClienteIdAndTipo(
                cliente.getId(), request.tipo())) {
            throw new RegraNegocioException(
                    "A cliente já possui uma conta deste tipo");
        }

        Conta conta = new Conta();
        conta.setNumero(gerarNumero());
        conta.setTipo(request.tipo());
        conta.setCliente(cliente);

        Conta contaSalva = contaRepository.save(conta);
        return ContaResponse.from(contaSalva);
    }

    public List<ContaResponse> listarDaCliente(Cliente cliente) {
        return contaRepository.findByClienteId(cliente.getId())
                .stream()
                .map(ContaResponse::from)
                .toList();
    }

    public Conta buscarPorId(Long id) {
        return contaRepository.findById(id)
                .orElseThrow(() ->
                        new RecursoNaoEncontradoException("Conta não encontrada"));
    }

    public void validarContaAtiva(Conta conta) {
        if (conta.getStatus() == StatusConta.BLOQUEADA) {
            throw new RegraNegocioException("Conta bloqueada");
        }
    }

    private String gerarNumero() {
        String numero;
        do {
            numero = String.valueOf(
                    100000 + new Random().nextInt(900000));
        } while (contaRepository.existsByNumero(numero));

        return numero;
    }

    public void validarPropriedade(Conta conta, Cliente cliente) {
        if (!conta.getCliente().getId().equals(cliente.getId())) {
            throw new AccessDeniedException(
                    "Você não tem permissão para acessar esta conta");
        }
    }
}
