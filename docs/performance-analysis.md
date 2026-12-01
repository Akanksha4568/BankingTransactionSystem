# Performance Benchmark and Analysis

## 1. Objective

The purpose of this benchmark is to evaluate the performance and scalability of the Multi-Threaded Banking Transaction Processing System under different thread-pool configurations.

The benchmark measures transaction processing throughput, execution time, database persistence, audit record creation, and account balance consistency.

## 2. Benchmark Configuration

| Parameter | Value |
|---|---|
| Total transactions | 50,000 |
| Number of benchmark accounts | 10 |
| Transaction type | Deposit |
| Amount per transaction | ₹1.00 |
| Batch size | 500 |
| Database | PostgreSQL |
| Processing mechanism | Bounded ThreadPoolExecutor |
| Queue capacity | 1,000 |
| Transaction persistence | JDBC |
| Audit mechanism | Transaction audit records |

Each benchmark run used the same transaction workload. Only the configured worker-thread count was changed.

## 3. Performance Results

| Worker Threads | Execution Time (seconds) | Throughput (TPS) |
|---:|---:|---:|
| 1 | 125.71 | 397.74 |
| 5 | 42.73 | 1,170.18 |
| 10 | 46.13 | 1,083.84 |
| 20 | 60.82 | 822.12 |

TPS means Transactions Per Second.

## 4. Data Integrity Results

All four benchmark configurations successfully processed 50,000 transactions.

| Validation | Result |
|---|---|
| Submitted transactions | 50,000 |
| Successful transactions | 50,000 |
| Failed transactions | 0 |
| Database transaction records | 50,000 |
| Successful database records | 50,000 |
| Database audit records | 50,000 |
| Expected account balances | Verified |
| Automated benchmark test | Passed |

Each benchmark account received 5,000 deposits of ₹1.00, resulting in an expected final balance of ₹5,000.00.

All account balances matched the expected values.

## 5. Performance Analysis

### 5.1 Single Worker

The single-worker configuration achieved 397.74 TPS and required 125.71 seconds to process 50,000 transactions.

This configuration processes tasks sequentially within the transaction executor and provides a baseline for comparison.

### 5.2 Five Workers

The five-worker configuration achieved the highest measured throughput of 1,170.18 TPS, completing the workload in 42.73 seconds.

Compared with one worker, throughput improved by approximately 194%.

This indicates that concurrent processing significantly improved performance for the tested workload.

### 5.3 Ten Workers

The ten-worker configuration achieved 1,083.84 TPS.

Although it used twice as many workers as the five-worker configuration, its measured throughput was approximately 7.4% lower.

### 5.4 Twenty Workers

The twenty-worker configuration achieved 822.12 TPS and required 60.82 seconds.

The increase in worker threads did not improve throughput. Increased concurrency may introduce additional contention for database connections, account-row locks, CPU resources, and database I/O.

These are possible bottlenecks; individual resource utilization was not separately measured in this benchmark.

## 6. Observations

1. Increasing worker threads from one to five significantly improved transaction throughput.
2. Five workers delivered the highest throughput among the tested configurations.
3. Increasing the pool size beyond five did not improve performance in these measurements.
4. All configurations maintained correct account balances.
5. All successful transactions generated corresponding database transaction and audit records.
6. No transaction failures occurred during the benchmark runs.

## 7. Conclusion

The benchmark demonstrates that the banking transaction processing system can process 50,000 database-backed transactions while maintaining transaction persistence, auditability, and account balance consistency.

Among the four tested configurations, five worker threads achieved the highest measured throughput of 1,170.18 transactions per second.

The results also demonstrate that increasing thread count does not always result in better performance. Database contention and other shared-resource limitations can reduce the benefits of additional concurrency.

Five workers was the best-performing configuration in these benchmark runs. Additional repeated tests and database resource monitoring would be required to establish the optimal production configuration.

## 8. Limitations

- Each worker configuration was measured in an individual run.
- Results may vary due to machine load, database cache state, JVM warm-up, and other environmental factors.
- CPU, memory, connection-pool utilization, and database wait times were not independently profiled.
- The benchmark used deposit transactions against ten accounts and does not represent every possible production workload.
- The results are measurements from the local development environment, not a production capacity guarantee.