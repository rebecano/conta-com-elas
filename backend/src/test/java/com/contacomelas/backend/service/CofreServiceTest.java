package com.contacomelas.backend.service;

import com.contacomelas.backend.dto.TransacaoResponse;
import com.contacomelas.backend.exception.RegraNegocioException;
import com.contacomelas.backend.model.*;
import com.contacomelas.backend.repository.ContaRepository;
import com.contacomelas.backend.repository.TransacaoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CofreServiceTest {

    private static final long ESPERA_MINUTOS = 1440;

    @Mock private ContaRepository contaRepository;
    @Mock private TransacaoRepository transacaoRepository;
    @Mock private ContaService contaService;
    @Mock private AuthService authService;

    @InjectMocks private CofreService cofreService;

    private Conta corrente;
    private Conta cofre;

    @BeforeEach
    void prepararContas() {
        ReflectionTestUtils.setField(cofreService, "esperaMinutos", ESPERA_MINUTOS);

        Cliente ana = new Cliente();
        ana.setId(1L);

        corrente = conta(10L, "100201", TipoConta.CORRENTE, "3000.00", ana);
        cofre = conta(11L, "100202", TipoConta.POUPANCA, "2000.00", ana);

        when(authService.clienteLogado()).thenReturn(ana);
        when(contaRepository.findByClienteIdAndTipo(1L, TipoConta.CORRENTE)).thenReturn(Optional.of(corrente));
        when(contaRepository.findByClienteIdAndTipo(1L, TipoConta.POUPANCA)).thenReturn(Optional.of(cofre));
        when(transacaoRepository.existsByContaOrigemIdAndStatus(11L, StatusTransacao.AGENDADA)).thenReturn(false);
        when(transacaoRepository.save(any(Transacao.class))).thenAnswer(chamada -> chamada.getArgument(0));
    }

    @Test
    @DisplayName("Guardar tira da conta e coloca no Cofre na hora")
    void guardaNaHora() {
        TransacaoResponse resposta = cofreService.guardar(new BigDecimal("500.00"));

        assertThat(resposta.tipo()).isEqualTo(TipoTransacao.GUARDAR_COFRE);
        assertThat(resposta.status()).isEqualTo(StatusTransacao.CONCLUIDA);
        assertThat(corrente.getSaldo()).isEqualByComparingTo("2500.00");
        assertThat(cofre.getSaldo()).isEqualByComparingTo("2500.00");
    }

    @Test
    @DisplayName("Não dá para guardar mais do que o saldo da conta")
    void naoGuardaSemSaldo() {
        assertThatThrownBy(() -> cofreService.guardar(new BigDecimal("3000.01")))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("Saldo insuficiente");

        assertThat(corrente.getSaldo()).isEqualByComparingTo("3000.00");
        assertThat(cofre.getSaldo()).isEqualByComparingTo("2000.00");
    }

    @Test
    @DisplayName("RN12: resgate de até metade do Cofre cai na conta na hora")
    void resgateAteAMetadeCaiNaHora() {
        TransacaoResponse resposta = cofreService.resgatar(new BigDecimal("1000.00"));

        assertThat(resposta.status()).isEqualTo(StatusTransacao.CONCLUIDA);
        assertThat(cofre.getSaldo()).isEqualByComparingTo("1000.00");
        assertThat(corrente.getSaldo()).isEqualByComparingTo("4000.00");
    }

    @Test
    @DisplayName("RN12: resgate de mais da metade fica agendado e o valor fica reservado")
    void resgateGrandeFicaAgendado() {
        LocalDateTime antes = LocalDateTime.now();

        TransacaoResponse resposta = cofreService.resgatar(new BigDecimal("1500.00"));

        assertThat(resposta.status()).isEqualTo(StatusTransacao.AGENDADA);
        assertThat(cofre.getSaldo()).isEqualByComparingTo("500.00");
        assertThat(corrente.getSaldo()).isEqualByComparingTo("3000.00");
        assertThat(resposta.dataLiberacao())
                .isAfterOrEqualTo(antes.plusMinutes(ESPERA_MINUTOS))
                .isBefore(LocalDateTime.now().plusMinutes(ESPERA_MINUTOS).plusSeconds(1));
    }

    @Test
    @DisplayName("Só pode haver um resgate agendado por vez")
    void naoAgendaDoisResgates() {
        when(transacaoRepository.existsByContaOrigemIdAndStatus(11L, StatusTransacao.AGENDADA)).thenReturn(true);

        assertThatThrownBy(() -> cofreService.resgatar(new BigDecimal("100.00")))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("resgate agendado");

        assertThat(cofre.getSaldo()).isEqualByComparingTo("2000.00");
    }

    @Test
    @DisplayName("Não dá para resgatar mais do que há no Cofre")
    void naoResgataSemSaldo() {
        assertThatThrownBy(() -> cofreService.resgatar(new BigDecimal("2000.01")))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("Saldo insuficiente no Cofre");
    }

    @Test
    @DisplayName("Cancelar um resgate agendado devolve o valor ao Cofre")
    void cancelarDevolveAoCofre() {
        cofre.setSaldo(new BigDecimal("500.00"));
        Transacao agendado = resgate(StatusTransacao.AGENDADA, "1500.00");
        when(transacaoRepository.findById(50L)).thenReturn(Optional.of(agendado));

        TransacaoResponse resposta = cofreService.cancelarResgate(50L);

        assertThat(resposta.status()).isEqualTo(StatusTransacao.CANCELADA);
        assertThat(cofre.getSaldo()).isEqualByComparingTo("2000.00");
        assertThat(corrente.getSaldo()).isEqualByComparingTo("3000.00");
    }

    @Test
    @DisplayName("Só dá para cancelar um resgate que ainda está agendado")
    void naoCancelaResgateConcluido() {
        when(transacaoRepository.findById(50L)).thenReturn(Optional.of(resgate(StatusTransacao.CONCLUIDA, "1500.00")));

        assertThatThrownBy(() -> cofreService.cancelarResgate(50L))
                .isInstanceOf(RegraNegocioException.class);

        assertThat(cofre.getSaldo()).isEqualByComparingTo("2000.00");
    }

    @Test
    @DisplayName("Depois da espera, o resgate agendado cai na conta automaticamente")
    void liberaResgatesVencidos() {
        Transacao vencido = resgate(StatusTransacao.AGENDADA, "1500.00");
        vencido.setDataLiberacao(LocalDateTime.now().minusMinutes(1));
        when(transacaoRepository.findByStatusAndDataLiberacaoBefore(any(), any())).thenReturn(List.of(vencido));

        cofreService.liberarRegatesVencidos();

        assertThat(vencido.getStatus()).isEqualTo(StatusTransacao.CONCLUIDA);
        assertThat(corrente.getSaldo()).isEqualByComparingTo("4500.00");
    }


    private static Conta conta(Long id, String numero, TipoConta tipo, String saldo, Cliente dona) {
        Conta conta = new Conta();
        conta.setId(id);
        conta.setNumero(numero);
        conta.setTipo(tipo);
        conta.setSaldo(new BigDecimal(saldo));
        conta.setStatus(StatusConta.ATIVA);
        conta.setCliente(dona);
        return conta;
    }

    private Transacao resgate(StatusTransacao status, String valor) {
        Transacao t = new Transacao();
        t.setId(50L);
        t.setTipo(TipoTransacao.RESGATAR_COFRE);
        t.setStatus(status);
        t.setValor(new BigDecimal(valor));
        t.setContaOrigem(cofre);
        t.setContaDestino(corrente);
        return t;
    }
}
