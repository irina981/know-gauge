-- Local profile only. An organization workspace with one user per role (ADR016, ADR017) and two personal ones, each
-- with a few topics, so roles and per-user usage can be tried without inviting anyone. The documents come from
-- DevDocumentSeeder. The users sign in through Keycloak: external_id is the id they get in
-- local-development/keycloak/knowgauge-users-0.json.
--
-- Ids are sequential: tenants 2-4 (after the library, 1), users 1-5 (after the system user, 0), topics 1-8 (below the
-- library's, 1100 up). The sequences are moved past them at the end, so rows created later (sign-in, the UI) come
-- after. They assume a fresh database: reset the local one after changing them.
INSERT INTO tenants (id, type, name, owner_user_id)
VALUES (2, 'ORGANIZATION', 'Brightline Logistics', NULL),
       (3, 'PERSONAL', 'Petra Personal', NULL),
       (4, 'PERSONAL', 'Nina Personal', NULL)
ON CONFLICT (id) DO UPDATE SET type = EXCLUDED.type, name = EXCLUDED.name;

INSERT INTO users (id, external_id, tenant_id, email, display_name)
VALUES (1, '0e000000-0000-4000-8000-000000000001', 2, 'olivia@brightline.local', 'Olivia Admin'),
       (2, '0e000000-0000-4000-8000-000000000002', 2, 'uma@brightline.local', 'Uma User'),
       (3, '0e000000-0000-4000-8000-000000000003', 2, 'victor@brightline.local', 'Victor Viewer'),
       (4, '0e000000-0000-4000-8000-000000000004', 3, 'petra@knowgauge.local', 'Petra Personal'),
       (5, '0e000000-0000-4000-8000-000000000005', 4, 'nina@knowgauge.local', 'Nina Personal')
ON CONFLICT (external_id) DO UPDATE SET tenant_id = EXCLUDED.tenant_id;

-- A personal workspace belongs to its owner (checked at the end of the transaction).
UPDATE tenants SET owner_user_id = 4 WHERE id = 3;
UPDATE tenants SET owner_user_id = 5 WHERE id = 4;

DELETE FROM user_roles WHERE user_id IN (1, 2, 3, 4, 5);

INSERT INTO user_roles (user_id, role_code)
VALUES (1, 'TENANT_ADMIN'),
       (2, 'TENANT_USER'),
       (3, 'TENANT_VIEWER'),
       (4, 'TENANT_ADMIN'),
       (5, 'TENANT_ADMIN');

INSERT INTO topics (id, tenant_id, parent_id, name, description, path, position, created_by, updated_by)
VALUES (1, 2, NULL, 'Warehouse Operations', 'How the Brightline warehouses work', '/1', 1, 0, 0),
       (2, 2, 1, 'Safety', 'Safety rules for everyone on the warehouse floor', '/1/2', 1, 0, 0),
       (3, 2, 1, 'Packing and Shipping', 'From the packing table to the truck', '/1/3', 2, 0, 0),
       (4, 2, NULL, 'Customer Service', 'Working with customers of Brightline', '/4', 2, 0, 0),
       (5, 3, NULL, 'Java Study Notes', 'Preparing for a Java interview', '/5', 1, 0, 0),
       (6, 3, NULL, 'Working with AI', 'Notes on using AI at work', '/6', 2, 0, 0),
       (7, 4, NULL, 'System Design Prep', 'Getting ready for system design interviews', '/7', 1, 0, 0),
       (8, 4, NULL, 'English Practice', 'Improving English for work', '/8', 2, 0, 0)
ON CONFLICT (id) DO UPDATE
SET parent_id   = EXCLUDED.parent_id,
    name        = EXCLUDED.name,
    description = EXCLUDED.description,
    path        = EXCLUDED.path,
    position    = EXCLUDED.position;

-- Rows created later get ids after every seeded one.
SELECT setval(pg_get_serial_sequence('tenants', 'id'), (SELECT MAX(id) FROM tenants));
SELECT setval(pg_get_serial_sequence('users', 'id'), (SELECT MAX(id) FROM users));
SELECT setval(pg_get_serial_sequence('topics', 'id'), (SELECT MAX(id) FROM topics));
