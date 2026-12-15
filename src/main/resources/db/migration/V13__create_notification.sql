CREATE TABLE notification (
                              id                bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                              recipient_id      bigint      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
                              activity_event_id bigint      NOT NULL REFERENCES activity_event (id) ON DELETE CASCADE,
                              invitation_id     bigint      REFERENCES invitation (id) ON DELETE CASCADE,
                              read_at           timestamptz,
                              created_at        timestamptz NOT NULL DEFAULT now(),

    -- never notify the same person twice about the same event
                              CONSTRAINT uq_notification_recipient_event UNIQUE (recipient_id, activity_event_id)
);

CREATE INDEX idx_notification_unread     ON notification (recipient_id, read_at, id);  -- "my unread notifications"
CREATE INDEX idx_notification_event      ON notification (activity_event_id);
CREATE INDEX idx_notification_invitation ON notification (invitation_id);