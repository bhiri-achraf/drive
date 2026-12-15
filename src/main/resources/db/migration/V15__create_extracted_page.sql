CREATE TABLE extracted_page (
                                id                bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                extraction_job_id bigint       NOT NULL REFERENCES extraction_job (id) ON DELETE CASCADE,
                                page_number       int          NOT NULL CHECK (page_number > 0),
                                content           text         NOT NULL,
                                confidence        numeric(5,2) CHECK (confidence BETWEEN 0 AND 100),

                                CONSTRAINT uq_extracted_page_number UNIQUE (extraction_job_id, page_number)
);

-- full-text search inside documents
CREATE INDEX idx_extracted_page_search ON extracted_page USING gin (to_tsvector('simple', content));