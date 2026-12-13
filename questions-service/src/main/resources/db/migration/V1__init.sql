CREATE TABLE question_categories (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code        VARCHAR(64)  NOT NULL UNIQUE,
    name        VARCHAR(255) NOT NULL,
    is_active   BOOLEAN      NOT NULL DEFAULT TRUE,
    sort_order  INTEGER      NOT NULL,
    CONSTRAINT question_categories_code_check CHECK (btrim(code) <> ''),
    CONSTRAINT question_categories_name_check CHECK (btrim(name) <> '')
);

CREATE TABLE questions (
    id                      UUID          PRIMARY KEY,
    author_id               UUID          NOT NULL,
    university_id           BIGINT        NOT NULL CHECK (university_id > 0),
    faculty_id              BIGINT        NOT NULL CHECK (faculty_id > 0),
    body                    TEXT          NOT NULL,
    status                  VARCHAR(16)   NOT NULL DEFAULT 'PENDING',
    category_id             BIGINT        REFERENCES question_categories(id) ON DELETE RESTRICT,
    moderation_request_id   UUID          NOT NULL UNIQUE,
    rejection_reason        VARCHAR(32),
    rejection_comment       VARCHAR(1000),
    created_at              TIMESTAMPTZ   NOT NULL DEFAULT now(),
    closed_at               TIMESTAMPTZ,

    CONSTRAINT questions_body_check CHECK (
        char_length(body) BETWEEN 10 AND 1000 AND body !~ '^[[:space:]]|[[:space:]]$'
    ),
    CONSTRAINT questions_status_check CHECK (status IN ('PENDING', 'OPEN', 'REJECTED', 'CLOSED')),
    CONSTRAINT questions_category_check CHECK ((status IN ('OPEN', 'CLOSED')) = (category_id IS NOT NULL)),
    CONSTRAINT questions_closure_check CHECK (
        (status = 'CLOSED') = (closed_at IS NOT NULL) AND (closed_at IS NULL OR closed_at >= created_at)
    ),
    CONSTRAINT questions_rejection_check CHECK (
        (status = 'REJECTED') = (rejection_reason IS NOT NULL)
        AND (rejection_comment IS NULL OR status = 'REJECTED')
    ),
    CONSTRAINT questions_reason_check CHECK (rejection_reason IN (
        'SPAM', 'OFFENSIVE_CONTENT', 'PERSONAL_DATA', 'INAPPROPRIATE_CONTENT', 'OFF_TOPIC', 'OTHER'
    ))
);

CREATE INDEX idx_questions_faculty_feed
    ON questions (university_id, faculty_id, created_at DESC, id DESC) WHERE status = 'OPEN';
CREATE INDEX idx_questions_author ON questions (author_id, created_at DESC, id DESC);
CREATE INDEX idx_questions_category ON questions (category_id);

CREATE TABLE answers (
    id                      UUID          PRIMARY KEY,
    question_id             UUID          NOT NULL REFERENCES questions(id) ON DELETE RESTRICT,
    author_id               UUID          NOT NULL,
    author_role             VARCHAR(16)   NOT NULL,
    direction_name          VARCHAR(255),
    course                  INTEGER,
    body                    TEXT          NOT NULL,
    status                  VARCHAR(16)   NOT NULL DEFAULT 'PENDING',
    moderation_request_id   UUID          NOT NULL UNIQUE,
    rejection_reason        VARCHAR(32),
    rejection_comment       VARCHAR(1000),
    created_at              TIMESTAMPTZ   NOT NULL DEFAULT now(),

    CONSTRAINT answers_one_per_author UNIQUE (question_id, author_id),
    CONSTRAINT answers_role_check CHECK (author_role IN ('STUDENT', 'TEACHER')),
    CONSTRAINT answers_signature_check CHECK (
        (author_role = 'STUDENT' OR (direction_name IS NULL AND course IS NULL))
        AND (course IS NULL OR course > 0)
        AND (direction_name IS NULL OR btrim(direction_name) <> '')
    ),
    CONSTRAINT answers_body_check CHECK (
        char_length(body) BETWEEN 10 AND 3000 AND body !~ '^[[:space:]]|[[:space:]]$'
    ),
    CONSTRAINT answers_status_check CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    CONSTRAINT answers_rejection_check CHECK (
        (status = 'REJECTED') = (rejection_reason IS NOT NULL)
        AND (rejection_comment IS NULL OR status = 'REJECTED')
    ),
    CONSTRAINT answers_reason_check CHECK (rejection_reason IN (
        'SPAM', 'OFFENSIVE_CONTENT', 'PERSONAL_DATA', 'INAPPROPRIATE_CONTENT', 'OFF_TOPIC', 'OTHER'
    ))
);

CREATE INDEX idx_answers_author ON answers (author_id, created_at DESC, id DESC);
CREATE INDEX idx_answers_approved ON answers (question_id, created_at, id) WHERE status = 'APPROVED';

-- local_day is calculated from question creation time in Europe/Moscow.
CREATE TABLE question_daily_usage (
    author_id   UUID     NOT NULL,
    local_day   DATE     NOT NULL,
    used_count  SMALLINT NOT NULL CHECK (used_count BETWEEN 1 AND 5),
    PRIMARY KEY (author_id, local_day)
);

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
