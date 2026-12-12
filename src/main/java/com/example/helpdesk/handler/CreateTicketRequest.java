package com.example.helpdesk.handler;

import com.example.helpdesk.domain.TicketPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateTicketRequest(
        @NotBlank String businessKey,
        @NotBlank @Size(max = 120) String title,
        @Size(max = 120) String category,
        @Size(max = 120) String requestType,
        @Size(max = 4000) String description,
        TicketPriority priority
) {
    public CreateTicketRequest(String businessKey, String title) {
        this(businessKey, title, null, null, null, TicketPriority.MEDIUM);
    }
}
