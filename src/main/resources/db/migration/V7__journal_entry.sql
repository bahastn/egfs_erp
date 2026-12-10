CREATE TABLE journal_entry (
    id BIGSERIAL PRIMARY KEY,
    group_id BIGINT NOT NULL REFERENCES business_group(id),
    journal_number BIGINT NOT NULL,
    entry_date DATE NOT NULL,
    entry_time TIME,
    other_date DATE,
    hijri_date VARCHAR(20),
    currency_code SMALLINT,
    exchange_rate NUMERIC(19, 6) DEFAULT 1,
    description VARCHAR(255),
    reference VARCHAR(50),
    reference_number VARCHAR(50),
    sanad_number VARCHAR(50),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_by VARCHAR(80),
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT journal_entry_group_number_unique UNIQUE (group_id, journal_number)
);

CREATE INDEX journal_entry_group_id_idx ON journal_entry(group_id);
CREATE INDEX journal_entry_group_status_idx ON journal_entry(group_id, status);

CREATE TABLE journal_entry_line (
    id BIGSERIAL PRIMARY KEY,
    journal_entry_id BIGINT NOT NULL REFERENCES journal_entry(id) ON DELETE CASCADE,
    line_number SMALLINT NOT NULL,
    account_id BIGINT NOT NULL REFERENCES account(id),
    debit_amount NUMERIC(19, 4) NOT NULL DEFAULT 0,
    credit_amount NUMERIC(19, 4) NOT NULL DEFAULT 0,
    description VARCHAR(255),
    reference VARCHAR(50),
    other_date DATE,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT journal_entry_line_entry_line_unique UNIQUE (journal_entry_id, line_number)
);

CREATE INDEX journal_entry_line_entry_id_idx ON journal_entry_line(journal_entry_id);
CREATE INDEX journal_entry_line_account_id_idx ON journal_entry_line(account_id);

-- Permission for journal management (reuse account permissions for first slice)
-- ACCOUNT_READ and ACCOUNT_WRITE already exist from V5.
