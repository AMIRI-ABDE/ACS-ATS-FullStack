ALTER TABLE recruitment_requests ADD COLUMN published BOOLEAN NOT NULL DEFAULT FALSE;
CREATE INDEX idx_rr_published ON recruitment_requests(published);
