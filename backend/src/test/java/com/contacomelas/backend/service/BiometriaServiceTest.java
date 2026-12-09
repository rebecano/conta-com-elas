package com.contacomelas.backend.service;

import com.contacomelas.backend.dto.BiometriaRequest;
import com.contacomelas.backend.dto.TransacaoResponse;
import com.contacomelas.backend.exception.RegraNegocioException;
import com.contacomelas.backend.model.*;
import com.contacomelas.backend.repository.ClienteRepository;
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
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BiometriaServiceTest {

    private static final long CARENCIA_MINUTOS = 1440;

    @Mock private ClienteRepository clienteRepository;
    @Mock private TransacaoRepository transacaoRepository;
    @Mock private ContaRepository contaRepository;
    @Mock private ContaService contaService;
    @Mock private AuthService authService;

    @InjectMocks private BiometriaService biometriaService;

    private Cliente ana;
    private Conta destino;
    private Transacao retida;

    @BeforeEach
    void preparar() {
        ReflectionTestUtils.setField(biometriaService, "carenciaMinutos", CARENCIA_MINUTOS);

        ana = new Cliente();
        ana.setId(1L);
        // Rosto cadastrado há 2 dias, já passou da carência
        ana.setBiometriaFacial(String.join(",", Collections.nCopies(128, "0.1")));
        ana.setBiometriaCadastradaEm(LocalDateTime.now().minusDays(2));

        Conta origem = new Conta();
        origem.setId(10L);
        origem.setNumero("100201");
        origem.setCliente(ana);
        origem.setSaldo(new BigDecimal("300.00"));

        destino = new Conta();
        destino.setId(20L);
        destino.setNumero("300401");
        destino.setSaldo(new BigDecimal("500.00"));

        retida = new Transacao();
        retida.setId(7L);
        retida.setTipo(TipoTransacao.TRANSFERENCIA);
        retida.setStatus(StatusTransacao.RETIDA);
        retida.setValor(new BigDecimal("2700.00"));
        retida.setContaOrigem(origem);
        retida.setContaDestino(destino);
        retida.setDataHora(LocalDateTime.now().minusHours(1));

        when(authService.clienteLogado()).thenReturn(ana);
        when(transacaoRepository.findById(7L)).thenReturn(Optional.of(retida));
        when(transacaoRepository.save(any(Transacao.class))).thenAnswer(chamada -> chamada.getArgument(0));
    }

    @Test
    @DisplayName("O cadastro guarda só os 128 números do rosto e a data do cadastro")
    void cadastraSoODescritor() {
        Cliente nova = new Cliente();
        when(authService.clienteLogado()).thenReturn(nova);

        biometriaService.cadastrar(new BiometriaRequest(rosto(0.25), true));

        assertThat(nova.getBiometriaFacial().split(",")).hasSize(128);
        assertThat(nova.getBiometriaCadastradaEm()).isNotNull();
    }

    @Test
    @DisplayName("A cliente pode apagar a biometria a qualquer momento")
    void removeBiometria() {
        biometriaService.remover();

        assertThat(ana.getBiometriaFacial()).isNull();
        assertThat(ana.getBiometriaCadastradaEm()).isNull();
    }

    @Test
    @DisplayName("Mesmo rosto: a transferência retida é concluída e o destino recebe o valor")
    void confirmaComOMesmoRosto() {
        TransacaoResponse resposta = biometriaService.confirmarTransacao(7L, rosto(0.11));

        assertThat(resposta.status()).isEqualTo(StatusTransacao.CONCLUIDA);
        assertThat(destino.getSaldo()).isEqualByComparingTo("3200.00");
    }

    @Test
    @DisplayName("Rosto diferente: a transferência continua retida e a tentativa é contada")
    void recusaRostoDiferente() {
        assertThatThrownBy(() -> biometriaService.confirmarTransacao(7L, rosto(0.2)))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("Rosto não reconhecido");

        assertThat(retida.getStatus()).isEqualTo(StatusTransacao.RETIDA);
        assertThat(retida.getTentativasBiometria()).isEqualTo(1);
        assertThat(destino.getSaldo()).isEqualByComparingTo("500.00");
    }

    @Test
    @DisplayName("Depois de 3 tentativas erradas, só a analista pode liberar")
    void bloqueiaDepoisDeTresTentativas() {
        retida.setTentativasBiometria(3);

        assertThatThrownBy(() -> biometriaService.confirmarTransacao(7L, rosto(0.1)))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("Limite de tentativas");

        assertThat(retida.getStatus()).isEqualTo(StatusTransacao.RETIDA);
    }

    @Test
    @DisplayName("Rosto cadastrado há pouco não confirma: protege contra quem invadiu a conta")
    void recusaRostoDentroDaCarencia() {
        ana.setBiometriaCadastradaEm(LocalDateTime.now().minusMinutes(10));

        assertThatThrownBy(() -> biometriaService.confirmarTransacao(7L, rosto(0.1)))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("não pode ser confirmada agora");

        assertThat(retida.getStatus()).isEqualTo(StatusTransacao.RETIDA);
        assertThat(destino.getSaldo()).isEqualByComparingTo("500.00");
    }

    @Test
    @DisplayName("Sem biometria cadastrada, a transferência segue para a analista")
    void recusaSemBiometria() {
        ana.setBiometriaFacial(null);
        ana.setBiometriaCadastradaEm(null);

        assertThatThrownBy(() -> biometriaService.confirmarTransacao(7L, rosto(0.1)))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("não pode ser confirmada agora");
    }

    @Test
    @DisplayName("Só transações retidas podem ser confirmadas")
    void recusaTransacaoQueNaoEstaRetida() {
        retida.setStatus(StatusTransacao.BLOQUEADA);

        assertThatThrownBy(() -> biometriaService.confirmarTransacao(7L, rosto(0.1)))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("em análise");

        assertThat(destino.getSaldo()).isEqualByComparingTo("500.00");
    }


    // Descritor de 128 números iguais: com 0.1 guardado, 0.11 fica a 0,11 de distância (mesma pessoa)
    // e 0.2 fica a 1,13 (pessoa diferente), o limite é 0,6
    private static List<Double> rosto(double valor) {
        return Collections.nCopies(128, valor);
    }
}
