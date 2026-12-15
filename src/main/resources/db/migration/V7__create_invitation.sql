CREATE TABLE invitation (
                            id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                            item_id     bigint       NOT NULL REFERENCES item (id) ON DELETE CASCADE,
                            email       varchar(255) NOT NULL CHECK (email = lower(email)),
                            invitee_id  bigint REFERENCES users (id) ON DELETE CASCADE,
                            role        varchar(20)  NOT NULL CHECK (role IN ('VIEWER', 'COMMENTER', 'EDITOR')),
                            token_hash  varchar(64)  NOT NULL UNIQUE,
                            status      varchar(20)  NOT NULL DEFAULT 'PENDING'
                                CHECK (status IN ('PENDING', 'ACCEPTED', 'DECLINED', 'REVOKED')),
                            invited_by  bigint       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
                            expires_at  timestamptz  NOT NULL,
                            created_at  timestamptz  NOT NULL DEFAULT now()
);

CREATE INDEX idx_invitation_email   ON invitation (email);
CREATE INDEX idx_invitation_invitee ON invitation (invitee_id, status);  -- "My invitations" page

-- only one waiting invitation per person per item
CREATE UNIQUE INDEX uq_invitation_pending ON invitation (item_id, email) WHERE status = 'PENDING';