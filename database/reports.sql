
-- Multi-Threaded Banking Transaction Processing System
-- Required Analytical SQL Reports
-- PostgreSQL

-- REPORT 1: Top 10 accounts by transaction volume
-- Counts both outgoing and incoming transactions.

WITH account_activity AS (
    SELECT from_account_id AS account_id
    FROM bank_transaction
    WHERE from_account_id IS NOT NULL

    UNION ALL

    SELECT to_account_id AS account_id
    FROM bank_transaction
    WHERE to_account_id IS NOT NULL
)
SELECT
    a.account_id,
    a.account_number,
    COUNT(*) AS transaction_volume
FROM account_activity aa
JOIN account a ON a.account_id = aa.account_id
GROUP BY a.account_id, a.account_number
ORDER BY transaction_volume DESC
LIMIT 10;


-- REPORT 2: Failed transactions grouped by failure reason

SELECT
    failure_reason,
    COUNT(*) AS total_failures
FROM failed_transaction
GROUP BY failure_reason
ORDER BY total_failures DESC;


-- REPORT 3: Daily transaction amount by transaction type

SELECT
    DATE(created_at) AS transaction_date,
    transaction_type,
    COUNT(*) AS total_transactions,
    SUM(amount) AS total_amount
FROM bank_transaction
GROUP BY DATE(created_at), transaction_type
ORDER BY transaction_date DESC, transaction_type;


-- REPORT 4: Accounts with more than 10 transactions
-- Change 10 in HAVING to use a different threshold.

WITH account_activity AS (
    SELECT from_account_id AS account_id
    FROM bank_transaction
    WHERE from_account_id IS NOT NULL

    UNION ALL

    SELECT to_account_id AS account_id
    FROM bank_transaction
    WHERE to_account_id IS NOT NULL
)
SELECT
    a.account_id,
    a.account_number,
    COUNT(*) AS total_transactions
FROM account_activity aa
JOIN account a ON a.account_id = aa.account_id
GROUP BY a.account_id, a.account_number
HAVING COUNT(*) > 10
ORDER BY total_transactions DESC;


-- REPORT 5: Complete transaction history for a customer
-- Replace 1 with the required customer_id.

SELECT
    c.customer_id,
    c.full_name,
    bt.transaction_id,
    bt.transaction_type,
    source_account.account_number AS from_account,
    destination_account.account_number AS to_account,
    bt.amount,
    bt.status,
    bt.description,
    bt.created_at
FROM customer c
JOIN account customer_account
    ON customer_account.customer_id = c.customer_id
JOIN bank_transaction bt
    ON bt.from_account_id = customer_account.account_id
    OR bt.to_account_id = customer_account.account_id
LEFT JOIN account source_account
    ON source_account.account_id = bt.from_account_id
LEFT JOIN account destination_account
    ON destination_account.account_id = bt.to_account_id
WHERE c.customer_id = 1
ORDER BY bt.created_at DESC;
