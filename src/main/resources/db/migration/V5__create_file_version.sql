CREATE TABLE file_version (
                              id               bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                              item_id          bigint       NOT NULL REFERENCES item (id) ON DELETE CASCADE,
                              stored_object_id bigint       NOT NULL REFERENCES stored_object (id) ON DELETE RESTRICT,
                              version_number   int          NOT NULL CHECK (version_number > 0),
                              change_note      varchar(500),
                              created_by       bigint       NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
                              created_at       timestamptz  NOT NULL DEFAULT now(),

                              CONSTRAINT uq_file_version_number UNIQUE (item_id, version_number)
);

CREATE INDEX idx_file_version_stored_object ON file_version (stored_object_id);

-- file_version exists now: item.current_version_id can finally get its foreign key
ALTER TABLE item
    ADD CONSTRAINT fk_item_current_version
        FOREIGN KEY (current_version_id) REFERENCES file_version (id) ON DELETE SET NULL,
    ADD CONSTRAINT uq_item_current_version UNIQUE (current_version_id);