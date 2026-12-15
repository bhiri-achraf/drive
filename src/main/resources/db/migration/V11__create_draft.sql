CREATE TABLE draft (
                       id                   bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                       item_id              bigint      NOT NULL REFERENCES item (id) ON DELETE CASCADE,
                       started_by           bigint      NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
                       base_version_id      bigint      REFERENCES file_version (id) ON DELETE SET NULL,
                       stored_object_id     bigint      REFERENCES stored_object (id) ON DELETE RESTRICT,
                       content              text,
                       status               varchar(20) NOT NULL DEFAULT 'OPEN'
                           CHECK (status IN ('OPEN', 'PUBLISHED', 'DISCARDED')),
                       published_version_id bigint      UNIQUE REFERENCES file_version (id) ON DELETE SET NULL,
                       lock_version         int         NOT NULL DEFAULT 0,
                       created_at           timestamptz NOT NULL DEFAULT now(),
                       updated_at           timestamptz,

    -- a draft is either an uploaded file or a text, never both
                       CONSTRAINT chk_draft_one_content CHECK (stored_object_id IS NULL OR content IS NULL)
);

CREATE INDEX idx_draft_item          ON draft (item_id, status, updated_at);
CREATE INDEX idx_draft_started_by    ON draft (started_by, status, updated_at);
CREATE INDEX idx_draft_stored_object ON draft (stored_object_id);

-- only one OPEN draft per file: everyone works in the same one
CREATE UNIQUE INDEX uq_draft_open_per_item ON draft (item_id) WHERE status = 'OPEN';