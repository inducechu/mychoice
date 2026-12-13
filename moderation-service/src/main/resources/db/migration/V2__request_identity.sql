-- Existing V1 rows have no original event metadata.
ALTER TABLE moderation_requests
    ADD COLUMN event_id UUID UNIQUE,
    ADD COLUMN event_hash BYTEA,
    ADD CONSTRAINT event_identity_check CHECK (
        (event_id IS NULL) = (event_hash IS NULL)
        AND (event_hash IS NULL OR octet_length(event_hash) = 32)
    );
CREATE INDEX idx_moderation_queue ON moderation_requests (status, created_at, id);
