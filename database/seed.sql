
-- Multi-Threaded Banking Transaction Processing System
-- Sample seed data for a fresh PostgreSQL database.
-- Run schema_actual.sql before running this file.
-- Run this script only once on a fresh database.

BEGIN;

DO $$
DECLARE
    v_user_id BIGINT;
    v_customer_id BIGINT;
    v_account_1 BIGINT;
    v_account_2 BIGINT;
    v_transaction_1 BIGINT;
    v_transaction_2 BIGINT;
    v_transaction_3 BIGINT;
BEGIN
    -- 1. Create a demo application user.
    -- Replace the placeholder with a valid BCrypt hash if login is required.
    INSERT INTO app_user (
        username, email, password_hash, role, is_active
    )
    VALUES (
        'demo_user',
        'demo@example.com',
        'REPLACE_WITH_BCRYPT_HASH',
        'USER',
        TRUE
    )
    RETURNING user_id INTO v_user_id;

    -- 2. Create the customer.
    INSERT INTO customer (
        user_id, full_name, phone, address
    )
    VALUES (
        v_user_id,
        'Demo Customer',
        '9000000001',
        'Demo Address'
    )
    RETURNING customer_id INTO v_customer_id;

    -- 3. Create two bank accounts.
    -- Account 1 starts with INR 10,000 and receives a deposit of INR 5,000.
    -- It then transfers INR 1,000, leaving INR 14,000.
    -- Account 2 starts with INR 0 and receives INR 1,000.
    INSERT INTO account (
        customer_id, account_number, account_type,
        balance, currency, status
    )
    VALUES (
        v_customer_id, 'DEMO1000000001', 'SAVINGS',
        14000.00, 'INR', 'ACTIVE'
    )
    RETURNING account_id INTO v_account_1;

    INSERT INTO account (
        customer_id, account_number, account_type,
        balance, currency, status
    )
    VALUES (
        v_customer_id, 'DEMO1000000002', 'SAVINGS',
        1000.00, 'INR', 'ACTIVE'
    )
    RETURNING account_id INTO v_account_2;

    -- 4. Record a successful deposit.
    INSERT INTO bank_transaction (
        idempotency_key, from_account_id, to_account_id,
        transaction_type, amount, status, description
    )
    VALUES (
        'SEED-DEPOSIT-001', NULL, v_account_1,
        'DEPOSIT', 5000.00, 'SUCCESS', 'Sample deposit'
    )
    RETURNING transaction_id INTO v_transaction_1;

    -- 5. Record a successful transfer.
    INSERT INTO bank_transaction (
        idempotency_key, from_account_id, to_account_id,
        transaction_type, amount, status, description
    )
    VALUES (
        'SEED-TRANSFER-001', v_account_1, v_account_2,
        'TRANSFER', 1000.00, 'SUCCESS', 'Sample transfer'
    )
    RETURNING transaction_id INTO v_transaction_2;

    -- 6. Record a failed withdrawal.
    INSERT INTO bank_transaction (
        idempotency_key, from_account_id, to_account_id,
        transaction_type, amount, status, description
    )
    VALUES (
        'SEED-WITHDRAWAL-001', v_account_1, NULL,
        'WITHDRAWAL', 20000.00, 'FAILED',
        'Sample failed withdrawal'
    )
    RETURNING transaction_id INTO v_transaction_3;

    INSERT INTO failed_transaction (
        transaction_id, failure_reason
    )
    VALUES (
        v_transaction_3, 'Insufficient account balance.'
    );

    -- 7. Add audit records.
    INSERT INTO transaction_audit (
        transaction_id, actor_user_id, action, details
    )
    VALUES
    (
        v_transaction_1, v_user_id,
        'DEPOSIT_SUCCESS', 'Sample deposit completed'
    ),
    (
        v_transaction_2, v_user_id,
        'TRANSFER_SUCCESS', 'Sample transfer completed'
    ),
    (
        v_transaction_3, v_user_id,
        'TRANSACTION_FAILED', 'Insufficient account balance'
    );

END $$;

COMMIT;
