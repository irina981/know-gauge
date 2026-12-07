-- KG-73: a tenant admin (or, for a personal workspace, an application admin) takes a user's access away for a while
-- and gives it back. A deactivated user keeps their row, roles and content; their requests are refused and their
-- sign-in is disabled at the identity provider. Who changed the status last, and when, is in updated_by / updated_at.
ALTER TABLE users
    ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    ADD CONSTRAINT chk_users_status CHECK (status IN ('ACTIVE', 'DEACTIVATED'));
