CREATE TABLE stored_object (
                               id              bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                               storage_key     varchar(500) NOT NULL UNIQUE,
                               checksum_sha256 varchar(64)  NOT NULL UNIQUE CHECK (length(checksum_sha256) = 64),
                               mime_type       varchar(150) NOT NULL,
                               size_bytes      bigint       NOT NULL CHECK (size_bytes >= 0),
                               created_at      timestamptz  NOT NULL DEFAULT now()
);