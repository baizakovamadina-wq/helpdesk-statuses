CREATE TABLE ticket (
    id UUID PRIMARY KEY,
    business_key TEXT NOT NULL UNIQUE,
    status TEXT NOT NULL
        CHECK (status IN ('OPEN', 'IN_PROGRESS', 'RESOLVED')),
    title TEXT NOT NULL,
    category TEXT,
    priority TEXT NOT NULL DEFAULT 'MEDIUM',
    created_at TIMESTAMPTZ NOT NULL,
    started_at TIMESTAMPTZ,
    resolved_at TIMESTAMPTZ
);

CREATE INDEX idx_analytics_created_at
    ON ticket(created_at);

CREATE INDEX idx_analytics_resolved_at
    ON ticket(resolved_at);

CREATE INDEX idx_analytics_status
    ON ticket(status);
