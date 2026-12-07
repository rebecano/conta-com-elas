package com.contacomelas.backend.service;

import com.contacomelas.backend.dto.TransacaoResponse;
import com.contacomelas.backend.exception.RecursoNaoEncontradoException;
import com.contacomelas.backend.exception.RegraNegocioException;
import com.contacomelas.backend.model.*;
import com.contacomelas.backend.repository.ContaRepository;
import com.contacomelas.backend.repository.TransacaoRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CofreService {

    private static final BigDecimal LIMITE_RESGATE_IMEDIATO = new BigDecimal("0.5");

    private final ContaRepository contaRepository;
    private final TransacaoRepository transacaoRepository;
    private final ContaService contaService;
    private final AuthService authService;

    @Value("${cofre.espera-minutos}")
    private long esperaMinutos;

    // Conta corrente -> Cofre: sempre na hora
    @Transactional
    public TransacaoResponse guardar(BigDecimal valor) {
        Cliente cliente = authService.clienteLogado();
        Conta corrente = buscarConta(cliente, TipoConta.CORRENTE);
        Conta cofre = buscarConta(cliente, TipoConta.POUPANCA);
        contaService.validarContaAtiva(corrente);
        contaService.validarContaAtiva(cofre);

        BigDecimal saldoAntes = corrente.getSaldo();
        if (saldoAntes.compareTo(valor) < 0) {
            throw new RegraNegocioException("Saldo insuficiente na conta corrente");
        }

        corrente.setSaldo(saldoAntes.subtract(valor));
        cofre.setSaldo(cofre.getSaldo().add(valor));
        contaRepository.save(corrente);
        contaRepository.save(cofre);

        Transacao transacao = novaTransacao(TipoTransacao.GUARDAR_COFRE, corrente, cofre, valor, saldoAntes);
        transacao.setStatus(StatusTransacao.CONCLUIDA);
        return TransacaoResponse.from(transacaoRepository.save(transacao));
    }

    // Cofre -> conta corrente: RN12
    @Transactional
    public TransacaoResponse resgatar(BigDecimal valor) {
        Cliente cliente = authService.clienteLogado();
        Conta cofre = buscarConta(cliente, TipoConta.POUPANCA);
        Conta corrente = buscarConta(cliente, TipoConta.CORRENTE);
        contaService.validarContaAtiva(cofre);
        contaService.validarContaAtiva(corrente);

        BigDecimal saldoAntes = cofre.getSaldo();
        if (saldoAntes.compareTo(valor) < 0) {
            throw new RegraNegocioException("Saldo insuficiente no Cofre");
        }
        if (transacaoRepository.existsByContaOrigemIdAndStatus(cofre.getId(), StatusTransacao.AGENDADA)) {
            throw new RegraNegocioException("Já existe um resgate agendado. Aguarde a liberação ou cancele antes de pedir outro.");
        }

        // O valor sai do Cofre na hora (fica reservado)
        cofre.setSaldo(saldoAntes.subtract(valor));
        contaRepository.save(cofre);

        Transacao transacao = novaTransacao(TipoTransacao.RESGATAR_COFRE, cofre, corrente, valor, saldoAntes);

        BigDecimal metadeDoCofre = saldoAntes.multiply(LIMITE_RESGATE_IMEDIATO);
        if (valor.compareTo(metadeDoCofre) > 0) {
            // RN12: resgate de mais da metade espera o período de segurança
            transacao.setStatus(StatusTransacao.AGENDADA);
            transacao.setDataLiberacao(LocalDateTime.now().plusMinutes(esperaMinutos));
            transacao.setMotivo("Resgate acima de 50% do Cofre. Por segurança, o valor será liberado após o período de espera. Se não foi você, cancele o resgate.");
        } else {
            corrente.setSaldo(corrente.getSaldo().add(valor));
            contaRepository.save(corrente);
            transacao.setStatus(StatusTransacao.CONCLUIDA);
        }

        return TransacaoResponse.from(transacaoRepository.save(transacao));
    }

    // Se a cliente desiste, o valor volta para o Cofre
    @Transactional
    public TransacaoResponse cancelarResgate(Long transacaoId) {
        Cliente cliente = authService.clienteLogado();
        Transacao transacao = transacaoRepository.findById(transacaoId).orElseThrow(() -> new RecursoNaoEncontradoException("Resgate não encontrado"));

        Conta cofre = transacao.getContaOrigem();
        contaService.validarPropriedade(cofre, cliente);

        if (transacao.getStatus() != StatusTransacao.AGENDADA) {
            throw new RegraNegocioException("Só é possível cancelar um resgate que ainda está agendado");
        }

        cofre.setSaldo(cofre.getSaldo().add(transacao.getValor()));
        contaRepository.save(cofre);

        transacao.setStatus(StatusTransacao.CANCELADA);
        transacao.setMotivo("Resgate cancelado pela cliente");
        return TransacaoResponse.from(transacaoRepository.save(transacao));
    }

    // Roda a cada minuto e libera os resgates que a espera já acabou
    @Scheduled(fixedRate = 60_000)
    @Transactional
    public void liberarRegatesVencidos() {
        List<Transacao> vencidos = transacaoRepository.findByStatusAndDataLiberacaoBefore(StatusTransacao.AGENDADA, LocalDateTime.now());

        for (Transacao transacao : vencidos) {
            Conta corrente = transacao.getContaDestino();
            corrente.setSaldo(corrente.getSaldo().add(transacao.getValor()));
            contaRepository.save(corrente);

            transacao.setStatus(StatusTransacao.CONCLUIDA);
            transacao.setMotivo("Resgate liberado após o período de segurança");
            transacaoRepository.save(transacao);
            log.info("Regate {} liberado", transacao.getId());
        }
    }

    private Conta buscarConta(Cliente cliente, TipoConta tipo) {
        String mensagem = tipo == TipoConta.POUPANCA
                ? "Você ainda não abriu o Cofre Delas"
                : "Você ainda não tem conta corrente";
        return contaRepository.findByClienteIdAndTipo(cliente.getId(), tipo).orElseThrow(() -> new RecursoNaoEncontradoException(mensagem));
    }

    private Transacao novaTransacao(TipoTransacao tipo, Conta origem, Conta destino, BigDecimal valor, BigDecimal saldoAntes) {
        Transacao transacao = new Transacao();
        transacao.setTipo(tipo);
        transacao.setModalidade(Modalidade.NAO_SE_APLICA);
        transacao.setCategoria("cofre");
        transacao.setValor(valor);
        transacao.setSaldoAntes(saldoAntes);
        transacao.setContaOrigem(origem);
        transacao.setContaDestino(destino);
        return transacao;
    }
}