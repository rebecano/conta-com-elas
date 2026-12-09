package com.contacomelas.backend.service;

import com.contacomelas.backend.client.FraudeClient;
import com.contacomelas.backend.dto.FraudeRequest;
import com.contacomelas.backend.dto.FraudeResponse;
import com.contacomelas.backend.dto.TransacaoResponse;
import com.contacomelas.backend.dto.TransferenciaRequest;
import com.contacomelas.backend.exception.RegraNegocioException;
import com.contacomelas.backend.model.*;
import com.contacomelas.backend.repository.ContaRepository;
import com.contacomelas.backend.repository.TransacaoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TransacaoServiceTest {

    @Mock private TransacaoRepository transacaoRepository;
    @Mock private ContaRepository contaRepository;
    @Mock private ContaService contaService;
    @Mock private FraudeClient fraudeClient;
    @Mock private AuthService authService;

    @InjectMocks private TransacaoService transacaoService;

    private Cliente ana;
    private Conta origem;
    private Conta destino;

    @BeforeEach
    void prepararContas() {
        ana = new Cliente();
        ana.setId(1L);
        ana.setNome("Ana");
        ana.setDataNascimento(LocalDate.of(1990, 3, 15));

        Cliente bia = new Cliente();
        bia.setId(2L);

        origem = conta(10L, "100201", TipoConta.CORRENTE, "3000.00", ana, 365);
        destino = conta(20L, "200301", TipoConta.CORRENTE, "500.00", bia, 60);

        when(contaService.buscarPorId(10L)).thenReturn(origem);
        when(authService.clienteLogado()).thenReturn(ana);
        when(contaRepository.findByNumero("200301")).thenReturn(Optional.of(destino));
        when(transacaoRepository.findByContaOrigemIdAndDataHoraAfter(anyLong(), any())).thenReturn(List.of());
        when(transacaoRepository.existsByContaOrigemIdAndContaDestinoIdAndStatus(anyLong(), anyLong(), any())).thenReturn(false);
        when(transacaoRepository.save(any(Transacao.class))).thenAnswer(chamada -> chamada.getArgument(0));
    }

    @Test
    @DisplayName("Probabilidade baixa: a transferência é concluída e os saldos mudam na hora")
    void liberaTransferenciaComProbabilidadeBaixa() {
        modeloResponde(0.05, "LIBERAR");

        TransacaoResponse resposta = transacaoService.transferir(pedido("100.00"));

        assertThat(resposta.status()).isEqualTo(StatusTransacao.CONCLUIDA);
        assertThat(origem.getSaldo()).isEqualByComparingTo("2900.00");
        assertThat(destino.getSaldo()).isEqualByComparingTo("600.00");
    }

    @Test
    @DisplayName("RN10: entre 0,3 e 0,5 a transferência fica retida e o valor fica reservado")
    void retemTransferenciaParaConfirmacao() {
        modeloResponde(0.40, "CONFIRMAR");

        TransacaoResponse resposta = transacaoService.transferir(pedido("2700.00"));

        assertThat(resposta.status()).isEqualTo(StatusTransacao.RETIDA);
        assertThat(origem.getSaldo()).isEqualByComparingTo("300.00");
        assertThat(destino.getSaldo()).isEqualByComparingTo("500.00");
    }

    @Test
    @DisplayName("RN09: a partir de 0,5 a transferência é bloqueada e o dinheiro não sai da conta")
    void bloqueiaTransferenciaComProbabilidadeAlta() {
        modeloResponde(0.70, "BLOQUEAR");

        TransacaoResponse resposta = transacaoService.transferir(pedido("2700.00"));

        assertThat(resposta.status()).isEqualTo(StatusTransacao.BLOQUEADA);
        assertThat(origem.getSaldo()).isEqualByComparingTo("3000.00");
        assertThat(destino.getSaldo()).isEqualByComparingTo("500.00");
    }

    @Test
    @DisplayName("RN11: se o serviço de ML não responde, a transferência fica retida e nunca é liberada")
    void retemQuandoServicoDeFraudeEstaFora() {
        when(fraudeClient.avaliar(any())).thenReturn(Optional.empty());

        TransacaoResponse resposta = transacaoService.transferir(pedido("100.00"));

        assertThat(resposta.status()).isEqualTo(StatusTransacao.RETIDA);
        assertThat(resposta.motivo()).contains("Não foi possível analisar");
        assertThat(origem.getSaldo()).isEqualByComparingTo("2900.00");
        assertThat(destino.getSaldo()).isEqualByComparingTo("500.00");
    }

    @Test
    @DisplayName("A cliente não vê a probabilidade de fraude, mas ela fica salva para a analista")
    void escondeProbabilidadeDaCliente() {
        modeloResponde(0.40, "CONFIRMAR");

        TransacaoResponse resposta = transacaoService.transferir(pedido("2700.00"));

        ArgumentCaptor<Transacao> salva = ArgumentCaptor.forClass(Transacao.class);
        verify(transacaoRepository).save(salva.capture());
        assertThat(resposta.probabilidadeFraude()).isNull();
        assertThat(salva.getValue().getProbabilidadeFraude()).isEqualTo(0.40);
    }

    @Test
    @DisplayName("O pedido ao modelo é montado com os dados do sistema")
    void montaVariaveisDoModelo() {
        Transacao deposito1 = transacaoAnterior(TipoTransacao.DEPOSITO, StatusTransacao.CONCLUIDA, "100.00");
        Transacao deposito2 = transacaoAnterior(TipoTransacao.DEPOSITO, StatusTransacao.CONCLUIDA, "100.00");
        when(transacaoRepository.findByContaOrigemIdAndDataHoraAfter(anyLong(), any())).thenReturn(List.of(deposito1, deposito2));
        modeloResponde(0.05, "LIBERAR");

        transacaoService.transferir(pedido("2700.00"));

        ArgumentCaptor<FraudeRequest> enviado = ArgumentCaptor.forClass(FraudeRequest.class);
        verify(fraudeClient).avaliar(enviado.capture());
        FraudeRequest r = enviado.getValue();

        assertThat(r.valor()).isEqualTo(2700.0);
        assertThat(r.saldoAntes()).isEqualTo(3000.0);
        assertThat(r.transacoes24h()).isEqualTo(3); // as 2 anteriores + a atual
        assertThat(r.idadeCliente()).isEqualTo(Period.between(ana.getDataNascimento(), LocalDate.now()).getYears());
        assertThat(r.tipoConta()).isEqualTo("corrente");
        assertThat(r.tipoTransacao()).isEqualTo("transferencia");
        assertThat(r.modalidade()).isEqualTo("pix");
        assertThat(r.categoria()).isEqualTo("nao_informada");
        assertThat(r.destinoNovo()).isEqualTo("sim");
        assertThat(r.idadeContaDestinoDias()).isEqualTo(60);
    }

    @Test
    @DisplayName("Destino que já recebeu transferência concluída não é considerado novo")
    void destinoConhecidoNaoENovo() {
        when(transacaoRepository.existsByContaOrigemIdAndContaDestinoIdAndStatus(10L, 20L, StatusTransacao.CONCLUIDA)).thenReturn(true);
        modeloResponde(0.05, "LIBERAR");

        transacaoService.transferir(pedido("100.00"));

        ArgumentCaptor<FraudeRequest> enviado = ArgumentCaptor.forClass(FraudeRequest.class);
        verify(fraudeClient).avaliar(enviado.capture());
        assertThat(enviado.getValue().destinoNovo()).isEqualTo("nao");
    }

    @Test
    @DisplayName("RN05: não transfere mais do que o saldo, e o modelo nem é chamado")
    void recusaSaldoInsuficiente() {
        assertThatThrownBy(() -> transacaoService.transferir(pedido("3000.01")))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessage("Saldo insuficiente");

        verify(fraudeClient, never()).avaliar(any());
        assertThat(origem.getSaldo()).isEqualByComparingTo("3000.00");
    }

    @Test
    @DisplayName("RN06: não transfere para a própria conta")
    void recusaTransferenciaParaAPropriaConta() {
        when(contaRepository.findByNumero("200301")).thenReturn(Optional.of(origem));

        assertThatThrownBy(() -> transacaoService.transferir(pedido("100.00")))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("diferente da origem");
    }

    @Test
    @DisplayName("RN08: o limite diário de R$ 5.000 conta as transferências concluídas e as retidas")
    void recusaQuandoPassaDoLimiteDiario() {
        origem.setSaldo(new BigDecimal("10000.00"));
        Transacao concluida = transacaoAnterior(TipoTransacao.TRANSFERENCIA, StatusTransacao.CONCLUIDA, "4000.00");
        Transacao retida = transacaoAnterior(TipoTransacao.TRANSFERENCIA, StatusTransacao.RETIDA, "900.00");
        Transacao bloqueada = transacaoAnterior(TipoTransacao.TRANSFERENCIA, StatusTransacao.BLOQUEADA, "3000.00");
        when(transacaoRepository.findByContaOrigemIdAndDataHoraAfter(eq(10L), any())).thenReturn(List.of(concluida, retida, bloqueada));

        // 4.000 + 900 já usados: mais 200 passa de 5.000 (a bloqueada não conta, porque o dinheiro não saiu)
        assertThatThrownBy(() -> transacaoService.transferir(pedido("200.00")))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("Limite diário");

        verify(fraudeClient, never()).avaliar(any());
    }

    @Test
    @DisplayName("RN08: dentro do limite diário a transferência segue para o modelo")
    void aceitaDentroDoLimiteDiario() {
        origem.setSaldo(new BigDecimal("10000.00"));
        Transacao concluida = transacaoAnterior(TipoTransacao.TRANSFERENCIA, StatusTransacao.CONCLUIDA, "4000.00");
        when(transacaoRepository.findByContaOrigemIdAndDataHoraAfter(eq(10L), any())).thenReturn(List.of(concluida));
        modeloResponde(0.05, "LIBERAR");

        TransacaoResponse resposta = transacaoService.transferir(pedido("1000.00"));

        assertThat(resposta.status()).isEqualTo(StatusTransacao.CONCLUIDA);
    }

    @Test
    @DisplayName("Ninguém transfere para um Cofre Delas: ele só recebe pelo Guardar da titular")
    void recusaTransferenciaParaCofre() {
        destino.setTipo(TipoConta.POUPANCA);

        assertThatThrownBy(() -> transacaoService.transferir(pedido("100.00")))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("Cofre Delas");
    }

    @Test
    @DisplayName("O Cofre não transfere direto: o dinheiro sai dele só pelo resgate (RN12)")
    void recusaTransferenciaSaindoDoCofre() {
        origem.setTipo(TipoConta.POUPANCA);

        assertThatThrownBy(() -> transacaoService.transferir(pedido("100.00")))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("resgate");

        verify(fraudeClient, never()).avaliar(any());
    }


    private void modeloResponde(double probabilidade, String decisao) {
        when(fraudeClient.avaliar(any())).thenReturn(Optional.of(new FraudeResponse(probabilidade, decisao)));
    }

    private TransferenciaRequest pedido(String valor) {
        return new TransferenciaRequest(10L, "200301", new BigDecimal(valor), Modalidade.PIX, null);
    }

    private static Conta conta(Long id, String numero, TipoConta tipo, String saldo, Cliente dona, int diasDeVida) {
        Conta conta = new Conta();
        conta.setId(id);
        conta.setNumero(numero);
        conta.setTipo(tipo);
        conta.setSaldo(new BigDecimal(saldo));
        conta.setStatus(StatusConta.ATIVA);
        conta.setCliente(dona);
        conta.setDataCriacao(LocalDateTime.now().minusDays(diasDeVida));
        return conta;
    }

    private Transacao transacaoAnterior(TipoTransacao tipo, StatusTransacao status, String valor) {
        Transacao t = new Transacao();
        t.setTipo(tipo);
        t.setStatus(status);
        t.setValor(new BigDecimal(valor));
        t.setContaOrigem(origem);
        t.setDataHora(LocalDateTime.now().minusHours(1));
        return t;
    }
}
