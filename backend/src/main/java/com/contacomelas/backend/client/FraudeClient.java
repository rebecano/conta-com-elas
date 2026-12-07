package com.contacomelas.backend.client;

import com.contacomelas.backend.dto.FraudeRequest;
import com.contacomelas.backend.dto.FraudeResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.Optional;

@Slf4j
@Component
public class FraudeClient {

    private final RestClient restClient;

    public FraudeClient(@Value("${ml.api.url}") String url) {
        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(Duration.ofSeconds(2));
        fabrica.setReadTimeout(Duration.ofSeconds(3));

        this.restClient = RestClient.builder()
                .baseUrl(url)
                .requestFactory(fabrica)
                .build();
    }

    public Optional<FraudeResponse> avaliar(FraudeRequest pedido) {
        try {
            FraudeResponse resposta = restClient.post()
                    .uri("/prever")
                    .body(pedido)
                    .retrieve()
                    .body(FraudeResponse.class);
            return Optional.ofNullable(resposta);

        } catch (RestClientException e) {
            log.warn("Serviço de fraude indisponível: {}", e.getMessage());
            return Optional.empty();
        }
    }
}