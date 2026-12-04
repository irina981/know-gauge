-- KG-80: deleting a workspace keeps its users and tenant rows, marked deleted, so the ids other rows name keep
-- resolving and its token usage stays in the cost totals. Everything else of the workspace is still deleted (ADR021).
-- The app leaves deleted rows out of every query (@SQLRestriction on the entities).
ALTER TABLE tenants
    ADD COLUMN deleted_at TIMESTAMP NULL,
    -- the user who deleted it; NULL for work no person started
    ADD COLUMN deleted_by BIGINT NULL;

ALTER TABLE users
    ADD COLUMN deleted_at TIMESTAMP NULL,
    ADD COLUMN deleted_by BIGINT NULL;
