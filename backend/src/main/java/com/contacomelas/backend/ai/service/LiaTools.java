
package com.contacomelas.backend.ai.service;

import com.contacomelas.backend.model.Cliente;
import com.contacomelas.backend.model.Conta;
import com.contacomelas.backend.model.Transacao;
import com.contacomelas.backend.repository.ContaRepository;
import com.contacomelas.backend.repository.TransacaoRepository;
import com.contacomelas.backend.service.ClienteAutenticadaService;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class LiaTools {

    private final ClienteAutenticadaService clienteAutenticadaService;
    private final ContaRepository contaRepository;
    private final TransacaoRepository transacaoRepository;

    @Tool(description = "Consulta o saldo e o status de todas as contas da cliente autenticada. Use quando a cliente perguntar sobre seu saldo ou quanto dinheiro possui na conta.")
    public String consultarSaldo() {

        Cliente cliente = clienteAutenticadaService
                .buscarClienteAutenticada();

        List<Conta> contas = contaRepository
                .findByClienteId(cliente.getId());

        if (contas.isEmpty()) {
            return "Você ainda não possui contas abertas no Conta com Elas.";
        }

        StringBuilder resultado = new StringBuilder();

        for (Conta conta : contas) {
            resultado.append("Conta: ")
                    .append(conta.getTipo())
                    .append(" | Saldo: R$ ")
                    .append(conta.getSaldo())
                    .append(" | Status: ")
                    .append(conta.getStatus())
                    .append("\n");
        }

        return resultado.toString();
    }

    @Tool(description = "Consulta as dez transações mais recentes da cliente autenticada, incluindo transferências enviadas e recebidas. Use quando a cliente perguntar sobre seu extrato ou suas movimentações.")
    public String consultarExtrato() {

        Cliente cliente = clienteAutenticadaService
                .buscarClienteAutenticada();

        List<Conta> contas = contaRepository
                .findByClienteId(cliente.getId());

        if (contas.isEmpty()) {
            return "Você ainda não possui contas abertas no Conta com Elas.";
        }

        Map<Long, Transacao> transacoesUnicas = new HashMap<>();

        for (Conta conta : contas) {
            List<Transacao> transacoes = transacaoRepository
                    .findTop10ByContaOrigemIdOrContaDestinoIdOrderByDataHoraDesc(
                            conta.getId(),
                            conta.getId()
                    );

            for (Transacao transacao : transacoes) {
                transacoesUnicas.putIfAbsent(
                        transacao.getId(),
                        transacao
                );
            }
        }

        List<Transacao> ultimasTransacoes = new ArrayList<>(
                transacoesUnicas.values()
        );

        ultimasTransacoes.sort(
                Comparator.comparing(
                        Transacao::getDataHora,
                        Comparator.nullsLast(Comparator.reverseOrder())
                )
        );

        if (ultimasTransacoes.isEmpty()) {
            return "Você ainda não possui movimentações em suas contas.";
        }

        StringBuilder resultado = new StringBuilder(
                "Últimas movimentações da sua conta:\n"
        );

        ultimasTransacoes.stream()
                .limit(10)
                .forEach(transacao -> resultado
                        .append("Tipo: ").append(transacao.getTipo())
                        .append(" | Categoria: ").append(transacao.getCategoria())
                        .append(" | Valor: R$ ").append(transacao.getValor())
                        .append(" | Status: ").append(transacao.getStatus())
                        .append(" | Data: ").append(transacao.getDataHora())
                        .append("\n"));

        return resultado.toString();
    }

    @Tool(description = "Explica uma transação específica da cliente autenticada. Use quando a cliente perguntar sobre uma movimentação específica, informando o identificador da transação. Nunca consulte transações de outras clientes.")
    public String explicarTransacao(Long transacaoId) {

        Cliente cliente = clienteAutenticadaService
                .buscarClienteAutenticada();

        Transacao transacao = transacaoRepository
                .findById(transacaoId)
                .orElse(null);

        if (transacao == null) {
            return "Não encontrei uma transação disponível para consulta.";
        }

        boolean pertenceACliente =
                transacao.getContaOrigem().getCliente().getId()
                        .equals(cliente.getId())
                        ||
                        (transacao.getContaDestino() != null
                                && transacao.getContaDestino()
                                .getCliente().getId()
                                .equals(cliente.getId()));

        if (!pertenceACliente) {
            return "Não encontrei uma transação disponível para consulta.";
        }

        return "Detalhes da sua transação:"
                + "\nTipo: " + transacao.getTipo()
                + "\nModalidade: " + transacao.getModalidade()
                + "\nCategoria: " + transacao.getCategoria()
                + "\nValor: R$ " + transacao.getValor()
                + "\nStatus: " + transacao.getStatus()
                + "\nData: " + transacao.getDataHora();
    }
}
