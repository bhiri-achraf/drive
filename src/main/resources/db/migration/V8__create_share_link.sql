CREATE TABLE share_link (
                            id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                            item_id       bigint       NOT NULL REFERENCES item (id) ON DELETE CASCADE,
                            token_hash    varchar(64)  NOT NULL UNIQUE,
                            role          varchar(20)  NOT NULL DEFAULT 'VIEWER' CHECK (role IN ('VIEWER', 'COMMENTER', 'EDITOR')),
                            password_hash varchar(255),
                            expires_at    timestamptz,
                            revoked_at    timestamptz,
                            created_by    bigint       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
                            created_at    timestamptz  NOT NULL DEFAULT now()
);

CREATE INDEX idx_share_link_item ON share_link (item_id);