package com.example.helpdesk.handler;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;

@RestController
public class NotificationController {

    private final JdbcTemplate jdbc;
    private final String secret;

    public NotificationController(
            JdbcTemplate jdbc,
            @Value("${app.internal.secret}") String secret
    ) {
        this.jdbc = jdbc;
        this.secret = secret;
    }

    @PostMapping("/notifications")
    public ResponseEntity<Void> receive(
            @RequestHeader(
                value = "X-Internal-Secret",
                defaultValue = ""
            ) String provided,
            @Valid @RequestBody NotificationRequest request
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

        if (!"IN_PROGRESS".equals(request.status())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST
            );
        }

        jdbc.update("""
            INSERT INTO notification (
                id, business_key, event_type, status
            )
            VALUES (?, ?, ?, ?)
            ON CONFLICT (business_key, event_type)
            DO NOTHING
            """,
            UUID.randomUUID(),
            request.businessKey(),
            "TICKET_STARTED",
            "RECORDED"
        );

        return ResponseEntity.noContent().build();
    }

    public record NotificationRequest(
        @NotBlank @Size(max = 255) String businessKey,
        @NotBlank String status
    ) {}
}
