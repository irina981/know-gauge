-- A soft deleted user or tenant (KG-80, ADR021) is marked by an explicit flag instead of deleted_at. The app filters on
-- it (@SQLRestriction("deleted = false") on the entities, native SQL adds it itself). When and by whom is kept in
-- updated_at / updated_by, which the deletion sets: a deleted row is never changed again.
ALTER TABLE tenants
    ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE;

UPDATE tenants
SET deleted = TRUE, updated_at = deleted_at, updated_by = deleted_by
WHERE deleted_at IS NOT NULL;

ALTER TABLE tenants
    DROP COLUMN deleted_at,
    DROP COLUMN deleted_by;

ALTER TABLE users
    ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE;

UPDATE users
SET deleted = TRUE, updated_at = deleted_at, updated_by = deleted_by
WHERE deleted_at IS NOT NULL;

ALTER TABLE users
    DROP COLUMN deleted_at,
    DROP COLUMN deleted_by;
