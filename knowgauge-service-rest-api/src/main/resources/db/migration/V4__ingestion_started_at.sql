-- When a document's ingestion started (ADR020): recovery fails documents that stay INGESTING too long. NULL for documents
-- never ingested or claimed before this column; recovery treats NULL as too long.
ALTER TABLE documents ADD COLUMN ingestion_started_at TIMESTAMP NULL;

-- Recovery looks for open work across all tenants.
CREATE INDEX idx_documents_ingesting ON documents (ingestion_started_at) WHERE status = 'INGESTING';
CREATE INDEX idx_tests_created ON tests (generation_started_at) WHERE status = 'CREATED';
