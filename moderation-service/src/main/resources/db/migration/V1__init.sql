-- id is the request_id of one moderation attempt, not the Kafka event_id.
CREATE TABLE moderation_requests (
    id                   UUID          PRIMARY KEY,
    source_service       VARCHAR(48)   NOT NULL,
    content_type         VARCHAR(16)   NOT NULL,
    content_id           UUID          NOT NULL,
    task_kind            VARCHAR(32)   NOT NULL,
    previous_request_id  UUID,
    body                 TEXT          NOT NULL,
    context              TEXT,
    status               VARCHAR(16)   NOT NULL DEFAULT 'PENDING',
    category_id          BIGINT,
    reason_code          VARCHAR(32),
    comment              VARCHAR(1000),
    moderator_id         UUID,
    created_at           TIMESTAMPTZ   NOT NULL DEFAULT now(),
    decided_at           TIMESTAMPTZ,

    CONSTRAINT moderation_requests_source_check CHECK (
        source_service = 'questions-service' AND content_type IN ('QUESTION', 'ANSWER')
    ),
    CONSTRAINT moderation_requests_body_check CHECK (
        char_length(body) BETWEEN 10 AND CASE WHEN content_type = 'QUESTION' THEN 1000 ELSE 3000 END
        AND body !~ '^[[:space:]]|[[:space:]]$'
    ),
    CONSTRAINT moderation_requests_context_check CHECK (
        (content_type = 'ANSWER') = (context IS NOT NULL)
        AND (context IS NULL OR (
            char_length(context) BETWEEN 10 AND 1000 AND context !~ '^[[:space:]]|[[:space:]]$'
        ))
    ),
    CONSTRAINT moderation_requests_task_check CHECK (
        (task_kind = 'REVIEW' AND previous_request_id IS NULL)
        OR (task_kind = 'CATEGORY_RESELECT' AND previous_request_id IS NOT NULL
            AND previous_request_id <> id AND content_type = 'QUESTION' AND status <> 'REJECTED')
    ),

    -- A follow-up must refer to the same material owned by the same service.
    CONSTRAINT moderation_requests_identity UNIQUE (id, source_service, content_type, content_id),
    CONSTRAINT moderation_requests_previous_fk
        FOREIGN KEY (previous_request_id, source_service, content_type, content_id)
        REFERENCES moderation_requests (id, source_service, content_type, content_id) ON DELETE RESTRICT,

    CONSTRAINT moderation_requests_status_check CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    CONSTRAINT moderation_requests_decision_check CHECK (
        (status = 'PENDING' AND moderator_id IS NULL AND decided_at IS NULL)
        OR (status IN ('APPROVED', 'REJECTED') AND moderator_id IS NOT NULL
            AND decided_at IS NOT NULL AND decided_at >= created_at)
    ),
    CONSTRAINT moderation_requests_category_check CHECK (
        (status = 'APPROVED' AND content_type = 'QUESTION') = (category_id IS NOT NULL)
        AND (category_id IS NULL OR category_id > 0)
    ),
    CONSTRAINT moderation_requests_rejection_check CHECK (
        (status = 'REJECTED') = (reason_code IS NOT NULL)
        AND (comment IS NULL OR status = 'REJECTED')
    ),
    CONSTRAINT moderation_requests_reason_check CHECK (reason_code IN (
        'SPAM', 'OFFENSIVE_CONTENT', 'PERSONAL_DATA', 'INAPPROPRIATE_CONTENT', 'OFF_TOPIC', 'OTHER'
    ))
);

CREATE UNIQUE INDEX uq_moderation_requests_review
    ON moderation_requests (source_service, content_type, content_id) WHERE task_kind = 'REVIEW';

CREATE UNIQUE INDEX uq_moderation_requests_follow_up
    ON moderation_requests (previous_request_id) WHERE previous_request_id IS NOT NULL;

CREATE INDEX idx_moderation_requests_pending
    ON moderation_requests (created_at, id) WHERE status = 'PENDING';

-- Local copy of common/outbox/schema/outbox_events.sql for this database.
CREATE TABLE outbox_events (
   id             UUID         PRIMARY KEY,
   aggregate_type VARCHAR(64)  NOT NULL,
   aggregate_id   UUID         NOT NULL,
   event_type     VARCHAR(128) NOT NULL,
   topic          VARCHAR(255) NOT NULL,
   payload        BYTEA        NOT NULL,
   status         VARCHAR(16)  NOT NULL DEFAULT 'NEW',
   attempts       INT          NOT NULL DEFAULT 0,
   last_error     TEXT,
   created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
   published_at   TIMESTAMPTZ,
   CONSTRAINT outbox_events_status_check CHECK (status IN ('NEW', 'PUBLISHED', 'FAILED'))
);

-- частичный индекс: публикатор ищет только неотправленные события
CREATE INDEX idx_outbox_events_new ON outbox_events (created_at) WHERE status = 'NEW';
