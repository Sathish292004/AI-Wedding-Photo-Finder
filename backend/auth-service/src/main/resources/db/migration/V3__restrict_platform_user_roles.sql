
-- Prevent removal of USER role while existing USER accounts remain.
DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM users
        WHERE role = 'USER'
    ) THEN
        RAISE EXCEPTION
            'USER accounts exist. Resolve these accounts before removing USER role.';
END IF;
END $$;

-- Replace the original role constraint.
ALTER TABLE users
DROP CONSTRAINT chk_users_role;

ALTER TABLE users
    ADD CONSTRAINT chk_users_role
        CHECK (role IN ('ADMIN', 'PHOTOGRAPHER'));
