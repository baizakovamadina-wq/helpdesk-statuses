package com.example.helpdesk;

import com.example.helpdesk.domain.TicketNotFound;
import com.example.helpdesk.domain.Rule;
import com.example.helpdesk.domain.TicketNotifier;
import com.example.helpdesk.handler.TicketService;
import com.example.helpdesk.persistence.TicketEntity;
import com.example.helpdesk.persistence.TicketJpa;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TicketOwnershipTest {

    private TicketJpa repository;
    private TicketService service;
    private UUID id;

    @BeforeEach
    void setUp() {
        repository = mock(TicketJpa.class);

        service = new TicketService(
                mock(Rule.class),
                repository,
                mock(TicketNotifier.class)
        );

        id = UUID.randomUUID();

        TicketEntity ticket = new TicketEntity();
        ticket.setId(id);
        ticket.setBusinessKey("SECURITY-001");
        ticket.setTitle("VPN access");
        ticket.setStatus("OPEN");
        ticket.setEmployeeEmail("employee@helpdesk.example");

        when(repository.findById(id))
                .thenReturn(Optional.of(ticket));
    }

    @Test
    void employeeCanReadOwnTicket() {
        var response = service.findAuthorizedTicket(
                id,
                "employee@helpdesk.example",
                false
        );

        assertEquals(id, response.id());
    }

    @Test
    void employeeCannotReadAnotherEmployeesTicket() {
        assertThrows(
                TicketNotFound.class,
                () -> service.findAuthorizedTicket(
                        id,
                        "another@helpdesk.example",
                        false
                )
        );
    }

    @Test
    void adminCanReadAnyTicket() {
        var response = service.findAuthorizedTicket(
                id,
                "admin@helpdesk.example",
                true
        );

        assertEquals(id, response.id());
    }

    @Test
    void missingTicketReturnsNotFound() {
        UUID missingId = UUID.randomUUID();

        when(repository.findById(missingId))
                .thenReturn(Optional.empty());

        assertThrows(
                TicketNotFound.class,
                () -> service.findAuthorizedTicket(
                        missingId,
                        "employee@helpdesk.example",
                        false
                )
        );
    }
}
