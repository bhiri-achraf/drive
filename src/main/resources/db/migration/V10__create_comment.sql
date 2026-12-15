CREATE TABLE comment (
                         id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                         item_id     bigint      NOT NULL REFERENCES item (id) ON DELETE CASCADE,
                         parent_id   bigint      REFERENCES comment (id) ON DELETE CASCADE,
                         author_id   bigint      NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
                         body        text        NOT NULL CHECK (length(trim(body)) > 0),
                         resolved_at timestamptz,
                         resolved_by bigint      REFERENCES users (id) ON DELETE SET NULL,
                         created_at  timestamptz NOT NULL DEFAULT now(),
                         updated_at  timestamptz,

                         CONSTRAINT chk_comment_not_own_parent CHECK (parent_id <> id)
);

CREATE INDEX idx_comment_item   ON comment (item_id, created_at, id);  -- paginated comments of a file
CREATE INDEX idx_comment_parent ON comment (parent_id);                -- replies of a comment