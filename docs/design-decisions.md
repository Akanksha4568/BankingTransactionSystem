# Design Decisions

## 1. Database Design

PostgreSQL is used as the relational database. Primary keys, foreign keys, unique constraints and check constraints maintain data integrity.

Indexes support frequent lookups involving accounts, customers, transactions, transaction status, creation dates and audit records.

A partial unique index prevents duplicate pending account applications for the same customer and account type.

## 2. Transaction Management

Spring transaction management is used to maintain consistency during deposits, withdrawals and transfers.

Transfer processing updates both accounts within a transaction so that a failure does not leave partially updated balances.

## 3. Concurrency Control

Account rows are locked during balance-changing operations using database row-level locking.

Transfers acquire account locks in a consistent order to reduce the risk of deadlocks.

This protects account balances when multiple transactions execute concurrently.

## 4. Idempotency

Transaction requests use an idempotency key to prevent duplicate processing.

A repeated request with the same key and same transaction details can reuse the existing transaction result.

Reusing a key with different transaction details is rejected.

## 5. Failure Processing

Failed transaction details are recorded separately from the main transaction execution flow.

The failure-processing service uses a separate transaction boundary with REQUIRES_NEW so failure records can survive rollback of the original transaction.

## 6. Authentication and Authorization

JWT-based authentication is used to identify authenticated users.

Role-based authorization separates administrative operations from customer operations.

Passwords are stored as BCrypt hashes rather than plaintext.

## 7. Registration and Account Applications

Registration uses email OTP verification and password setup.

Customers can submit account applications and KYC information for administrative review.

Email notifications inform customers about application receipt and approval.

## 8. Audit and Monitoring

Transaction audit records provide a history of important transaction actions.

Application logs capture transaction outcomes, identifiers, execution threads, durations and failure information.

## 9. Performance and Testing

Concurrent transaction tests verify balance consistency under simultaneous requests.

Load benchmarking measures transaction throughput and validates database results after execution.

SQL reporting and EXPLAIN scripts support operational analysis and query-performance investigation.
