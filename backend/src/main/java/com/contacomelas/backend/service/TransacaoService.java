package com.contacomelas.backend.service;

import com.contacomelas.backend.dto.ContaResponse;
import com.contacomelas.backend.dto.MovimentacaoRequest;
import com.contacomelas.backend.dto.TransacaoResponse;
import com.contacomelas.backend.dto.TransferenciaRequest;
import com.contacomelas.backend.dto.FraudeRequest;
import com.contacomelas.backend.dto.FraudeResponse;
import com.contacomelas.backend.client.FraudeClient;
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
import java.time.Period;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TransacaoService {

    private final TransacaoRepository transacaoRepository;
    private final ContaRepository contaRepository;
    private final ContaService contaService;
    private final FraudeClient fraudeClient;
    private final AuthService authService;

    private static final BigDecimal LIMITE_DIARIO = new BigDecimal("5000.00");

    @Transactional
    public TransacaoResponse depositar(MovimentacaoRequest request) {
        Conta conta = contaService.buscarPorId(request.contaId());

        Cliente cliente = authService.clienteLogado();
        contaService.validarPropriedade(conta, cliente);

        if (conta.getTipo() == TipoConta.POUPANCA) {
            throw new RegraNegocioException("Para colocar dinheiro no Cofre Delas, use a opção Guardar.");
        }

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

        if (conta.getTipo() == TipoConta.POUPANCA) {
            throw new RegraNegocioException("Para sacar do Cofre Delas, faça primeiro o resgate para a conta corrente.");
        }

        contaService.validarContaAtiva(conta);

        BigDecimal saldoAntes = conta.getSaldo();
        if (saldoAntes.compareTo(request.valor()) < 0) {
            throw new RegraNegocioException("Saldo insuficiente");
        }

        // RN08: o saque também conta no limite diário (senão seria um jeito de esvaziar a conta sem limite)
        validarLimiteDiario(conta.getId(), request.valor());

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

        // Enviadas e recebidas pela conta
        List<Transacao> transacoes =
                transacaoRepository.findTop10ByContaOrigemIdOrContaDestinoIdOrderByDataHoraDesc(contaId, contaId);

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

        if (origem.getTipo() == TipoConta.POUPANCA) {
            throw new RegraNegocioException("Para tirar dinheiro do Cofre Delas, use o resgate.");
        }

        Conta destino = contaRepository.findByNumero(request.numeroContaDestino())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Conta de destino não encontrada"));

        // O Cofre Delas só recebe dinheiro pelo "guardar" da própria titular
        if (destino.getTipo() == TipoConta.POUPANCA) {
            throw new RegraNegocioException(
                    "Não é possível transferir para um Cofre Delas. Para guardar dinheiro no seu Cofre, use a opção Guardar.");
        }

        // RN06: não pode transferir para a própria conta
        if (origem.getId().equals(destino.getId())) {
            throw new RegraNegocioException("A conta de destino deve ser diferente da origem");
        }

        // RN07: conta bloqueada não envia nem recebe
        contaService.validarContaAtiva(origem);
        contaService.validarContaAtiva(destino);

        // RN05: não pode deixar o saldo negativo
        BigDecimal saldoAntes = origem.getSaldo();
        if (saldoAntes.compareTo(request.valor()) < 0) {
            throw new RegraNegocioException("Saldo insuficiente");
        }

        // RN08: limite diário de R$ 5.000 em saídas (transferências e saques)
        validarLimiteDiario(origem.getId(), request.valor());

        // RN09 a RN11: análise de fraude antes de mexer nos saldos
        String categoria = request.categoria();
        if (categoria == null || categoria.isBlank()) {
            categoria = "nao_informada";
        }

        FraudeRequest pedido = montarPedidoFraude(origem, destino, request.valor(), saldoAntes, request.modalidade(), categoria);
        Optional<FraudeResponse> analise = fraudeClient.avaliar(pedido);

        Transacao transacao = new Transacao();
        transacao.setTipo(TipoTransacao.TRANSFERENCIA);
        transacao.setModalidade(request.modalidade());
        transacao.setCategoria(categoria);
        transacao.setValor(request.valor());
        transacao.setSaldoAntes(saldoAntes);
        transacao.setContaOrigem(origem);
        transacao.setContaDestino(destino);

        if (analise.isEmpty()) {
            // RN11: sem análise, o valor fica reservado até a revisão
            reservarValor(origem, saldoAntes, request.valor());
            transacao.setStatus(StatusTransacao.RETIDA);
            transacao.setMotivo("Não foi possível analisar a transação agora. O valor ficou reservado até a revisão.");
        } else {
            FraudeResponse resultado = analise.get();
            transacao.setProbabilidadeFraude(resultado.probabilidade());

            switch (resultado.decisao()) {
                case "BLOQUEAR" -> {
                    // RN09: o dinheiro não sai da conta
                    transacao.setStatus(StatusTransacao.BLOQUEADA);
                    transacao.setMotivo("Transação bloqueada por suspeita de fraude.");
                }
                case "CONFIRMAR" -> {
                    // RN10: o valor fica reservado até a confirmação
                    reservarValor(origem, saldoAntes, request.valor());
                    transacao.setStatus(StatusTransacao.RETIDA);
                    transacao.setMotivo("Transação retida para confirmação. O valor ficou reservado.");
                }
                default -> {
                    origem.setSaldo(saldoAntes.subtract(request.valor()));
                    destino.setSaldo(destino.getSaldo().add(request.valor()));
                    contaRepository.save(origem);
                    contaRepository.save(destino);
                    transacao.setStatus(StatusTransacao.CONCLUIDA);
                }
            }
        }

        Transacao transacaoSalva = transacaoRepository.save(transacao);
        return TransacaoResponse.from(transacaoSalva);
    }

    private void reservarValor(Conta origem, BigDecimal saldoAntes, BigDecimal valor) {
        origem.setSaldo(saldoAntes.subtract(valor));
        contaRepository.save(origem);
    }

    private FraudeRequest montarPedidoFraude(Conta origem, Conta destino, BigDecimal valor, BigDecimal saldoAntes, Modalidade modalidade, String categoria) {
        int idadeCliente = Period.between(origem.getCliente().getDataNascimento(), LocalDate.now()).getYears();

        long idadeContaDestino = ChronoUnit.DAYS.between(destino.getDataCriacao(), LocalDateTime.now());

        int transacoes24h = transacaoRepository
                .findByContaOrigemIdAndDataHoraAfter(origem.getId(), LocalDateTime.now().minusHours(24))
                .size() + 1;

        boolean jaTransferiuAntes = transacaoRepository.existsByContaOrigemIdAndContaDestinoIdAndStatus(
                origem.getId(), destino.getId(), StatusTransacao.CONCLUIDA);

        return new FraudeRequest(
                valor.doubleValue(),
                saldoAntes.doubleValue(),
                transacoes24h,
                idadeCliente,
                origem.getTipo().name().toLowerCase(),
                "transferencia",
                modalidade.name().toLowerCase(),
                categoria,
                jaTransferiuAntes ? "nao" : "sim",
                idadeContaDestino
        );
    }

    private void validarLimiteDiario(Long contaId, BigDecimal valor) {
        if (somarSaidasDeHoje(contaId).add(valor).compareTo(LIMITE_DIARIO) > 0) {
            throw new RegraNegocioException(
                    "Limite diário de R$ 5.000,00 em transferências e saques atingido");
        }
    }

    // Soma as saídas do dia: concluídas e também as retidas, porque o valor delas já está reservado
    // e pode ser liberado depois (sem isso, várias transferências retidas furariam o limite)
    private BigDecimal somarSaidasDeHoje(Long contaId) {
        LocalDateTime inicioDoDia = LocalDate.now().atStartOfDay();
        List<Transacao> transacoes = transacaoRepository.findByContaOrigemIdAndDataHoraAfter(contaId, inicioDoDia);

        BigDecimal total = BigDecimal.ZERO;
        for (Transacao t : transacoes) {
            boolean saida = t.getTipo() == TipoTransacao.TRANSFERENCIA || t.getTipo() == TipoTransacao.SAQUE;
            boolean contaNoLimite = t.getStatus() == StatusTransacao.CONCLUIDA || t.getStatus() == StatusTransacao.RETIDA;
            if (saida && contaNoLimite) {
                total = total.add(t.getValor());
            }
        }
        return total;
    }
}
