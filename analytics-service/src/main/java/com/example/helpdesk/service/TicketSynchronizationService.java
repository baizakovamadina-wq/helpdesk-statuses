package com.example.helpdesk.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClient;
import org.springframework.http.client.SimpleClientHttpRequestFactory;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;
import java.time.OffsetDateTime;

@Service
public class TicketSynchronizationService {

    private static final Logger log =
        LoggerFactory.getLogger(
            TicketSynchronizationService.class
        );

    private final JdbcTemplate jdbc;
    private final TransactionTemplate transaction;
    private final RestClient client;
    private final String secret;

    public TicketSynchronizationService(
            JdbcTemplate jdbc,
            TransactionTemplate transaction,
            @Value("${app.ticket.base-url}") String baseUrl,
            @Value("${app.internal.secret}") String secret
    ) {
        this.jdbc = jdbc;
        this.transaction = transaction;
        this.secret = secret;

        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);
        factory.setReadTimeout(5000);

        this.client = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
    }

    @Scheduled(fixedDelay = 10000)
    public void synchronize() {

        try {
            Snapshot[] tickets = client.get()
                .uri("/internal/tickets/snapshot")
                .header("X-Internal-Secret", secret)
                .retrieve()
                .body(Snapshot[].class);

            if (tickets == null) {
                throw new IllegalStateException(
                    "Empty snapshot response"
                );
            }

            transaction.executeWithoutResult(status -> {

                jdbc.update("DELETE FROM ticket");

                for (Snapshot ticket : tickets) {

                    jdbc.update("""
                        INSERT INTO ticket (
                            id, business_key, title,
                            status, category, priority,
                            created_at, started_at,
                            resolved_at
                        )
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """,
                        ticket.id(),
                        ticket.business_key(),
                        ticket.title(),
                        ticket.status(),
                        ticket.category(),
                        ticket.priority(),
                        ticket.created_at(),
                        ticket.started_at(),
                        ticket.resolved_at()
                    );
                }
            });

            log.info(
                "Analytics synchronized: {} tickets",
                tickets.length
            );

        } catch (Exception ex) {
            log.warn(
                "Analytics synchronization failed: {}",
                ex.getClass().getSimpleName()
            );
        }
    }

    public record Snapshot(
        UUID id,
        String business_key,
        String title,
        String status,
        String category,
        String priority,
        OffsetDateTime created_at,
        OffsetDateTime started_at,
        OffsetDateTime resolved_at
    ) {}
}
