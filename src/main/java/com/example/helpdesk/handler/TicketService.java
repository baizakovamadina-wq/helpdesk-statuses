package com.example.helpdesk.handler;

import com.example.helpdesk.domain.DuplicateTicket;
import com.example.helpdesk.domain.Rule;
import com.example.helpdesk.domain.TicketStatus;
import com.example.helpdesk.domain.TicketNotFound;
import com.example.helpdesk.domain.TicketNotifier;
import com.example.helpdesk.domain.DownstreamUnavailable;
import com.example.helpdesk.domain.DownstreamRejected;

import com.example.helpdesk.persistence.TicketEntity;
import com.example.helpdesk.persistence.TicketJpa;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.UUID;

@Service
public class TicketService {

    private static final Logger log =
            LoggerFactory.getLogger(TicketService.class);

    private final Rule rule;
    private final TicketJpa tickets;
    private final TicketNotifier notifier;

    public TicketService(
            Rule rule,
            TicketJpa tickets,
            TicketNotifier notifier
    ) {
        this.rule = rule;
        this.tickets = tickets;
        this.notifier = notifier;
    }

    public TicketStatus move(
            TicketStatus from,
            TicketStatus to
    ) {
        rule.check(from, to);
        return to;
    }

    @Transactional
    public void register(
            UUID id,
            String businessKey,
            String title
    ) {
        try {
            tickets.insert(
                    createTicket(id, businessKey, title)
            );

            tickets.flush();

        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateTicket(businessKey);
        }
    }

    @Transactional(readOnly = true)
    public TicketResponse findById(UUID id) {

        TicketEntity ticket = tickets.findById(id)
                .orElseThrow(() -> new TicketNotFound(id));

        return toResponse(ticket);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public TicketResponse start(UUID id, String actor) {

        TicketEntity ticket = tickets.findByIdForUpdate(id)
                .orElseThrow(() -> new TicketNotFound(id));

        TicketStatus currentStatus =
                TicketStatus.valueOf(ticket.getStatus());

        // Repeated request: do not notify again.
        if (currentStatus == TicketStatus.IN_PROGRESS) {
            return toResponse(ticket);
        }

        TicketStatus newStatus = move(
                currentStatus,
                TicketStatus.IN_PROGRESS
        );

        ticket.setStatus(newStatus.name());
        ticket.setStartedAt(java.time.OffsetDateTime.now());

        tickets.flush();

        log.info(
                "Ticket {} changed from {} to {}",
                id,
                currentStatus,
                newStatus
        );

        notifyAfterCommit(ticket.getBusinessKey());

        return toResponse(ticket);
    }

    private void notifyAfterCommit(String businessKey) {

        TransactionSynchronizationManager
                .registerSynchronization(
                        new TransactionSynchronization() {

                            @Override
                            public void afterCommit() {

                                try {
                                    notifier.notifyCreated(businessKey);

                                } catch (DownstreamUnavailable ex) {

                                    log.info(
                                            "correlationId={} downstream unavailable",
                                            MDC.get("correlationId")
                                    );

                                } catch (DownstreamRejected ex) {

                                    log.info(
                                            "correlationId={} downstream rejected",
                                            MDC.get("correlationId")
                                    );
                                }
                            }
                        }
                );
    }

    @Transactional
    public void insertTwice(String businessKey) {

        try {
            tickets.insert(
                    createTicket(
                            UUID.randomUUID(),
                            businessKey,
                            "First ticket"
                    )
            );

            tickets.insert(
                    createTicket(
                            UUID.randomUUID(),
                            businessKey,
                            "Second ticket"
                    )
            );

            tickets.flush();

        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateTicket(businessKey);
        }
    }

    private TicketResponse toResponse(TicketEntity ticket) {
        return new TicketResponse(
                ticket.getId(),
                ticket.getBusinessKey(),
                ticket.getStatus(),
                ticket.getTitle(),
                ticket.getEmployeeEmail(),
                ticket.getCategory(),
                ticket.getRequestType(),
                ticket.getDescription(),
                ticket.getPriority(),
                ticket.getCreatedAt()
        );
    }

    private TicketEntity createTicket(
            UUID id,
            String businessKey,
            String title
    ) {

        TicketEntity ticket = new TicketEntity();

        ticket.setId(id);
        ticket.setBusinessKey(businessKey);
        ticket.setStatus(TicketStatus.OPEN.name());
        ticket.setTitle(title);

        return ticket;
    }
    @Transactional
    public TicketResponse register(UUID id, CreateTicketRequest request, String employeeEmail) {
        try {
            TicketEntity ticket = createTicket(
                    id, request.businessKey(), request.title());

            ticket.setEmployeeEmail(employeeEmail);
            ticket.setCategory(request.category());
            ticket.setRequestType(request.requestType());
            ticket.setDescription(request.description());
            ticket.setPriority(request.priority() == null
                    ? "MEDIUM" : request.priority().name());

            tickets.insert(ticket);
            tickets.flush();

            return toResponse(ticket);
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateTicket(request.businessKey());
        }
    }


    @Transactional(readOnly = true)
    public java.util.List<TicketResponse> findMyTickets(String email) {
        return tickets.findByEmployeeEmail(email)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public java.util.List<TicketResponse> findAllTickets() {
        return tickets.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public TicketResponse resolve(UUID id) {

        TicketEntity ticket = tickets.findByIdForUpdate(id)
                .orElseThrow(() -> new TicketNotFound(id));

        TicketStatus current = TicketStatus.valueOf(ticket.getStatus());

        if (current == TicketStatus.RESOLVED) {
            return toResponse(ticket);
        }

        TicketStatus next = move(current, TicketStatus.RESOLVED);

        ticket.setStatus(next.name());
        ticket.setResolvedAt(java.time.OffsetDateTime.now());
        tickets.flush();

        return toResponse(ticket);
    }

    @Transactional(readOnly = true)
    public TicketResponse findAuthorizedTicket(
            UUID id,
            String email,
            boolean admin
    ) {
        TicketEntity ticket = tickets.findById(id)
                .orElseThrow(() -> new TicketNotFound(id));

        if (!admin && !email.equals(ticket.getEmployeeEmail())) {
            throw new TicketNotFound(id);
        }

        return toResponse(ticket);
    }
}