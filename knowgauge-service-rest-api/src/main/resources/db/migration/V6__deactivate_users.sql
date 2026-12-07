-- KG-73: a tenant admin (or, for a personal workspace, an application admin) takes a user's access away for a while
-- and gives it back. A deactivated user keeps their row, roles and content; their requests are refused and their
-- sign-in is disabled at the identity provider. NULL deactivated_at means active.
ALTER TABLE users
    ADD COLUMN deactivated_at TIMESTAMP NULL,
    -- the user who deactivated them
    ADD COLUMN deactivated_by BIGINT NULL;
