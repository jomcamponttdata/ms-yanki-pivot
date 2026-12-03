CREATE TABLE IF NOT EXISTS wallets (
    id UUID PRIMARY KEY,
    document_type VARCHAR(16) NOT NULL,
    document_number VARCHAR(32) NOT NULL,
    phone_number VARCHAR(20) NOT NULL UNIQUE,
    imei VARCHAR(32) NOT NULL,
    email VARCHAR(120) NOT NULL,
    balance_amount NUMERIC(19, 2) NOT NULL DEFAULT 0,
    currency VARCHAR(3) NOT NULL,
    card_id UUID,
    account_id UUID,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_wallets_balance CHECK (balance_amount >= 0),
    CONSTRAINT ck_wallets_currency CHECK (currency ~ '^[A-Z]{3}$'),
    CONSTRAINT ck_wallets_card_account CHECK ((card_id IS NULL) = (account_id IS NULL))
);

CREATE INDEX IF NOT EXISTS ix_wallets_document ON wallets (document_type, document_number);
CREATE INDEX IF NOT EXISTS ix_wallets_created_id ON wallets (created_at, id);
CREATE INDEX IF NOT EXISTS ix_wallets_card ON wallets (card_id);

CREATE TABLE IF NOT EXISTS debit_card_snapshots (
    card_id UUID PRIMARY KEY,
    customer_id UUID NOT NULL,
    account_id UUID NOT NULL,
    primary_account BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE INDEX IF NOT EXISTS ix_debit_card_snapshots_customer
    ON debit_card_snapshots (customer_id);
