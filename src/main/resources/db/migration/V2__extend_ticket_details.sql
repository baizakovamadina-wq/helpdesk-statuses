ALTER TABLE ticket
    ADD COLUMN employee_email TEXT,
    ADD COLUMN category TEXT,
    ADD COLUMN request_type TEXT,
    ADD COLUMN description TEXT,
    ADD COLUMN priority TEXT NOT NULL DEFAULT 'MEDIUM';

ALTER TABLE ticket
    ADD CONSTRAINT ticket_priority_known
    CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL'));
