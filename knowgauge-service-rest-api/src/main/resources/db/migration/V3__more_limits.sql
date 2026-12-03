-- Two more workspace limits (ADR014): questions per test and pages per document. 0 means no limit.
INSERT INTO setting_configs (setting_key, setting_type) VALUES
    ('kg.settings.tenant.questions-per-test', 'LIMIT'),
    ('kg.settings.tenant.pages-per-document', 'LIMIT');

INSERT INTO setting_config_owners (setting_key, setting_owner) VALUES
    ('kg.settings.tenant.questions-per-test', 'SYSTEM'),
    ('kg.settings.tenant.questions-per-test', 'TENANT'),
    ('kg.settings.tenant.pages-per-document', 'SYSTEM'),
    ('kg.settings.tenant.pages-per-document', 'TENANT');

-- Like the other workspace limits: libraries and application admins' own workspaces have none, so they get their own 0.
INSERT INTO settings (setting_owner, owner_id, setting_key, setting_value)
SELECT DISTINCT 'TENANT', t.id, k.setting_key, '0'
FROM tenants t
CROSS JOIN (VALUES ('kg.settings.tenant.questions-per-test'), ('kg.settings.tenant.pages-per-document')) AS k(setting_key)
WHERE t.type = 'LIBRARY'
   OR t.id IN (SELECT u.tenant_id FROM users u JOIN user_roles r ON r.user_id = u.id AND r.role_code = 'ADMIN')
ON CONFLICT ON CONSTRAINT uq_settings_key DO NOTHING;
