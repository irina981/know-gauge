-- Local profile only. An organization workspace with one user per role (ADR016, ADR017) and a personal one, each with a
-- few topics, so roles and per-user usage can be tried without inviting anyone. The documents come from DevDocumentSeeder. The users sign in
-- through Keycloak: external_id is the id they get in local-development/keycloak/knowgauge-users-0.json.
--
-- Ids from 900000 up are the seed's own, far above the generated ones, which go on below them.
INSERT INTO tenants (id, type, name, owner_user_id)
VALUES (900001, 'ORGANIZATION', 'Brightline Logistics', NULL),
       (900002, 'PERSONAL', 'Petra Personal', NULL)
ON CONFLICT (id) DO UPDATE SET type = EXCLUDED.type, name = EXCLUDED.name;

-- A user who signed in before this script ran keeps their row and moves here.
INSERT INTO users (id, external_id, tenant_id, email, display_name)
VALUES (900001, '0e000000-0000-4000-8000-000000000001', 900001, 'olivia@brightline.local', 'Olivia Admin'),
       (900002, '0e000000-0000-4000-8000-000000000002', 900001, 'uma@brightline.local', 'Uma User'),
       (900003, '0e000000-0000-4000-8000-000000000003', 900001, 'victor@brightline.local', 'Victor Viewer'),
       (900004, '0e000000-0000-4000-8000-000000000004', 900002, 'petra@knowgauge.local', 'Petra Personal')
ON CONFLICT (external_id) DO UPDATE SET tenant_id = EXCLUDED.tenant_id;

-- A personal workspace belongs to its owner (checked at the end of the transaction).
UPDATE tenants SET owner_user_id = (SELECT id FROM users WHERE external_id = '0e000000-0000-4000-8000-000000000004')
WHERE id = 900002;

DELETE FROM user_roles
WHERE user_id IN (SELECT id FROM users WHERE external_id LIKE '0e000000-0000-4000-8000-%');

INSERT INTO user_roles (user_id, role_code)
SELECT u.id, r.role_code
FROM (VALUES ('0e000000-0000-4000-8000-000000000001', 'TENANT_ADMIN'),
             ('0e000000-0000-4000-8000-000000000002', 'TENANT_USER'),
             ('0e000000-0000-4000-8000-000000000003', 'TENANT_VIEWER'),
             ('0e000000-0000-4000-8000-000000000004', 'TENANT_ADMIN')) AS r(external_id, role_code)
JOIN users u ON u.external_id = r.external_id;

INSERT INTO topics (id, tenant_id, parent_id, name, description, path, position, created_by, updated_by)
VALUES (900100, 900001, NULL, 'Warehouse Operations', 'How the Brightline warehouses work', '/900100', 1, 0, 0),
       (900110, 900001, 900100, 'Safety', 'Safety rules for everyone on the warehouse floor', '/900100/900110', 1, 0, 0),
       (900120, 900001, 900100, 'Packing and Shipping', 'From the packing table to the truck', '/900100/900120', 2, 0, 0),
       (900200, 900001, NULL, 'Customer Service', 'Working with customers of Brightline', '/900200', 2, 0, 0),
       (900300, 900002, NULL, 'Java Study Notes', 'Preparing for a Java interview', '/900300', 1, 0, 0),
       (900400, 900002, NULL, 'Working with AI', 'Notes on using AI at work', '/900400', 2, 0, 0)
ON CONFLICT (id) DO UPDATE
SET parent_id   = EXCLUDED.parent_id,
    name        = EXCLUDED.name,
    description = EXCLUDED.description,
    path        = EXCLUDED.path,
    position    = EXCLUDED.position;
