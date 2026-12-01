-- Multi-Threaded Banking Transaction Processing System
-- Query Execution Plan Analysis
-- PostgreSQL: EXPLAIN ANALYZE with buffer statistics

-- 1. Transaction history for an account
EXPLAIN (ANALYZE, BUFFERS)
SELECT
    transaction_id,
    transaction_type,
    amount,
    status,
    created_at
FROM bank_transaction
WHERE from_account_id = 1
   OR to_account_id = 1
ORDER BY created_at DESC
LIMIT 10;


-- 2. Failed transactions grouped by failure reason
EXPLAIN (ANALYZE, BUFFERS)
SELECT
    failure_reason,
    COUNT(*) AS total_failures
FROM failed_transaction
GROUP BY failure_reason
ORDER BY total_failures DESC;


-- 3. Daily transaction amount grouped by transaction type
EXPLAIN (ANALYZE, BUFFERS)
SELECT
    DATE(created_at) AS transaction_date,
    transaction_type,
    COUNT(*) AS total_transactions,
    SUM(amount) AS total_amount
FROM bank_transaction
GROUP BY DATE(created_at), transaction_type
ORDER BY transaction_date DESC, transaction_type;