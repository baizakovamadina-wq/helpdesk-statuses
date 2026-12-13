ALTER TABLE ticket
    ADD COLUMN started_at TIMESTAMPTZ,
    ADD COLUMN resolved_at TIMESTAMPTZ;

CREATE INDEX idx_ticket_created_at
    ON ticket(created_at);

CREATE INDEX idx_ticket_resolved_at
    ON ticket(resolved_at);

CREATE INDEX idx_ticket_status
    ON ticket(status);
