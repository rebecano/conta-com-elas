package com.contacomelas.backend.service;

import com.contacomelas.backend.dto.ContaResponse;
import com.contacomelas.backend.dto.MovimentacaoRequest;
import com.contacomelas.backend.dto.TransacaoResponse;
import com.contacomelas.backend.exception.RegraNegocioException;
import com.contacomelas.backend.model.*;
import com.contacomelas.backend.repository.ContaRepository;
import com.contacomelas.backend.repository.TransacaoRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TransacaoService {

    private final TransacaoRepository transacaoRepository;
    private final ContaRepository contaRepository;
    private final ContaService contaService;

    @Transactional
    public TransacaoResponse depositar(MovimentacaoRequest request) {
        Conta conta = contaService.buscarPorId(request.contaId());
        contaService.validarContaAtiva(conta);

        BigDecimal saldoAntes = conta.getSaldo();
        conta.setSaldo(saldoAntes.add(request.valor()));
        contaRepository.save(conta);

        Transacao transacao = new Transacao();
        transacao.setTipo(TipoTransacao.DEPOSITO);
        transacao.setModalidade(Modalidade.NAO_SE_APLICA);
        transacao.setCategoria("deposito");
        transacao.setValor(request.valor());
        transacao.setSaldoAntes(saldoAntes);
        transacao.setContaOrigem(conta);
        transacao.setStatus(StatusTransacao.CONCLUIDA);

        Transacao transacaoSalva = transacaoRepository.save(transacao);
        return TransacaoResponse.from(transacaoSalva);

    }

    @Transactional
    public TransacaoResponse sacar(MovimentacaoRequest request) {
        Conta conta = contaService.buscarPorId(request.contaId());
        contaService.validarContaAtiva(conta);

        BigDecimal saldoAntes = conta.getSaldo();
        if (saldoAntes.compareTo(request.valor()) < 0) {
            throw new RegraNegocioException("Saldo insuficiente");
        }

        conta.setSaldo(saldoAntes.subtract(request.valor()));
        contaRepository.save(conta);

        Transacao transacao = new Transacao();
        transacao.setTipo(TipoTransacao.SAQUE);
        transacao.setModalidade(Modalidade.NAO_SE_APLICA);
        transacao.setCategoria("nao_informada");
        transacao.setValor(request.valor());
        transacao.setSaldoAntes(saldoAntes);
        transacao.setContaOrigem(conta);
        transacao.setStatus(StatusTransacao.CONCLUIDA);

        Transacao transacaoSalva = transacaoRepository.save(transacao);
        return TransacaoResponse.from(transacaoSalva);
    }

    public ContaResponse consultarSaldo(Long contaId) {
        Conta conta = contaService.buscarPorId(contaId);
        return ContaResponse.from(conta);
    }

    public List<TransacaoResponse> extrato(Long contaId) {
        contaService.buscarPorId(contaId);

        List<Transacao> transacoes = transacaoRepository.findTop10ByContaOrigemIdOrderByDataHoraDesc(contaId);
        List<TransacaoResponse> resposta = new ArrayList<>();
        for (Transacao transacao : transacoes) {
            resposta.add(TransacaoResponse.from(transacao));
        }
        return resposta;
    }
}
