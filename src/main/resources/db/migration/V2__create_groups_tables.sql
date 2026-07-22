CREATE TABLE groups (
    id          BIGSERIAL       PRIMARY KEY,
    name        VARCHAR(100)    NOT NULL,
    description VARCHAR(500),
    created_by  BIGINT          NOT NULL REFERENCES users(id),
    created_at  TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE group_members (
    id        BIGSERIAL    PRIMARY KEY,
    group_id  BIGINT       NOT NULL REFERENCES groups(id) ON DELETE CASCADE,
    user_id   BIGINT       NOT NULL REFERENCES users(id),
    joined_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(group_id, user_id)
);

CREATE INDEX idx_groups_created_by ON groups (created_by);
CREATE INDEX idx_group_members_group_id ON group_members (group_id);
CREATE INDEX idx_group_members_user_id ON group_members (user_id);
