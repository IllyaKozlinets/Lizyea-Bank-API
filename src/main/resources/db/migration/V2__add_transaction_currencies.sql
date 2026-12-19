ALTER TABLE transaction
    ADD COLUMN from_currency VARCHAR(3) NULL,
    ADD COLUMN to_currency VARCHAR(3) NULL;

UPDATE transaction t
JOIN account fa ON fa.id = t.from_account_id
JOIN account ta ON ta.id = t.to_account_id
SET t.from_currency = fa.currency,
    t.to_currency = ta.currency;

ALTER TABLE transaction
    MODIFY from_currency VARCHAR(3) NOT NULL,
    MODIFY to_currency VARCHAR(3) NOT NULL;