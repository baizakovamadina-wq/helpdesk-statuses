package com.example.helpdesk.client;

import com.example.helpdesk.domain.DownstreamRejected;
import com.example.helpdesk.domain.DownstreamUnavailable;
import com.example.helpdesk.domain.TicketNotifier;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.Map;

@Component
public class HttpTicketNotifier implements TicketNotifier {

    private final RestClient client;
    private final String internalSecret;

    public HttpTicketNotifier(
            RestClient downstreamClient,
            @Value("${app.internal.secret}") String internalSecret
    ) {
        this.client = downstreamClient;
        this.internalSecret = internalSecret;
    }

    @Override
    public void notifyCreated(String businessKey) {

        try {
            client.post()
                    .uri("/notifications")
                    .header("X-Internal-Secret", internalSecret)
                    .body(Map.of(
                            "businessKey", businessKey,
                            "status", "IN_PROGRESS"
                    ))
                    .retrieve()
                    .toBodilessEntity();

        } catch (ResourceAccessException ex) {

            throw new DownstreamUnavailable(
                    "downstream unavailable"
            );

        } catch (RestClientResponseException ex) {

            int status = ex.getStatusCode().value();

            if (status == 429 || status >= 500) {
                throw new DownstreamUnavailable(
                        "downstream " + status
                );
            }

            throw new DownstreamRejected(
                    "downstream " + status
            );
        }
    }
}
