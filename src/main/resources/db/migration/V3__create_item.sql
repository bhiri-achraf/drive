CREATE TABLE item (
                      id                 bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                      parent_id          bigint REFERENCES item (id) ON DELETE CASCADE,
                      owner_id           bigint       NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
                      created_by         bigint       NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
                      type               varchar(10)  NOT NULL CHECK (type IN ('FOLDER', 'FILE')),
                      name               varchar(255) NOT NULL CHECK (length(trim(name)) > 0),
                      current_version_id bigint,      -- foreign key added once file_version exists
                      trashed_at         timestamptz,
                      trashed_by         bigint REFERENCES users (id) ON DELETE SET NULL,
                      lock_version       int          NOT NULL DEFAULT 0,
                      created_at         timestamptz  NOT NULL DEFAULT now(),
                      updated_at         timestamptz,

                      CONSTRAINT chk_item_folder_has_no_version CHECK (type = 'FILE' OR current_version_id IS NULL),
                      CONSTRAINT chk_item_not_own_parent        CHECK (parent_id <> id)
);

-- paginated content of a folder
CREATE INDEX idx_item_listing     ON item (parent_id, type, name, id);
CREATE INDEX idx_item_owner_trash ON item (owner_id, trashed_at);

-- no two items with the same name in one folder (trash excluded, case ignored)
CREATE UNIQUE INDEX uq_item_name_in_folder ON item (parent_id, lower(name))
    WHERE trashed_at IS NULL AND parent_id IS NOT NULL;

-- same rule at the root of each user's drive
CREATE UNIQUE INDEX uq_item_name_in_root ON item (owner_id, lower(name))
    WHERE trashed_at IS NULL AND parent_id IS NULL;