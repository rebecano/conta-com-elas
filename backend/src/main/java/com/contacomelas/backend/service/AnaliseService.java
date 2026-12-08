
package com.contacomelas.backend.service;

import com.contacomelas.backend.dto.TransacaoResponse;
import com.contacomelas.backend.exception.RecursoNaoEncontradoException;
import com.contacomelas.backend.exception.RegraNegocioException;
import com.contacomelas.backend.model.StatusTransacao;
import com.contacomelas.backend.model.Transacao;
import com.contacomelas.backend.repository.ContaRepository;
import com.contacomelas.backend.repository.TransacaoRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AnaliseService {

    private final TransacaoRepository transacaoRepository;
    private final ContaRepository contaRepository;
    private final ContaService contaService;

    public List<TransacaoResponse> listarRetidas() {
        return transacaoRepository.findByStatus(StatusTransacao.RETIDA)
                .stream()
                .map(TransacaoResponse::paraAnalise)
                .toList();
    }

    @Transactional
    public TransacaoResponse liberar(Long id) {
        Transacao transacao = buscarTransacaoRetida(id);

        var destino = transacao.getContaDestino();

        if (destino == null) {
            throw new RegraNegocioException(
                    "Transação não possui conta de destino");
        }

        // RN07: conta bloqueada não recebe
        contaService.validarContaAtiva(destino);

        destino.setSaldo(destino.getSaldo().add(transacao.getValor()));
        contaRepository.save(destino);

        transacao.setStatus(StatusTransacao.CONCLUIDA);
        transacao.setDataLiberacao(LocalDateTime.now());
        transacao.setMotivo("Liberada pela equipe de análise");
        log.info("Auditoria: transação {} liberada por {}", id, analistaLogada());

        return TransacaoResponse.paraAnalise(
                transacaoRepository.save(transacao));
    }

    @Transactional
    public TransacaoResponse recusar(Long id) {
        Transacao transacao = buscarTransacaoRetida(id);

        var origem = transacao.getContaOrigem();

        origem.setSaldo(origem.getSaldo().add(transacao.getValor()));
        contaRepository.save(origem);

        transacao.setStatus(StatusTransacao.CANCELADA);
        transacao.setMotivo("Transferência recusada pela equipe de análise. O valor voltou para a sua conta.");
        log.info("Auditoria: transação {} recusada por {}", id, analistaLogada());

        return TransacaoResponse.paraAnalise(
                transacaoRepository.save(transacao));
    }

    private String analistaLogada() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    private Transacao buscarTransacaoRetida(Long id) {
        Transacao transacao = transacaoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Transação não encontrada"));

        if (transacao.getStatus() != StatusTransacao.RETIDA) {
            throw new RegraNegocioException(
                    "A transação não está aguardando análise");
        }

        return transacao;
    }
}
