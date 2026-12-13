package com.example.helpdesk.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

@Component
public class AuthSessionClient {

    private final RestClient client;

    public AuthSessionClient(
            @Value("${app.auth.base-url}") String baseUrl
    ) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);
        factory.setReadTimeout(2000);

        this.client = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
    }

    public SessionResponse validate(
            String token, String correlationId
    ) {
        return client.get()
                .uri("/internal/auth/validate")
                .headers(headers -> {
                    headers.setBearerAuth(token);
                    headers.set("X-Correlation-ID", correlationId);
                })
                .retrieve()
                .body(SessionResponse.class);
    }

    public record SessionResponse(
            boolean valid,
            String username,
            List<String> authorities
    ) {}
}
