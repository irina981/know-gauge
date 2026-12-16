-- Who pays for an AI call is not always whose content it processed (KG-91, ADR022): processing a library document is
-- paid by the workspace of the user who did it. tenant_id is the tenant that pays, never a library; NULL when nobody
-- does (a platform cost, e.g. the sample documents). content_tenant_id is the tenant of the processed document; NULL
-- for calls without one.
ALTER TABLE token_usage
    ALTER COLUMN tenant_id DROP NOT NULL,
    ADD COLUMN content_tenant_id BIGINT NULL;

UPDATE token_usage
SET content_tenant_id = tenant_id
WHERE document_id IS NOT NULL;

-- What the libraries were charged so far: to the workspace of the user, else to nobody.
UPDATE token_usage tu
SET tenant_id = (SELECT u.tenant_id
                 FROM users u
                 JOIN tenants ut ON ut.id = u.tenant_id
                 WHERE u.id = tu.user_id AND u.deleted = FALSE AND ut.type <> 'LIBRARY')
FROM tenants t
WHERE t.id = tu.tenant_id AND t.type = 'LIBRARY';
