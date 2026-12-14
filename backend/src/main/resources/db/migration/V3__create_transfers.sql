CREATE TABLE transfers (
    id UUID PRIMARY KEY ,
    idempotency_key VARCHAR(100) NOT NULL ,
    from_account_id UUID NOT NULL REFERENCES accounts (id),
    to_account_id UUID NOT NULL REFERENCES accounts (id),
    amount_minor BIGINT NOT NULL CHECK ( amount_minor > 0 ),
    journal_entry_id UUID NOT NULL UNIQUE REFERENCES journal_entries (id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),

    CONSTRAINT uq_transfers_idempotency_key UNIQUE (idempotency_key),
    CONSTRAINT chk_transfers_different_accounts CHECK ( from_account_id <> to_account_id )
);

CREATE TRIGGER transfers_append_only
    BEFORE UPDATE OR DELETE ON transfers
    FOR EACH ROW EXECUTE FUNCTION forbid_modification();