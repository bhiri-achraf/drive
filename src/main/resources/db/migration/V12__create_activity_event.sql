CREATE TABLE activity_event (
                                id         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                actor_id   bigint       REFERENCES users (id) ON DELETE SET NULL,
                                item_id    bigint       REFERENCES item (id) ON DELETE SET NULL,
                                item_name  varchar(255) NOT NULL,
                                type       varchar(40)  NOT NULL CHECK (type IN (
                                                                                 'ITEM_CREATED', 'ITEM_RENAMED', 'ITEM_MOVED', 'ITEM_TRASHED', 'ITEM_RESTORED', 'ITEM_DELETED',
                                                                                 'VERSION_ADDED',
                                                                                 'DRAFT_STARTED', 'DRAFT_PUBLISHED', 'DRAFT_DISCARDED',
                                                                                 'ACCESS_GRANTED', 'ACCESS_CHANGED', 'ACCESS_REVOKED',
                                                                                 'LINK_CREATED', 'LINK_REVOKED',
                                                                                 'COMMENT_ADDED', 'COMMENT_RESOLVED',
                                                                                 'TEXT_EXTRACTED',
                                                                                 'INVITATION_SENT', 'INVITATION_ACCEPTED', 'INVITATION_DECLINED')),
                                details    jsonb,
                                created_at timestamptz  NOT NULL DEFAULT now()
);

-- newest first, paginated by cursor (WHERE id < :lastId ORDER BY id DESC)
CREATE INDEX idx_activity_event_item  ON activity_event (item_id, id);
CREATE INDEX idx_activity_event_actor ON activity_event (actor_id, id);