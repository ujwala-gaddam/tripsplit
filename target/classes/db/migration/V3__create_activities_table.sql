CREATE TABLE activities (
    id          BIGSERIAL       PRIMARY KEY,
    group_id    BIGINT          NOT NULL,
    user_id     BIGINT          NOT NULL,
    action      VARCHAR(50)     NOT NULL,
    description VARCHAR(500)    NOT NULL,
    created_at  TIMESTAMP       NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_activities_group FOREIGN KEY (group_id) REFERENCES user_groups (id) ON DELETE CASCADE,
    CONSTRAINT fk_activities_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_activities_group_id ON activities (group_id);
CREATE INDEX idx_activities_group_created ON activities (group_id, created_at DESC);
