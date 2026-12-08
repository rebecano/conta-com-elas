package com.contacomelas.backend.service;

import com.contacomelas.backend.dto.BiometriaRequest;
import com.contacomelas.backend.dto.BiometriaStatusResponse;
import com.contacomelas.backend.dto.TransacaoResponse;
import com.contacomelas.backend.exception.RecursoNaoEncontradoException;
import com.contacomelas.backend.exception.RegraNegocioException;
import com.contacomelas.backend.model.Cliente;
import com.contacomelas.backend.model.Conta;
import com.contacomelas.backend.model.StatusTransacao;
import com.contacomelas.backend.model.Transacao;
import com.contacomelas.backend.repository.ClienteRepository;
import com.contacomelas.backend.repository.ContaRepository;
import com.contacomelas.backend.repository.TransacaoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Biometria facial (protótipo).
 *
 * O navegador transforma o rosto em 128 números (descritor do face-api.js).
 * Guardamos só esses números, nunca a foto. Para confirmar, comparamos o descritor
 * novo com o guardado pela distância euclidiana: quanto menor, mais parecidos.
 *
 * Proteção contra invasão de conta: o rosto só vale para transações feitas depois de um
 * período de carência a partir do cadastro (padrão: 24h). Assim, quem invadir a conta e
 * cadastrar o próprio rosto não consegue liberar transferências na hora.
 *
 * Limitação conhecida: não há prova de vida, então uma foto da cliente poderia passar.
 */
@Service
@RequiredArgsConstructor
public class BiometriaService {

    // Abaixo deste valor, os dois rostos são considerados da mesma pessoa (valor usual do face-api.js)
    private static final double LIMITE_DISTANCIA = 0.6;

    // Depois de 3 rostos não reconhecidos na mesma transação, só a analista pode liberar
    private static final int MAXIMO_TENTATIVAS = 3;

    private final ClienteRepository clienteRepository;
    private final TransacaoRepository transacaoRepository;
    private final ContaRepository contaRepository;
    private final ContaService contaService;
    private final AuthService authService;

    @Value("${biometria.carencia-minutos}")
    private long carenciaMinutos;

    @Transactional
    public BiometriaStatusResponse cadastrar(BiometriaRequest request) {
        Cliente cliente = authService.clienteLogado();
        cliente.setBiometriaFacial(paraTexto(request.descritor()));
        cliente.setBiometriaCadastradaEm(LocalDateTime.now());
        clienteRepository.save(cliente);
        return new BiometriaStatusResponse(true);
    }

    public BiometriaStatusResponse status() {
        Cliente cliente = authService.clienteLogado();
        return new BiometriaStatusResponse(cliente.getBiometriaFacial() != null);
    }

    // LGPD: a cliente pode apagar o dado biométrico quando quiser
    @Transactional
    public void remover() {
        Cliente cliente = authService.clienteLogado();
        cliente.setBiometriaFacial(null);
        cliente.setBiometriaCadastradaEm(null);
        clienteRepository.save(cliente);
    }

    // RN10: a cliente confirma com o rosto uma transferência retida.
    // noRollbackFor: a tentativa errada precisa ficar registrada mesmo com a mensagem de erro.
    @Transactional(noRollbackFor = RegraNegocioException.class)
    public TransacaoResponse confirmarTransacao(Long transacaoId, List<Double> descritor) {
        Cliente cliente = authService.clienteLogado();

        Transacao transacao = transacaoRepository.findById(transacaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Transação não encontrada"));

        contaService.validarPropriedade(transacao.getContaOrigem(), cliente);

        if (transacao.getStatus() != StatusTransacao.RETIDA) {
            throw new RegraNegocioException("Só é possível confirmar uma transação em análise");
        }

        // Sem cadastro, ou cadastro recente demais para esta transação: segue para a analista.
        // A mensagem é neutra de propósito, para não ensinar o caminho a quem invadiu a conta.
        if (!biometriaValidaPara(cliente, transacao)) {
            throw new RegraNegocioException(
                    "Esta transferência não pode ser confirmada agora. Ela será analisada pela nossa equipe.");
        }

        int tentativas = transacao.getTentativasBiometria() == null ? 0 : transacao.getTentativasBiometria();
        if (tentativas >= MAXIMO_TENTATIVAS) {
            throw new RegraNegocioException(
                    "Limite de tentativas atingido. A transferência será analisada pela nossa equipe.");
        }

        // Rosto diferente: a transação continua retida para a analista (não pune a cliente por foto ruim)
        if (!mesmaPessoa(cliente.getBiometriaFacial(), descritor)) {
            transacao.setTentativasBiometria(tentativas + 1);
            transacaoRepository.save(transacao);
            throw new RegraNegocioException(
                    "Rosto não reconhecido. A transação continua em análise pela equipe de segurança.");
        }

        // O valor já está reservado na origem: falta só creditar o destino
        Conta destino = transacao.getContaDestino();
        contaService.validarContaAtiva(destino);
        destino.setSaldo(destino.getSaldo().add(transacao.getValor()));
        contaRepository.save(destino);

        transacao.setStatus(StatusTransacao.CONCLUIDA);
        transacao.setDataLiberacao(LocalDateTime.now());
        transacao.setMotivo("Confirmada pela cliente com reconhecimento facial");

        return TransacaoResponse.from(transacaoRepository.save(transacao));
    }

    private boolean biometriaValidaPara(Cliente cliente, Transacao transacao) {
        if (cliente.getBiometriaFacial() == null || cliente.getBiometriaCadastradaEm() == null) {
            return false;
        }
        LocalDateTime passaAValer = cliente.getBiometriaCadastradaEm().plusMinutes(carenciaMinutos);
        return !passaAValer.isAfter(transacao.getDataHora());
    }

    private boolean mesmaPessoa(String salvo, List<Double> novo) {
        double[] guardado = paraVetor(salvo);
        double soma = 0;
        for (int i = 0; i < guardado.length; i++) {
            double diferenca = guardado[i] - novo.get(i);
            soma += diferenca * diferenca;
        }
        return Math.sqrt(soma) < LIMITE_DISTANCIA;
    }

    private String paraTexto(List<Double> descritor) {
        return descritor.stream()
                .map(String::valueOf)
                .collect(Collectors.joining(","));
    }

    private double[] paraVetor(String texto) {
        return Arrays.stream(texto.split(","))
                .mapToDouble(Double::parseDouble)
                .toArray();
    }
}
