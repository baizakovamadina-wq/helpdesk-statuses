package com.example.helpdesk.handler;

import java.util.UUID;
import java.time.OffsetDateTime;

public record TicketResponse(
        UUID id,
        String businessKey,
        String status,
        String title,
        String employeeEmail,
        String category,
        String requestType,
        String description,
        String priority,
        OffsetDateTime createdAt
) {
    public TicketResponse(UUID id, String businessKey, String status, String title) {
        this(id, businessKey, status, title,
                null, null, null, null, "MEDIUM", null);
    }
}
