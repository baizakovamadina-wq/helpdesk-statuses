CREATE TABLE notification (
    id UUID PRIMARY KEY,
    business_key TEXT NOT NULL,
    event_type TEXT NOT NULL,
    status TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (business_key, event_type)
);
