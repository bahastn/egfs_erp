INSERT INTO app_permission (code, description) VALUES
    ('GROUP_WRITE', 'Create, edit and delete business groups'),
    ('ACCOUNT_WRITE', 'Create, edit and delete accounts');

INSERT INTO app_role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM app_role r
JOIN app_permission p ON p.code IN ('GROUP_WRITE', 'ACCOUNT_WRITE')
WHERE r.code = 'ADMIN';
