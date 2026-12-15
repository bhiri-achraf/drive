CREATE TABLE extraction_job (
                                id               bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                stored_object_id bigint      NOT NULL REFERENCES stored_object (id) ON DELETE CASCADE,
                                requested_by     bigint      REFERENCES users (id) ON DELETE SET NULL,
                                engine           varchar(20) NOT NULL
                                    CHECK (engine IN ('PDFBOX', 'TESSERACT', 'GOOGLE_VISION', 'AWS_TEXTRACT')),
                                language         varchar(20),
                                status           varchar(20) NOT NULL DEFAULT 'PENDING'
                                    CHECK (status IN ('PENDING', 'RUNNING', 'SUCCEEDED', 'FAILED')),
                                attempts         int         NOT NULL DEFAULT 0 CHECK (attempts >= 0),
                                page_count       int         CHECK (page_count >= 0),
                                error_message    text,
                                started_at       timestamptz,
                                finished_at      timestamptz,
                                created_at       timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX idx_extraction_job_queue         ON extraction_job (status, created_at);  -- worker takes the oldest PENDING
CREATE INDEX idx_extraction_job_stored_object ON extraction_job (stored_object_id, created_at);