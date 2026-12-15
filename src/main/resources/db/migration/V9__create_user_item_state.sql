CREATE TABLE user_item_state (
                                 user_id        bigint NOT NULL REFERENCES users (id) ON DELETE CASCADE,
                                 item_id        bigint NOT NULL REFERENCES item (id) ON DELETE CASCADE,
                                 starred_at     timestamptz,
                                 last_opened_at timestamptz,

                                 PRIMARY KEY (user_id, item_id)
);

CREATE INDEX idx_user_item_state_starred ON user_item_state (user_id, starred_at);     -- "Starred" page
CREATE INDEX idx_user_item_state_recent  ON user_item_state (user_id, last_opened_at); -- "Recent" page
CREATE INDEX idx_user_item_state_item    ON user_item_state (item_id);