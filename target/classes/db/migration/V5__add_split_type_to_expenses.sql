ALTER TABLE expenses
    ADD COLUMN split_type VARCHAR(20) NOT NULL DEFAULT 'EQUAL';

-- Index for filtering by split type
CREATE INDEX idx_expenses_split_type ON expenses (split_type);

-- Index for search keyword / description text search
CREATE INDEX idx_expenses_description ON expenses (description);

-- Composite index for common filter patterns (group + date)
CREATE INDEX idx_expenses_group_date ON expenses (group_id, created_at DESC);
