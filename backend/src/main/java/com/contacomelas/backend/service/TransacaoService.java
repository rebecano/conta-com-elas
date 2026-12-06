package com.contacomelas.backend.service;

import com.contacomelas.backend.dto.ContaResponse;
import com.contacomelas.backend.dto.MovimentacaoRequest;
import com.contacomelas.backend.dto.TransacaoResponse;
import com.contacomelas.backend.dto.TransferenciaRequest;
import com.contacomelas.backend.exception.RecursoNaoEncontradoException;
import com.contacomelas.backend.exception.RegraNegocioException;
import com.contacomelas.backend.model.*;
import com.contacomelas.backend.repository.ContaRepository;
import com.contacomelas.backend.repository.TransacaoRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TransacaoService {

    private final TransacaoRepository transacaoRepository;
    private final ContaRepository contaRepository;
    private final ContaService contaService;
    private final AuthService authService;

    @Transactional
    public TransacaoResponse depositar(MovimentacaoRequest request) {
        Conta conta = contaService.buscarPorId(request.contaId());

        Cliente cliente = authService.clienteLogado();
        contaService.validarPropriedade(conta, cliente);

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

        Cliente cliente = authService.clienteLogado();
        contaService.validarPropriedade(conta, cliente);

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

        Cliente cliente = authService.clienteLogado();
        contaService.validarPropriedade(conta, cliente);

        return ContaResponse.from(conta);
    }

    public List<TransacaoResponse> extrato(Long contaId) {
        Conta conta = contaService.buscarPorId(contaId);

        Cliente cliente = authService.clienteLogado();
        contaService.validarPropriedade(conta, cliente);

        List<Transacao> transacoes =
                transacaoRepository.findTop10ByContaOrigemIdOrderByDataHoraDesc(contaId);

        List<TransacaoResponse> resposta = new ArrayList<>();

        for (Transacao transacao : transacoes) {
            resposta.add(TransacaoResponse.from(transacao));
        }

        return resposta;
    }

    @Transactional
    public TransacaoResponse transferir(TransferenciaRequest request) {
        Conta origem = contaService.buscarPorId(request.contaOrigemId());

        Cliente cliente = authService.clienteLogado();
        contaService.validarPropriedade(origem, cliente);

        Conta destino = contaRepository.findByNumero(request.numeroContaDestino())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Conta de destino não encontrada"));

        // RN06: não pode transferir para a própria conta
        if (origem.getId().equals(destino.getId())) {
            throw new RegraNegocioException(
                    "A conta de destino deve ser diferente da origem");
        }

        // RN07: conta bloqueada não envia nem recebe
        contaService.validarContaAtiva(origem);
        contaService.validarContaAtiva(destino);

        // RN05: não pode deixar o saldo negativo
        BigDecimal saldoAntes = origem.getSaldo();
        if (saldoAntes.compareTo(request.valor()) < 0) {
            throw new RegraNegocioException("Saldo insuficiente");
        }

        // RN08: limite diário de R$ 5.000 em transferências
        BigDecimal totalHoje = somarTransferenciasDeHoje(origem.getId());
        BigDecimal limiteDiario = new BigDecimal("5000");

        if (totalHoje.add(request.valor()).compareTo(limiteDiario) > 0) {
            throw new RegraNegocioException(
                    "Limite diário de transferência atingido");
        }

        // FRENTE 3: aqui entram o Cofre (RN12) e o modelo de fraude (RN09 a RN11)

        origem.setSaldo(saldoAntes.subtract(request.valor()));
        destino.setSaldo(destino.getSaldo().add(request.valor()));

        contaRepository.save(origem);
        contaRepository.save(destino);

        String categoria = request.categoria();
        if (categoria == null || categoria.isBlank()) {
            categoria = "nao_informada";
        }

        Transacao transacao = new Transacao();
        transacao.setTipo(TipoTransacao.TRANSFERENCIA);
        transacao.setModalidade(request.modalidade());
        transacao.setCategoria(categoria);
        transacao.setValor(request.valor());
        transacao.setSaldoAntes(saldoAntes);
        transacao.setContaOrigem(origem);
        transacao.setContaDestino(destino);
        transacao.setStatus(StatusTransacao.CONCLUIDA);

        Transacao transacaoSalva = transacaoRepository.save(transacao);
        return TransacaoResponse.from(transacaoSalva);
    }

    private BigDecimal somarTransferenciasDeHoje(Long contaId) {
        LocalDateTime inicioDoDia = LocalDate.now().atStartOfDay();
        List<Transacao> transacoes = transacaoRepository.findByContaOrigemIdAndDataHoraAfter(contaId, inicioDoDia);

        BigDecimal total = BigDecimal.ZERO;
        for (Transacao t : transacoes) {
            if (t.getTipo() == TipoTransacao.TRANSFERENCIA && t.getStatus() == StatusTransacao.CONCLUIDA) {
                total = total.add(t.getValor());
            }
        }
        return total;
    }
}
