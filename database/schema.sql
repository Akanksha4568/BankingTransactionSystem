
-- Multi-Threaded Banking Transaction Processing System
-- PostgreSQL Database Schema
-- Reconstructed from the verified project database structure.

CREATE TABLE app_user (
    user_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(10) NOT NULL
        CHECK (role IN ('ADMIN', 'USER')),
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE customer (
    customer_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT UNIQUE REFERENCES app_user(user_id),
    full_name VARCHAR(100) NOT NULL,
    phone VARCHAR(15) UNIQUE,
    address TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE account (
    account_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    customer_id BIGINT NOT NULL REFERENCES customer(customer_id),
    account_number VARCHAR(20) NOT NULL UNIQUE,
    account_type VARCHAR(20) NOT NULL
        CHECK (account_type IN ('SAVINGS', 'CURRENT')),
    balance NUMERIC NOT NULL DEFAULT 0.00
        CHECK (balance >= 0),
    currency VARCHAR(3) NOT NULL DEFAULT 'INR',
    status VARCHAR(10) NOT NULL DEFAULT 'ACTIVE'
        CHECK (status IN ('ACTIVE', 'FROZEN', 'CLOSED')),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE bank_transaction (
    transaction_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    idempotency_key VARCHAR(100) NOT NULL UNIQUE,
    from_account_id BIGINT REFERENCES account(account_id),
    to_account_id BIGINT REFERENCES account(account_id),
    transaction_type VARCHAR(15) NOT NULL
        CHECK (transaction_type IN ('DEPOSIT', 'WITHDRAWAL', 'TRANSFER')),
    amount NUMERIC NOT NULL CHECK (amount > 0),
    status VARCHAR(10) NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'SUCCESS', 'FAILED', 'REJECTED')),
    description TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT valid_transaction_accounts CHECK (
        (transaction_type = 'DEPOSIT'
            AND from_account_id IS NULL
            AND to_account_id IS NOT NULL)
        OR
        (transaction_type = 'WITHDRAWAL'
            AND from_account_id IS NOT NULL
            AND to_account_id IS NULL)
        OR
        (transaction_type = 'TRANSFER'
            AND from_account_id IS NOT NULL
            AND to_account_id IS NOT NULL
            AND from_account_id <> to_account_id)
    )
);

CREATE TABLE failed_transaction (
    failure_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    transaction_id BIGINT NOT NULL UNIQUE
        REFERENCES bank_transaction(transaction_id),
    failure_reason TEXT NOT NULL,
    failed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE transaction_audit (
    audit_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    transaction_id BIGINT REFERENCES bank_transaction(transaction_id),
    actor_user_id BIGINT REFERENCES app_user(user_id),
    action VARCHAR(50) NOT NULL,
    details TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Performance indexes
CREATE INDEX idx_account_customer
    ON account(customer_id);

CREATE INDEX idx_transaction_created
    ON bank_transaction(created_at);

CREATE INDEX idx_transaction_from
    ON bank_transaction(from_account_id);

CREATE INDEX idx_transaction_to
    ON bank_transaction(to_account_id);

CREATE INDEX idx_transaction_status
    ON bank_transaction(status);

CREATE INDEX idx_customer_user
    ON customer(user_id);

CREATE INDEX idx_audit_transaction
    ON transaction_audit(transaction_id);


-- Account Application and Admin Approval Workflow

CREATE TABLE IF NOT EXISTS account_application (
    application_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    customer_id BIGINT NOT NULL
        REFERENCES customer(customer_id),

    account_type VARCHAR(20) NOT NULL
        CHECK (account_type IN ('SAVINGS', 'CURRENT')),

    status VARCHAR(20) NOT NULL DEFAULT 'PENDING'
        CHECK (status IN (
            'PENDING',
            'UNDER_REVIEW',
            'APPROVED',
            'REJECTED'
        )),

    reviewed_by BIGINT REFERENCES app_user(user_id),

    rejection_reason TEXT,

    submitted_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    reviewed_at TIMESTAMP,

    CONSTRAINT valid_rejection_reason CHECK (
        status <> 'REJECTED'
        OR rejection_reason IS NOT NULL
    )
);

-- Prevent duplicate pending applications
-- for the same customer and account type.

CREATE UNIQUE INDEX IF NOT EXISTS idx_unique_pending_application
ON account_application(customer_id, account_type)
WHERE status IN ('PENDING', 'UNDER_REVIEW');

-- Application lookup indexes

CREATE INDEX IF NOT EXISTS idx_application_customer
ON account_application(customer_id);

CREATE INDEX IF NOT EXISTS idx_application_status
ON account_application(status);

CREATE INDEX IF NOT EXISTS idx_application_reviewed_by
ON account_application(reviewed_by);
