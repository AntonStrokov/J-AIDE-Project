package com.antonstrokov.j_aide.core.integration.ollama;

import com.antonstrokov.j_aide.core.config.AiProperties;
import com.antonstrokov.j_aide.core.integration.ollama.dto.OllamaGenerateRequest;
import com.antonstrokov.j_aide.core.integration.ollama.dto.OllamaGenerateResponse;
import com.antonstrokov.j_aide.core.integration.ollama.dto.OllamaTagsResponse;
import com.antonstrokov.j_aide.core.integration.ollama.dto.OllamaVersionResponse;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Component
public class OllamaClient {
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);

    private final RestClient restClient;
    private final AiProperties aiProperties;

    public OllamaClient(AiProperties aiProperties) {
        this.aiProperties = aiProperties;

        final SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(CONNECT_TIMEOUT);
        requestFactory.setReadTimeout(Duration.ofSeconds(aiProperties.ollama().timeoutSeconds()));

        this.restClient = RestClient.builder()
                .requestFactory(requestFactory)
                .build();
    }

    public OllamaVersionResponse getVersion() {
        return restClient.get()
                .uri(buildVersionUrl())
                .retrieve()
                .body(OllamaVersionResponse.class);
    }

    private String buildVersionUrl() {
        return aiProperties.ollama().baseUrl() + "/api/version";
    }

    public OllamaTagsResponse getModels() {
        return restClient.get()
                .uri(buildTagsUrl())
                .retrieve()
                .body(OllamaTagsResponse.class);
    }

    private String buildTagsUrl() {
        return aiProperties.ollama().baseUrl() + "/api/tags";
    }

    public OllamaGenerateResponse generate(String prompt) {
        final OllamaGenerateRequest request = new OllamaGenerateRequest(
                aiProperties.ollama().model(),
                prompt,
                false
        );

        return restClient.post()
                .uri(buildGenerateUrl())
                .body(request)
                .retrieve()
                .body(OllamaGenerateResponse.class);
    }

    private String buildGenerateUrl() {
        return aiProperties.ollama().baseUrl() + "/api/generate";
    }
}
