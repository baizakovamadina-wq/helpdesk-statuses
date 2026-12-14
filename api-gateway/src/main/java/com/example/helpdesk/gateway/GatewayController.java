package com.example.helpdesk.gateway;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.http.client.SimpleClientHttpRequestFactory;

import java.net.URI;
import java.util.List;

@RestController
public class GatewayController {

    private final RestClient client;
    private final String authUrl;
    private final String ticketUrl;
    private final String analyticsUrl;

    public GatewayController(
            @Value("${app.auth-url}") String authUrl,
            @Value("${app.ticket-url}") String ticketUrl,
            @Value("${app.analytics-url}") String analyticsUrl
    ) {
        this.authUrl = authUrl;
        this.ticketUrl = ticketUrl;
        this.analyticsUrl = analyticsUrl;

        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(10000);

        this.client = RestClient.builder()
                .requestFactory(factory)
                .build();
    }

    @RequestMapping({
        "/api/me",
        "/api/v1/auth/**",
        "/api/v1/employees",
        "/api/v1/employees/**",
        "/api/v1/tickets",
        "/api/v1/tickets/**",
        "/api/v1/analytics/**"
    })
    public ResponseEntity<byte[]> forward(
            HttpServletRequest request,
            @RequestBody(required = false) byte[] body
    ) {

        String path = request.getRequestURI();
        String destination;

        if (path.equals("/api/me") ||
            path.startsWith("/api/v1/auth/") ||
            path.equals("/api/v1/employees") ||
            path.startsWith("/api/v1/employees/")) {

            destination = authUrl;

        } else if (
            path.equals("/api/v1/tickets") ||
            path.startsWith("/api/v1/tickets/")) {

            destination = ticketUrl;

        } else if (path.startsWith("/api/v1/analytics/")) {

            destination = analyticsUrl;

        } else {
            return ResponseEntity.notFound().build();
        }

        String query = request.getQueryString();

        URI target = URI.create(
            destination + path +
            (query == null ? "" : "?" + query)
        );

        try {
            var outbound = client
                .method(HttpMethod.valueOf(request.getMethod()))
                .uri(target)
                .headers(headers -> {
                    for (String name : List.of(
                        "Authorization",
                        "Content-Type",
                        "Accept",
                        "X-Correlation-ID"
                    )) {
                        String value = request.getHeader(name);
                        if (value != null) {
                            headers.set(name, value);
                        }
                    }
                });

            if (body != null && body.length > 0) {
                outbound.body(body);
            }

            return outbound.exchange((req, response) -> {

                HttpHeaders headers = new HttpHeaders();

                for (String name : List.of(
                    "Content-Type",
                    "Location",
                    "X-Correlation-ID",
                    "WWW-Authenticate"
                )) {
                    var values = response.getHeaders().get(name);

                    if (values != null) {
                        headers.put(name, values);
                    }
                }

                headers.setCacheControl("no-store");

                return new ResponseEntity<>(
                    response.getBody().readAllBytes(),
                    headers,
                    response.getStatusCode()
                );
            });

        } catch (RestClientException ex) {
            return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .build();
        }
    }
}
