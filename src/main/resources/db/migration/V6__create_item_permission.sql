CREATE TABLE item_permission (
                                 id         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                 item_id    bigint      NOT NULL REFERENCES item (id) ON DELETE CASCADE,
                                 user_id    bigint      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
                                 role       varchar(20) NOT NULL CHECK (role IN ('VIEWER', 'COMMENTER', 'EDITOR')),
                                 granted_by bigint      NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
                                 expires_at timestamptz,
                                 created_at timestamptz NOT NULL DEFAULT now(),
                                 updated_at timestamptz,

                                 CONSTRAINT uq_item_permission_item_user UNIQUE (item_id, user_id)
);

-- "Shared with me" page
CREATE INDEX idx_item_permission_user ON item_permission (user_id, created_at);