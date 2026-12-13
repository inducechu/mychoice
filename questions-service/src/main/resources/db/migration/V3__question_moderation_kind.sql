-- An approval awaiting a replacement category cannot later be rejected as a new review.
ALTER TABLE questions
    ADD COLUMN moderation_kind VARCHAR(32) NOT NULL DEFAULT 'REVIEW',
    ADD CONSTRAINT questions_moderation_kind_check CHECK (
        moderation_kind = 'REVIEW' OR
        (moderation_kind = 'CATEGORY_RESELECT' AND status <> 'REJECTED')
    );
