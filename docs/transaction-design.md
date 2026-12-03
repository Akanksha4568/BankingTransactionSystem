# Transaction Processing Design Note

## 1. Transaction Boundaries

Deposit, withdrawal, and transfer operations execute within database transaction boundaries. Each operation ensures that related database changes are committed together or rolled back if an error occurs.

Transfers update both the source and destination account balances as one atomic operation. Transaction status and audit information are also maintained as part of the transaction workflow. Failure processing uses a separate `REQUIRES_NEW` transaction so failure records can be persisted independently when the original transaction rolls back.

## 2. Concurrency and Row Locking

Account rows are locked during transaction processing using database-level row locking (`SELECT ... FOR UPDATE`). This prevents concurrent operations from modifying the same account balance simultaneously.

For transfers involving two accounts, locks are acquired in a consistent order to reduce the possibility of deadlocks. Balance validation and updates occur while the relevant account locks are held.

## 3. Idempotency

Every transaction request uses a unique idempotency key. A database unique constraint prevents duplicate transaction records for the same key.

If a request is retried with the same key and the same transaction details, the existing transaction result is reused rather than creating another transaction. Reusing a key with different transaction details is rejected.

This protects the system against duplicate processing caused by client retries or repeated requests.

## 4. Database Index Choices

Indexes are created to support frequently executed queries and improve data retrieval:

- **Account lookup:** `idx_account_customer` supports retrieving accounts belonging to a customer.
- **Application filtering:** `idx_application_customer` and `idx_application_status` support customer-specific and status-based application searches.
- **Transaction history:** `idx_transaction_from`, `idx_transaction_to`, and `idx_transaction_created` support account-based transaction history and date ordering.
- **Transaction filtering:** `idx_transaction_status` supports filtering transactions by status.
- **Audit lookup:** `idx_audit_transaction` supports retrieving audit records for a transaction.
- **Customer lookup:** `idx_customer_user` supports finding customers associated with application users.
- **Pending applications:** A partial unique index on `(customer_id, account_type)` prevents duplicate pending or under-review applications.

Primary-key and unique constraints also provide indexes for important identifiers, including transaction idempotency keys and account numbers.

These choices target common application access patterns while avoiding unnecessary indexes that would add overhead to database writes.