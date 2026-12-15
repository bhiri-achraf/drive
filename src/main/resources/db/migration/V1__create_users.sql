CREATE TABLE users (
                       id                  bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                       email               varchar(255) NOT NULL UNIQUE CHECK (email = lower(email)),
                       password_hash       varchar(255) NOT NULL,
                       full_name           varchar(150) NOT NULL,
                       avatar_url          varchar(500),
                       role                varchar(20)  NOT NULL DEFAULT 'USER' CHECK (role IN ('USER', 'ADMIN')),
                       active              boolean      NOT NULL DEFAULT true,
                       email_verified_at   timestamptz,
                       storage_quota_bytes bigint       NOT NULL DEFAULT 5368709120 CHECK (storage_quota_bytes >= 0),
                       storage_used_bytes  bigint       NOT NULL DEFAULT 0 CHECK (storage_used_bytes >= 0),
                       created_at          timestamptz  NOT NULL DEFAULT now(),
                       updated_at          timestamptz
);