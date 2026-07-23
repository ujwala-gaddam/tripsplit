-- V6: Add user roles and security fields
-- Creates a user_roles table for role-based authorization and adds
-- password policy / account lock fields to the users table.

-- ── Create user_roles table ──────────────────────────────────────────
CREATE TABLE IF NOT EXISTS user_roles (
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role    VARCHAR(20) NOT NULL,
    PRIMARY KEY (user_id, role)
);

-- ── Seed default role for existing users ─────────────────────────────
-- Every existing user gets the USER role. If you need an ADMIN, update
-- the role manually after migration.
INSERT INTO user_roles (user_id, role)
SELECT id, 'USER' FROM users
WHERE NOT EXISTS (
    SELECT 1 FROM user_roles ur WHERE ur.user_id = users.id
);

-- ── Add security columns to users table ──────────────────────────────
ALTER TABLE users
    ADD COLUMN IF NOT EXISTS failed_login_attempts INTEGER NOT NULL DEFAULT 0;

ALTER TABLE users
    ADD COLUMN IF NOT EXISTS account_locked_until TIMESTAMP;

ALTER TABLE users
    ADD COLUMN IF NOT EXISTS password_changed_at TIMESTAMP;

-- ── Index for account lock queries ───────────────────────────────────
CREATE INDEX IF NOT EXISTS idx_users_account_locked
    ON users (account_locked_until)
    WHERE account_locked_until IS NOT NULL;
