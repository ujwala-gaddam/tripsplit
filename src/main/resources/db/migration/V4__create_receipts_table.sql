CREATE TABLE receipts (
    id          BIGSERIAL    PRIMARY KEY,
    expense_id  BIGINT       NOT NULL,
    file_name   VARCHAR(255) NOT NULL,
    file_path   VARCHAR(500) NOT NULL,
    uploaded_at TIMESTAMP    NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_receipt_expense
        FOREIGN KEY (expense_id)
        REFERENCES expenses (id)
        ON DELETE CASCADE
);

CREATE INDEX idx_receipts_expense_id ON receipts (expense_id);
