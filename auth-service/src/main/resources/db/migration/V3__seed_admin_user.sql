-- Dev seed: platform admin (local only — change password in production)
-- Email: admin2312004@explorenext.com
-- Password: admin@123 (BCrypt strength 12)

DO $$
DECLARE
    v_user_id UUID;
    v_admin_role_id UUID;
    v_user_role_id UUID;
    v_email TEXT := 'admin2312004@explorenext.com';
    v_pwd TEXT := '$2b$12$JstoyEAWLsGutYg2Docm3ONp7kRVz8Lg5OJtyGCZVlhJEElb3Ivge';
BEGIN
    SELECT id INTO v_admin_role_id FROM roles WHERE name = 'ADMIN' AND deleted = FALSE LIMIT 1;
    SELECT id INTO v_user_role_id FROM roles WHERE name = 'USER' AND deleted = FALSE LIMIT 1;

    SELECT id INTO v_user_id FROM users WHERE email = v_email AND deleted = FALSE;

    IF v_user_id IS NULL THEN
        v_user_id := gen_random_uuid();
        INSERT INTO users (
            id,
            full_name,
            email,
            password_hash,
            phone_number,
            country_code,
            auth_provider,
            email_verified,
            active,
            profile_completed,
            failed_login_attempts,
            created_at,
            updated_at,
            deleted
        ) VALUES (
            v_user_id,
            'Explore Next Admin',
            v_email,
            v_pwd,
            '9999900001',
            '+91',
            'LOCAL',
            TRUE,
            TRUE,
            TRUE,
            0,
            NOW(),
            NOW(),
            FALSE
        );
    ELSE
        UPDATE users
        SET
            password_hash = v_pwd,
            email_verified = TRUE,
            active = TRUE,
            profile_completed = TRUE,
            updated_at = NOW()
        WHERE id = v_user_id;
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM subscriptions WHERE user_id = v_user_id AND deleted = FALSE
    ) THEN
        INSERT INTO subscriptions (
            id, user_id, type, active, start_date, created_at, updated_at, deleted
        ) VALUES (
            gen_random_uuid(), v_user_id, 'FREE', TRUE, NOW(), NOW(), NOW(), FALSE
        );
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM user_profiles WHERE user_id = v_user_id AND deleted = FALSE
    ) THEN
        INSERT INTO user_profiles (
            id, user_id, identity_verified, created_at, updated_at, deleted
        ) VALUES (
            gen_random_uuid(), v_user_id, FALSE, NOW(), NOW(), FALSE
        );
    END IF;

    IF v_admin_role_id IS NOT NULL AND NOT EXISTS (
        SELECT 1
        FROM user_roles ur
        WHERE ur.user_id = v_user_id
          AND ur.role_id = v_admin_role_id
          AND ur.deleted = FALSE
    ) THEN
        INSERT INTO user_roles (id, user_id, role_id, created_at, updated_at, deleted)
        VALUES (gen_random_uuid(), v_user_id, v_admin_role_id, NOW(), NOW(), FALSE);
    END IF;

    IF v_user_role_id IS NOT NULL AND NOT EXISTS (
        SELECT 1
        FROM user_roles ur
        WHERE ur.user_id = v_user_id
          AND ur.role_id = v_user_role_id
          AND ur.deleted = FALSE
    ) THEN
        INSERT INTO user_roles (id, user_id, role_id, created_at, updated_at, deleted)
        VALUES (gen_random_uuid(), v_user_id, v_user_role_id, NOW(), NOW(), FALSE);
    END IF;
END $$;
