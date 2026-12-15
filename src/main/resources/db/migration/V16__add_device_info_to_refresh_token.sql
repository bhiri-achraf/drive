-- "My devices" page: which browser, from where, last used when
ALTER TABLE refresh_token
    ADD COLUMN user_agent varchar(500),
    ADD COLUMN ip         varchar(45),   -- longest form of an IPv6 address
    ADD COLUMN updated_at timestamptz;   -- changes at every refresh = "last used"
