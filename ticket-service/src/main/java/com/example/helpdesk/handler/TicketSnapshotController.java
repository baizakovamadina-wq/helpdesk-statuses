package com.example.helpdesk.handler;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Map;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;

@RestController
public class TicketSnapshotController {

    private final JdbcTemplate jdbc;
    private final String secret;

    public TicketSnapshotController(
            JdbcTemplate jdbc,
            @Value("${app.internal.secret}") String secret
    ) {
        this.jdbc = jdbc;
        this.secret = secret;
    }

    @GetMapping("/internal/tickets/snapshot")
    public List<Map<String, Object>> snapshot(
            @RequestHeader(
                value = "X-Internal-Secret",
                defaultValue = ""
            ) String provided
    ) {

        if (secret.length() < 32 ||
            !MessageDigest.isEqual(
                secret.getBytes(StandardCharsets.UTF_8),
                provided.getBytes(StandardCharsets.UTF_8)
            )) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN
            );
        }

        return jdbc.queryForList("""
            SELECT id, business_key, title, status,
                   category, priority, created_at,
                   started_at, resolved_at
            FROM ticket
            ORDER BY id
            """);
    }
}
